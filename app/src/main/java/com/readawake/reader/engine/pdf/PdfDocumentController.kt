package com.readawake.reader.engine.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.core.graphics.createBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PdfPageDimension(
    val widthPoints: Int,
    val heightPoints: Int
) {
    val aspectRatio: Float
        get() = if (heightPoints > 0 && widthPoints > 0) {
            widthPoints.toFloat() / heightPoints.toFloat()
        } else {
            0.707f
        }
}

class PdfDocumentController(
    private val context: Context,
    private val uri: Uri
) : AutoCloseable {

    private val renderMutex = Mutex()
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    @Volatile
    private var isClosed: Boolean = false

    private val pageCache: LruCache<Int, Bitmap>
    private val thumbnailCache: LruCache<Int, Bitmap>

    var pageCount: Int = 0
        private set

    private var dimensionsCache: Array<PdfPageDimension?> = emptyArray()

    init {
        val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheSizeKb = (maxMemoryKb / 6).coerceIn(16 * 1024, 64 * 1024)
        pageCache = object : LruCache<Int, Bitmap>(cacheSizeKb) {
            override fun sizeOf(key: Int, value: Bitmap): Int =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
        val thumbCacheKb = (maxMemoryKb / 24).coerceIn(2 * 1024, 6 * 1024)
        thumbnailCache = object : LruCache<Int, Bitmap>(thumbCacheKb) {
            override fun sizeOf(key: Int, value: Bitmap): Int =
                (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    suspend fun open(): Int = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            if (isClosed) error("PdfDocumentController is already closed")
            if (pdfRenderer != null) return@withLock pageCount

            val pfd = openDescriptor(uri)
                ?: throw IllegalStateException("Unable to open PDF file descriptor for $uri")
            val renderer = PdfRenderer(pfd)
            fileDescriptor = pfd
            pdfRenderer = renderer
            pageCount = renderer.pageCount
            dimensionsCache = arrayOfNulls(pageCount)
            pageCount
        }
    }

    private fun openDescriptor(targetUri: Uri): ParcelFileDescriptor? {
        return if (targetUri.scheme == "file") {
            val path = targetUri.path ?: return null
            ParcelFileDescriptor.open(File(path), ParcelFileDescriptor.MODE_READ_ONLY)
        } else {
            context.contentResolver.openFileDescriptor(targetUri, "r")
        }
    }

    suspend fun getPageDimension(
        pageIndex: Int,
        rotationDegrees: Int = 0
    ): PdfPageDimension = withContext(Dispatchers.IO) {
        val raw = getRawPageDimension(pageIndex)
        val norm = normalizeRotation(rotationDegrees)
        if (norm == 90 || norm == 270) {
            PdfPageDimension(widthPoints = raw.heightPoints, heightPoints = raw.widthPoints)
        } else {
            raw
        }
    }

    private suspend fun getRawPageDimension(pageIndex: Int): PdfPageDimension {
        if (pageIndex < 0 || pageIndex >= pageCount) return PdfPageDimension(595, 842)
        dimensionsCache.getOrNull(pageIndex)?.let { return it }

        return renderMutex.withLock {
            if (isClosed) return@withLock PdfPageDimension(595, 842)
            dimensionsCache.getOrNull(pageIndex)?.let { return@withLock it }
            val renderer = pdfRenderer ?: return@withLock PdfPageDimension(595, 842)
            renderer.openPage(pageIndex).use { page ->
                val dim = PdfPageDimension(page.width, page.height)
                if (pageIndex in dimensionsCache.indices) {
                    dimensionsCache[pageIndex] = dim
                }
                dim
            }
        }
    }

    private fun normalizeRotation(degrees: Int): Int {
        val mod = ((degrees % 360) + 360) % 360
        return when (mod) {
            90, 180, 270 -> mod
            else -> 0
        }
    }

    private fun pageCacheKey(pageIndex: Int, rotationDegrees: Int): Int {
        val rotSlot = normalizeRotation(rotationDegrees) / 90
        return (pageIndex shl 2) or (rotSlot and 3)
    }

    fun getCachedPage(pageIndex: Int, rotationDegrees: Int = 0): Bitmap? =
        pageCache.get(pageCacheKey(pageIndex, rotationDegrees))

    fun getCachedThumbnail(pageIndex: Int): Bitmap? = thumbnailCache.get(pageIndex)

    suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
        rotationDegrees: Int = 0
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (isClosed || pageIndex < 0 || pageIndex >= pageCount) return@withContext null

        val rot = normalizeRotation(rotationDegrees)
        val cacheKey = pageCacheKey(pageIndex, rot)
        val desiredWidth = targetWidthPx.coerceIn(480, MAX_RENDER_WIDTH_PX)
        pageCache.get(cacheKey)?.let { existing ->
            if (existing.width >= (desiredWidth * 0.85f).roundToInt()) {
                return@withContext existing
            }
        }

        renderMutex.withLock {
            if (isClosed) return@withLock null
            pageCache.get(cacheKey)?.let { existing ->
                if (existing.width >= (desiredWidth * 0.85f).roundToInt()) {
                    return@withLock existing
                }
            }

            val renderer = pdfRenderer ?: return@withLock null
            renderer.openPage(pageIndex).use { page ->
                val dim = PdfPageDimension(page.width, page.height)
                if (pageIndex in dimensionsCache.indices) {
                    dimensionsCache[pageIndex] = dim
                }

                val safePageWidth = page.width.coerceAtLeast(1)
                val safePageHeight = page.height.coerceAtLeast(1)
                var (renderWidth, renderHeight) = if (rot == 90 || rot == 270) {
                    val h = desiredWidth
                    val w = ((desiredWidth.toFloat() / safePageHeight.toFloat()) * safePageWidth)
                        .roundToInt()
                        .coerceIn(1, 3200)
                    w to h
                } else {
                    val w = desiredWidth
                    val h = ((desiredWidth.toFloat() / safePageWidth.toFloat()) * safePageHeight)
                        .roundToInt()
                        .coerceIn(1, 3200)
                    w to h
                }

                val totalPixels = renderWidth.toLong() * renderHeight.toLong()
                if (totalPixels > MAX_BITMAP_PIXELS) {
                    val scale = sqrt(MAX_BITMAP_PIXELS.toDouble() / totalPixels.toDouble())
                    renderWidth = (renderWidth * scale).roundToInt().coerceAtLeast(1)
                    renderHeight = (renderHeight * scale).roundToInt().coerceAtLeast(1)
                }

                val rawBitmap = createBitmap(renderWidth, renderHeight)
                rawBitmap.eraseColor(Color.WHITE)
                page.render(rawBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                val finalBitmap = if (rot != 0) {
                    val matrix = Matrix().apply { postRotate(rot.toFloat()) }
                    val rotated = Bitmap.createBitmap(
                        rawBitmap,
                        0,
                        0,
                        rawBitmap.width,
                        rawBitmap.height,
                        matrix,
                        true
                    )
                    if (rotated !== rawBitmap) {
                        rawBitmap.recycle()
                    }
                    rotated
                } else {
                    rawBitmap
                }

                pageCache.put(cacheKey, finalBitmap)
                finalBitmap
            }
        }
    }

    suspend fun renderThumbnail(pageIndex: Int, maxWidthPx: Int = 180): Bitmap? =
        withContext(Dispatchers.IO) {
            if (isClosed || pageIndex < 0 || pageIndex >= pageCount) return@withContext null

            val desiredWidth = maxWidthPx.coerceIn(80, 240)
            thumbnailCache.get(pageIndex)?.let { return@withContext it }

            renderMutex.withLock {
                if (isClosed) return@withLock null
                thumbnailCache.get(pageIndex)?.let { return@withLock it }

                val renderer = pdfRenderer ?: return@withLock null
                renderer.openPage(pageIndex).use { page ->
                    val dim = PdfPageDimension(page.width, page.height)
                    if (pageIndex in dimensionsCache.indices) {
                        dimensionsCache[pageIndex] = dim
                    }

                    val safePageWidth = page.width.coerceAtLeast(1)
                    val safePageHeight = page.height.coerceAtLeast(1)
                    val renderHeight = ((desiredWidth.toFloat() / safePageWidth.toFloat()) * safePageHeight)
                        .roundToInt()
                        .coerceIn(1, 400)

                    val bitmap = createBitmap(desiredWidth, renderHeight)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    thumbnailCache.put(pageIndex, bitmap)
                    bitmap
                }
            }
        }

    suspend fun prefetchNeighbors(
        centerPage: Int,
        targetWidthPx: Int,
        rotationDegrees: Int = 0
    ) {
        val candidates = listOf(centerPage + 1, centerPage - 1, centerPage + 2)
        for (idx in candidates) {
            if (isClosed) break
            if (idx in 0 until pageCount && getCachedPage(idx, rotationDegrees) == null) {
                runCatching { renderPage(idx, targetWidthPx, rotationDegrees) }
            }
        }
    }

    suspend fun closeAsync() = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            closeInternal()
        }
    }

    override fun close() {
        isClosed = true
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        pageCache.evictAll()
        thumbnailCache.evictAll()
    }

    private fun closeInternal() {
        isClosed = true
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        pageCache.evictAll()
        thumbnailCache.evictAll()
    }

    companion object {
        const val MIN_RENDER_WIDTH_PX = 640
        const val MAX_RENDER_WIDTH_PX = 2560
        const val MAX_DUAL_RENDER_WIDTH_PX = 1600
        const val MAX_BITMAP_PIXELS = 4_200_000L

        fun computeOptimalRenderWidthPx(
            containerWidthPx: Int,
            densityDpi: Int,
            isDualPage: Boolean = false
        ): Int {
            val safeSlotWidth = if (isDualPage) {
                (containerWidthPx / 2).coerceAtLeast(480)
            } else {
                containerWidthPx.coerceAtLeast(480)
            }
            val superSample = when {
                densityDpi >= 400 -> 1.45f
                densityDpi >= 280 -> 1.30f
                else -> 1.15f
            }
            val cap = if (isDualPage) MAX_DUAL_RENDER_WIDTH_PX else MAX_RENDER_WIDTH_PX
            return (safeSlotWidth * superSample).roundToInt().coerceIn(MIN_RENDER_WIDTH_PX, cap)
        }
    }
}
