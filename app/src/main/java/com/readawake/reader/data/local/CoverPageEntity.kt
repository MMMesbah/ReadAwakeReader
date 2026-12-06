package com.readawake.reader.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.readawake.reader.domain.CampusPhotoPreset
import com.readawake.reader.domain.CoverPageCodec
import com.readawake.reader.domain.CoverPageData
import com.readawake.reader.domain.CoverTemplateId
import com.readawake.reader.domain.SuDocumentType
import com.readawake.reader.domain.UniversityProfile
import java.time.LocalDate

@Entity(
    tableName = "cover_pages",
    indices = [Index(value = ["updatedAt"])]
)
data class CoverPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val updatedAt: Long,
    val documentType: String,
    val customDocumentType: String,
    val assignmentNo: String,
    val courseCode: String,
    val courseTitle: String,
    val topicTitle: String,
    val departmentCode: String,
    val semester: String,
    val submissionDateEpochDay: Long,
    val teacherName: String,
    val teacherDesignation: String,
    val teacherDepartment: String,
    val isGroupAssignment: Boolean,
    val studentsJson: String,
    val campus: String,
    val templateId: String,
    val accentColorId: String,
    val useBannerHeader: Boolean,
    val showLogo: Boolean,
    val showCampusFooter: Boolean,
    val campusPhotoPath: String = "",
    val showWatermark: Boolean = false,
    val showSignatureBlock: Boolean = false,
    val campusPhotoPreset: String = CampusPhotoPreset.AUTO_BY_CAMPUS.name,
    val universityProfileId: String = UniversityProfile.OFFICIAL_SU_ID
) {
    fun toDomain(): CoverPageData = CoverPageData(
        id = id,
        createdAt = createdAt,
        documentType = SuDocumentType.entries.firstOrNull { it.name == documentType }
            ?: SuDocumentType.ASSIGNMENT,
        customDocumentType = customDocumentType,
        assignmentNo = assignmentNo,
        courseCode = courseCode,
        courseTitle = courseTitle,
        topicTitle = topicTitle,
        departmentCode = departmentCode,
        semester = semester,
        submissionDate = runCatching { LocalDate.ofEpochDay(submissionDateEpochDay) }
            .getOrElse { LocalDate.now() },
        teacherName = teacherName,
        teacherDesignation = teacherDesignation,
        teacherDepartment = teacherDepartment,
        isGroupAssignment = isGroupAssignment,
        students = CoverPageCodec.decodeStudentsJson(studentsJson),
        campus = campus,
        templateId = CoverTemplateId.fromName(templateId),
        accentColorId = accentColorId,
        useBannerHeader = useBannerHeader,
        showLogo = showLogo,
        showCampusFooter = showCampusFooter,
        campusPhotoPreset = CoverPageCodec.decodeCampusPhotoPreset(campusPhotoPreset),
        campusPhotoPath = campusPhotoPath,
        showWatermark = showWatermark,
        showSignatureBlock = showSignatureBlock,
        universityProfileId = universityProfileId.ifBlank { UniversityProfile.OFFICIAL_SU_ID }
    )

    companion object {
        fun fromDomain(data: CoverPageData, updatedAt: Long = System.currentTimeMillis()): CoverPageEntity =
            CoverPageEntity(
                id = data.id,
                createdAt = data.createdAt,
                updatedAt = updatedAt,
                documentType = data.documentType.name,
                customDocumentType = data.customDocumentType,
                assignmentNo = data.assignmentNo,
                courseCode = data.courseCode,
                courseTitle = data.courseTitle,
                topicTitle = data.topicTitle,
                departmentCode = data.departmentCode,
                semester = data.semester,
                submissionDateEpochDay = data.submissionDate.toEpochDay(),
                teacherName = data.teacherName,
                teacherDesignation = data.teacherDesignation,
                teacherDepartment = data.teacherDepartment,
                isGroupAssignment = data.isGroupAssignment,
                studentsJson = CoverPageCodec.encodeStudentsJson(data.students),
                campus = data.campus,
                templateId = data.templateId.name,
                accentColorId = data.accentColorId,
                useBannerHeader = data.useBannerHeader,
                showLogo = data.showLogo,
                showCampusFooter = data.showCampusFooter,
                campusPhotoPath = data.campusPhotoPath,
                showWatermark = data.showWatermark,
                showSignatureBlock = data.showSignatureBlock,
                campusPhotoPreset = CoverPageCodec.encodeCampusPhotoPreset(data.campusPhotoPreset),
                universityProfileId = data.universityProfileId.ifBlank { UniversityProfile.OFFICIAL_SU_ID }
            )
    }
}
