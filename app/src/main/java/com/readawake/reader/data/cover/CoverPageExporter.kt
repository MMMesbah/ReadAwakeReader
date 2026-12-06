package com.readawake.reader.data.cover

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.UniversityProfile
import java.io.File
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExportedCoverResult(
    val displayUri: Uri,
    val shareUri: Uri,
    val fileName: String,
    val mimeType: String,
    val locationDescription: String
)

object CoverPageExporter {

    suspend fun exportCoverPdf(
        context: Context,
        renderer: CoverPageRenderer,
        data: CoverPageData,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<ExportedCoverResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = CoverPageCodec.buildExportFilename(
                universityShortCode = universityProfile.sanitizedShortCode(),
                kind = "Cover",
                courseCode = data.courseCode,
                studentId = data.primaryStudent.studentId,
                extension = "pdf"
            )
            val cacheFile = tempExportFile(context, fileName)
            val document = PdfDocument()
            try {
                renderer.drawPageOnPdfDocument(context, document, data, universityProfile)
                cacheFile.outputStream().use { document.writeTo(it) }
            } finally {
                document.close()
            }
            val savedUri = saveFileToMediaStoreOrAppStorage(
                context = context,
                sourceFile = cacheFile,
                fileName = fileName,
                mimeType = "application/pdf",
                isImage = false
            )
            val shareUri = fileProviderUriFor(context, cacheFile)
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

    suspend fun exportCoverPng(
        context: Context,
        renderer: CoverPageRenderer,
        data: CoverPageData,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<ExportedCoverResult> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = CoverPageCodec.buildExportFilename(
                universityShortCode = universityProfile.sanitizedShortCode(),
                kind = "Cover",
                courseCode = data.courseCode,
                studentId = data.primaryStudent.studentId,
                extension = "png"
            )
            val cacheFile = tempExportFile(context, fileName)
            val bitmap = renderer.renderHighResPngBitmap(context, data, universityProfile)
            try {
                cacheFile.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
            } finally {
                bitmap.recycle()
            }
            val savedUri = saveFileToMediaStoreOrAppStorage(
                context = context,
                sourceFile = cacheFile,
                fileName = fileName,
                mimeType = "image/png",
                isImage = true
            )
            val shareUri = fileProviderUriFor(context, cacheFile)
            ExportedCoverResult(
                displayUri = savedUri,
                shareUri = shareUri,
                fileName = fileName,
                mimeType = "image/png",
                locationDescription = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    "Pictures/ReadAwake/$fileName"
                } else {
                    fileName
                }
            )
        }
    }

    suspend fun prepareSharePdfUri(
        context: Context,
        renderer: CoverPageRenderer,
        data: CoverPageData,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<Pair<Uri, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = CoverPageCodec.buildExportFilename(
                universityShortCode = universityProfile.sanitizedShortCode(),
                kind = "Cover",
                courseCode = data.courseCode,
                studentId = data.primaryStudent.studentId,
                extension = "pdf"
            )
            val cacheFile = tempExportFile(context, fileName)
            val document = PdfDocument()
            try {
                renderer.drawPageOnPdfDocument(context, document, data, universityProfile)
                cacheFile.outputStream().use { document.writeTo(it) }
            } finally {
                document.close()
            }
            fileProviderUriFor(context, cacheFile) to fileName
        }
    }

    suspend fun prepareSharePngUri(
        context: Context,
        renderer: CoverPageRenderer,
        data: CoverPageData,
        universityProfile: UniversityProfile = UniversityProfile.OFFICIAL_SU_PRESET
    ): Result<Pair<Uri, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = CoverPageCodec.buildExportFilename(
                universityShortCode = universityProfile.sanitizedShortCode(),
                kind = "Cover",
                courseCode = data.courseCode,
                studentId = data.primaryStudent.studentId,
                extension = "png"
            )
            val cacheFile = tempExportFile(context, fileName)
            val bitmap = renderer.renderHighResPngBitmap(context, data, universityProfile)
            try {
                cacheFile.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
            } finally {
                bitmap.recycle()
            }
            fileProviderUriFor(context, cacheFile) to fileName
        }
    }

    internal fun tempExportFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "cover_exports").apply { mkdirs() }
        return File(dir, fileName)
    }

    internal fun fileProviderUriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    internal fun saveFileToMediaStoreOrAppStorage(
        context: Context,
        sourceFile: File,
        fileName: String,
        mimeType: String,
        isImage: Boolean
    ): Uri {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val collection = if (isImage) {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Downloads.EXTERNAL_CONTENT_URI
            }
            val relPath = if (isImage) {
                "${Environment.DIRECTORY_PICTURES}/ReadAwake"
            } else {
                "${Environment.DIRECTORY_DOWNLOADS}/ReadAwake"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Unable to create MediaStore destination for $fileName")
            var copied = false
            try {
                val out: OutputStream = resolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open MediaStore output stream for $fileName")
                out.use { dst ->
                    sourceFile.inputStream().use { src -> src.copyTo(dst) }
                }
                copied = true
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return uri
            } catch (t: Throwable) {
                if (!copied) {
                    runCatching { resolver.delete(uri, null, null) }
                }
                throw t
            }
        } else {
            val subDirType = if (isImage) Environment.DIRECTORY_PICTURES else Environment.DIRECTORY_DOCUMENTS
            val baseDir = context.getExternalFilesDir(subDirType) ?: context.filesDir
            val destDir = File(baseDir, "ReadAwake").apply { mkdirs() }
            val destFile = File(destDir, fileName)
            sourceFile.inputStream().use { src ->
                destFile.outputStream().use { dst -> src.copyTo(dst) }
            }
            return fileProviderUriFor(context, destFile)
        }
    }
}
