package com.readawake.reader.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.readawake.reader.data.local.UniversityProfileDao
import com.readawake.reader.data.local.UniversityProfileEntity
import com.readawake.reader.domain.UniversityProfile
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class UniversityProfileRepository(
    private val context: Context,
    private val dao: UniversityProfileDao
) {
    fun observeAllProfiles(): Flow<List<UniversityProfile>> =
        dao.observeAll().map { entities ->
            val custom = entities
                .map { it.toDomain() }
                .filterNot { it.id == UniversityProfile.OFFICIAL_SU_ID || it.isOfficialPreset }
            listOf(UniversityProfile.OFFICIAL_SU_PRESET) + custom
        }

    suspend fun getProfileById(id: String?): UniversityProfile = withContext(Dispatchers.IO) {
        if (id.isNullOrBlank() || id == UniversityProfile.OFFICIAL_SU_ID) {
            return@withContext UniversityProfile.OFFICIAL_SU_PRESET
        }
        dao.getById(id)?.toDomain() ?: UniversityProfile.OFFICIAL_SU_PRESET
    }

    suspend fun saveProfile(profile: UniversityProfile): UniversityProfile =
        withContext(Dispatchers.IO) {
            if (profile.isOfficialPreset || profile.id == UniversityProfile.OFFICIAL_SU_ID) {
                return@withContext UniversityProfile.OFFICIAL_SU_PRESET
            }
            val now = System.currentTimeMillis()
            val resolvedId = profile.id.trim().ifBlank { UUID.randomUUID().toString() }
            val normalized = profile.copy(
                id = resolvedId,
                name = profile.name.trim(),
                shortCode = profile.sanitizedShortCode(),
                tagline = profile.tagline.trim(),
                address = profile.address.trim(),
                customDepartments = profile.customDepartments.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
                isOfficialPreset = false,
                createdAt = if (profile.createdAt > 0L) profile.createdAt else now
            )
            dao.upsert(UniversityProfileEntity.fromDomain(normalized))
            normalized
        }

    suspend fun saveProfileWithAssets(
        existingId: String?,
        createdAt: Long,
        name: String,
        shortCode: String,
        tagline: String,
        address: String,
        semesterSystem: com.readawake.reader.domain.InstitutionSemesterSystem,
        primaryColorArgb: Long,
        secondaryColorArgb: Long,
        customDepartments: List<String>,
        existingCrestPath: String?,
        existingBannerPath: String?,
        existingCampusPhotoPath: String?,
        newCrestUri: Uri?,
        newBannerUri: Uri?,
        newCampusPhotoUri: Uri?,
        clearCrest: Boolean,
        clearBanner: Boolean,
        clearCampusPhoto: Boolean
    ): UniversityProfile = withContext(Dispatchers.IO) {
        val targetId = existingId?.trim()?.takeIf {
            it.isNotBlank() && it != UniversityProfile.OFFICIAL_SU_ID
        } ?: UUID.randomUUID().toString()

        val crestPath = when {
            newCrestUri != null -> saveProfileAsset(targetId, "crest", newCrestUri, preserveAlphaPng = true).getOrNull()
                ?: existingCrestPath
            clearCrest -> {
                deleteRemovedAssetFile(existingCrestPath)
                null
            }
            else -> existingCrestPath
        }
        val bannerPath = when {
            newBannerUri != null -> saveProfileAsset(targetId, "banner", newBannerUri, preserveAlphaPng = true).getOrNull()
                ?: existingBannerPath
            clearBanner -> {
                deleteRemovedAssetFile(existingBannerPath)
                null
            }
            else -> existingBannerPath
        }
        val campusPath = when {
            newCampusPhotoUri != null -> saveProfileAsset(targetId, "campus", newCampusPhotoUri, preserveAlphaPng = false).getOrNull()
                ?: existingCampusPhotoPath
            clearCampusPhoto -> {
                deleteRemovedAssetFile(existingCampusPhotoPath)
                null
            }
            else -> existingCampusPhotoPath
        }

        val profile = UniversityProfile(
            id = targetId,
            name = name,
            shortCode = shortCode,
            tagline = tagline,
            address = address,
            semesterSystem = semesterSystem,
            primaryColorArgb = primaryColorArgb,
            secondaryColorArgb = secondaryColorArgb,
            crestLogoPath = crestPath,
            bannerLogoPath = bannerPath,
            campusPhotoPath = campusPath,
            customDepartments = customDepartments,
            isOfficialPreset = false,
            createdAt = createdAt
        )
        saveProfile(profile)
    }

    suspend fun deleteProfile(id: String) = withContext(Dispatchers.IO) {
        if (id.isBlank() || id == UniversityProfile.OFFICIAL_SU_ID) return@withContext
        dao.deleteById(id)
        val profileDir = profileAssetDir(id)
        if (profileDir.exists()) {
            profileDir.deleteRecursively()
        }
    }

    suspend fun saveProfileAsset(
        profileId: String,
        assetKind: String,
        sourceUri: Uri,
        preserveAlphaPng: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeId = profileId.trim().ifBlank { UUID.randomUUID().toString() }
            val dir = profileAssetDir(safeId).apply { mkdirs() }
            val ext = if (preserveAlphaPng) "png" else "jpg"
            val outFile = File(dir, "${assetKind}_${System.currentTimeMillis()}.$ext")

            // Remove previous cached file of the same assetKind before writing new version
            dir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("${assetKind}_")) {
                    existing.delete()
                }
            }

            val maxDim = if (preserveAlphaPng) 1200 else 1600
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var inSample = 1
            while (bounds.outWidth / inSample > maxDim * 2 || bounds.outHeight / inSample > maxDim * 2) {
                inSample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = inSample }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: error("Unable to read selected image.")

            val scale = minOf(
                maxDim.toFloat() / decoded.width.coerceAtLeast(1),
                maxDim.toFloat() / decoded.height.coerceAtLeast(1),
                1f
            )
            val target = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).roundToInt().coerceAtLeast(1),
                    (decoded.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }
            try {
                outFile.outputStream().use { out ->
                    val format = if (preserveAlphaPng) {
                        Bitmap.CompressFormat.PNG
                    } else {
                        Bitmap.CompressFormat.JPEG
                    }
                    target.compress(format, if (preserveAlphaPng) 100 else 92, out)
                    out.flush()
                }
            } finally {
                if (target !== decoded) decoded.recycle()
                target.recycle()
            }
            outFile.absolutePath
        }
    }

    fun deleteRemovedAssetFile(path: String?) {
        val trimmed = path?.trim().orEmpty()
        if (trimmed.isBlank()) return
        val file = File(trimmed)
        if (file.exists() && file.absolutePath.contains("university_profiles")) {
            file.delete()
        }
    }

    private fun profileAssetDir(profileId: String): File =
        File(File(context.filesDir, "university_profiles"), profileId)
}
