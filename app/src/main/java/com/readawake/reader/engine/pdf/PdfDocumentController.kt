package com.readawake.reader.engine.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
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

    suspend fun getPageDimension(pageIndex: Int): PdfPageDimension = withContext(Dispatchers.IO) {
        if (pageIndex < 0 || pageIndex >= pageCount) return@withContext PdfPageDimension(595, 842)
        dimensionsCache.getOrNull(pageIndex)?.let { return@withContext it }

        renderMutex.withLock {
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

    fun getCachedPage(pageIndex: Int): Bitmap? = pageCache.get(pageIndex)

    fun getCachedThumbnail(pageIndex: Int): Bitmap? = thumbnailCache.get(pageIndex)

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (isClosed || pageIndex < 0 || pageIndex >= pageCount) return@withContext null

        val desiredWidth = targetWidthPx.coerceIn(480, 2048)
        pageCache.get(pageIndex)?.let { existing ->
            if (existing.width >= (desiredWidth * 0.85f).roundToInt()) {
                return@withContext existing
            }
        }

        renderMutex.withLock {
            if (isClosed) return@withLock null
            pageCache.get(pageIndex)?.let { existing ->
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
                val renderWidth = desiredWidth
                val renderHeight = ((renderWidth.toFloat() / safePageWidth.toFloat()) * safePageHeight)
                    .roundToInt()
                    .coerceIn(1, 3200)

                val bitmap = createBitmap(renderWidth, renderHeight)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                pageCache.put(pageIndex, bitmap)
                bitmap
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

    suspend fun prefetchNeighbors(centerPage: Int, targetWidthPx: Int) {
        val candidates = listOf(centerPage + 1, centerPage - 1, centerPage + 2)
        for (idx in candidates) {
            if (isClosed) break
            if (idx in 0 until pageCount && pageCache.get(idx) == null) {
                runCatching { renderPage(idx, targetWidthPx) }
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
}
