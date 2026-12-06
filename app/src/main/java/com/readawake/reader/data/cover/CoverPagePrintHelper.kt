package com.readawake.reader.data.cover

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.UniversityProfile
import java.io.FileOutputStream

object CoverPagePrintHelper {

    fun printCoverPage(
        context: Context,
        renderer: CoverPageRenderer,
        data: CoverPageData,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<Unit> = runCatching {
        val activity = context.findActivity()
            ?: error("Unable to locate active screen for printing.")
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: error("Android Print Service is unavailable on this device.")

        val docName = CoverPageCodec.buildExportFilename(
            universityShortCode = universityProfile.sanitizedShortCode(),
            kind = "Cover",
            courseCode = data.courseCode,
            studentId = data.primaryStudent.studentId,
            extension = "pdf"
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(docName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                val pdf = PdfDocument()
                try {
                    renderer.drawPageOnPdfDocument(activity.applicationContext, pdf, data, universityProfile)
                    if (cancellationSignal?.isCanceled == true) {
                        callback.onWriteCancelled()
                        return
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        pdf.writeTo(out)
                        out.flush()
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (t: Throwable) {
                    callback.onWriteFailed(t.localizedMessage ?: "Print write error")
                } finally {
                    pdf.close()
                }
            }
        }

        printManager.print("ReadAwake — $docName", adapter, attributes)
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
