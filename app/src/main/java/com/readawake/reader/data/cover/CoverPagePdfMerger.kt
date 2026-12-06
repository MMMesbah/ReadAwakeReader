package com.readawake.reader.data.cover

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import androidx.core.graphics.createBitmap
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.UniversityProfile
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CoverPagePdfMerger {

    private const val MAX_PAGE_BITMAP_PIXELS = 4_200_000L
    private const val RENDER_MULTIPLIER = 2.0f

    suspend fun mergeCoverWithExistingPdf(
        context: Context,
        renderer: CoverPageRenderer,
        coverData: CoverPageData,
        existingPdfUri: Uri,
        onProgress: (currentPage: Int, totalPages: Int) -> Unit,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<ExportedCoverResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = CoverPageCodec.buildExportFilename(
                universityShortCode = universityProfile.sanitizedShortCode(),
                kind = "Submission",
                courseCode = coverData.courseCode,
                studentId = coverData.primaryStudent.studentId,
                extension = "pdf"
            )
            val cacheFile = CoverPageExporter.tempExportFile(context, fileName)

            val pfd = context.contentResolver.openFileDescriptor(existingPdfUri, "r")
                ?: throw IllegalStateException("Cannot open the selected PDF file.")

            val combinedDocument = PdfDocument()
            try {
                // Page 1: Native vector-crisp A4 institution cover page
                renderer.drawPageOnPdfDocument(context, combinedDocument, coverData, universityProfile)

                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { pdfRenderer ->
                        val sourceCount = pdfRenderer.pageCount
                        if (sourceCount <= 0) {
                            throw IllegalStateException("Selected PDF contains no readable pages.")
                        }
                        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

                        for (pageIdx in 0 until sourceCount) {
                            onProgress(pageIdx + 1, sourceCount)
                            pdfRenderer.openPage(pageIdx).use { srcPage ->
                                val ptWidth = srcPage.width.coerceAtLeast(1)
                                val ptHeight = srcPage.height.coerceAtLeast(1)

                                var bmpW = (ptWidth * RENDER_MULTIPLIER).roundToInt().coerceAtLeast(1)
                                var bmpH = (ptHeight * RENDER_MULTIPLIER).roundToInt().coerceAtLeast(1)
                                val pixels = bmpW.toLong() * bmpH.toLong()
                                if (pixels > MAX_PAGE_BITMAP_PIXELS) {
                                    val scale = sqrt(MAX_PAGE_BITMAP_PIXELS.toDouble() / pixels.toDouble())
                                    bmpW = (bmpW * scale).roundToInt().coerceAtLeast(1)
                                    bmpH = (bmpH * scale).roundToInt().coerceAtLeast(1)
                                }

                                val pageBitmap = createBitmap(bmpW, bmpH)
                                val destPage = combinedDocument.startPage(
                                    PdfDocument.PageInfo.Builder(ptWidth, ptHeight, pageIdx + 2).create()
                                )
                                try {
                                    pageBitmap.eraseColor(Color.WHITE)
                                    srcPage.render(
                                        pageBitmap,
                                        null,
                                        null,
                                        PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                                    )
                                    val destCanvas = destPage.canvas
                                    destCanvas.drawColor(Color.WHITE)
                                    destCanvas.drawBitmap(
                                        pageBitmap,
                                        null,
                                        RectF(0f, 0f, ptWidth.toFloat(), ptHeight.toFloat()),
                                        bitmapPaint
                                    )
                                } finally {
                                    combinedDocument.finishPage(destPage)
                                    pageBitmap.recycle()
                                }
                            }
                        }
                    }
                }

                cacheFile.outputStream().use { output ->
                    combinedDocument.writeTo(output)
                }
            } finally {
                combinedDocument.close()
            }

            val savedUri = CoverPageExporter.saveFileToMediaStoreOrAppStorage(
                context = context,
                sourceFile = cacheFile,
                fileName = fileName,
                mimeType = "application/pdf",
                isImage = false
            )
            val shareUri = CoverPageExporter.fileProviderUriFor(context, cacheFile)

            ExportedCoverResult(
                displayUri = savedUri,
                shareUri = shareUri,
                fileName = fileName,
                mimeType = "application/pdf",
                locationDescription = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "Downloads/ReadAwake/$fileName"
                } else {
                    fileName
                }
            )
        }
    }
}
