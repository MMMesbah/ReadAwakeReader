package com.readawake.reader.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.InstitutionSemesterSystem
import com.readawake.reader.domain.UniversityProfile

@Entity(tableName = "university_profiles")
data class UniversityProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val shortCode: String,
    val tagline: String,
    val address: String,
    val semesterSystem: String,
    val primaryColorArgb: Long,
    val secondaryColorArgb: Long,
    val crestLogoPath: String?,
    val bannerLogoPath: String?,
    val campusPhotoPath: String?,
    val customDepartmentsJson: String,
    val isOfficialPreset: Boolean,
    val createdAt: Long
) {
    fun toDomain(): UniversityProfile = UniversityProfile(
        id = id,
        name = name,
        shortCode = shortCode,
        tagline = tagline,
        address = address,
        semesterSystem = InstitutionSemesterSystem.fromName(semesterSystem),
        primaryColorArgb = primaryColorArgb,
        secondaryColorArgb = secondaryColorArgb,
        crestLogoPath = crestLogoPath?.takeIf { it.isNotBlank() },
        bannerLogoPath = bannerLogoPath?.takeIf { it.isNotBlank() },
        campusPhotoPath = campusPhotoPath?.takeIf { it.isNotBlank() },
        customDepartments = CoverPageCodec.decodeDepartmentsJson(customDepartmentsJson),
        isOfficialPreset = isOfficialPreset,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(profile: UniversityProfile): UniversityProfileEntity =
            UniversityProfileEntity(
                id = profile.id,
                name = profile.name.trim(),
                shortCode = profile.sanitizedShortCode(),
                tagline = profile.tagline.trim(),
                address = profile.address.trim(),
                semesterSystem = profile.semesterSystem.name,
                primaryColorArgb = profile.primaryColorArgb,
                secondaryColorArgb = profile.secondaryColorArgb,
                crestLogoPath = profile.crestLogoPath?.takeIf { it.isNotBlank() },
                bannerLogoPath = profile.bannerLogoPath?.takeIf { it.isNotBlank() },
                campusPhotoPath = profile.campusPhotoPath?.takeIf { it.isNotBlank() },
                customDepartmentsJson = CoverPageCodec.encodeDepartmentsJson(profile.customDepartments),
                isOfficialPreset = profile.isOfficialPreset,
                createdAt = profile.createdAt
            )
    }
}
