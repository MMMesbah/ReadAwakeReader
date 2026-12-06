package com.readawake.reader.domain

import java.time.LocalDate

enum class CampusPhotoPreset(val label: String) {
    AUTO_BY_CAMPUS("Auto"),
    PERMANENT("Permanent"),
    PANTHAPATH("Panthapath"),
    MOHAKHALI("Mohakhali"),
    CUSTOM_GALLERY("Upload Photo"),
    NONE("No Photo");

    fun resolveForCampus(campus: String?): CampusPhotoPreset {
        if (this != AUTO_BY_CAMPUS) return this
        val normalized = campus?.trim().orEmpty()
        return when {
            normalized.contains("Permanent", ignoreCase = true) ||
                normalized.contains("Khilgaon", ignoreCase = true) -> PERMANENT
            normalized.contains("Mohakhali", ignoreCase = true) ||
                normalized.contains("Wireless", ignoreCase = true) -> MOHAKHALI
            normalized.contains("Panthapath", ignoreCase = true) ||
                normalized.contains("Green Road", ignoreCase = true) -> PANTHAPATH
            else -> PANTHAPATH
        }
    }

    companion object {
        fun fromName(name: String?): CampusPhotoPreset =
            entries.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) }
                ?: AUTO_BY_CAMPUS
    }
}

data class StudentProfile(
    val studentName: String = "",
    val studentId: String = "",
    val departmentCode: String = SuCatalog.DEFAULT_DEPARTMENT_CODE,
    val batch: String = "",
    val section: String = "",
    val campus: String = SuCatalog.CAMPUSES.first(),
    val email: String = "",
    val phone: String = ""
) {
    fun hasIdentity(): Boolean =
        studentName.isNotBlank() || studentId.isNotBlank() || batch.isNotBlank() || section.isNotBlank()

    fun toStudentEntry(): StudentEntry = StudentEntry(
        studentName = studentName,
        studentId = studentId,
        batch = batch,
        section = section,
        email = email,
        phone = phone
    )
}

data class StudentEntry(
    val studentName: String = "",
    val studentId: String = "",
    val batch: String = "",
    val section: String = "",
    val email: String = "",
    val phone: String = ""
) {
    fun toStudentProfile(departmentCode: String, campus: String): StudentProfile = StudentProfile(
        studentName = studentName.trim(),
        studentId = studentId.trim(),
        departmentCode = departmentCode,
        batch = batch.trim(),
        section = section.trim(),
        campus = campus,
        email = email.trim(),
        phone = phone.trim()
    )
}

data class CoverPageData(
    val id: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val documentType: SuDocumentType = SuDocumentType.ASSIGNMENT,
    val customDocumentType: String = "",
    val assignmentNo: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val topicTitle: String = "",
    val departmentCode: String = SuCatalog.DEFAULT_DEPARTMENT_CODE,
    val semester: String = SuCatalog.defaultSemesterFor(SuCatalog.DEFAULT_DEPARTMENT_CODE),
    val submissionDate: LocalDate = LocalDate.now(),
    val teacherName: String = "",
    val teacherDesignation: String = SuCatalog.TEACHER_DESIGNATIONS.first(),
    val teacherDepartment: String = SuCatalog.DEFAULT_DEPARTMENT_CODE,
    val isGroupAssignment: Boolean = false,
    val students: List<StudentEntry> = listOf(StudentEntry()),
    val campus: String = SuCatalog.CAMPUSES.first(),
    val templateId: CoverTemplateId = CoverTemplateId.HERITAGE_CREST,
    val accentColorId: String = SuAccentPreset.SU_INDIGO.id,
    val useBannerHeader: Boolean = false,
    val showLogo: Boolean = true,
    val showCampusFooter: Boolean = true,
    val campusPhotoPreset: CampusPhotoPreset = CampusPhotoPreset.AUTO_BY_CAMPUS,
    val campusPhotoPath: String = "",
    val showWatermark: Boolean = true,
    val showSignatureBlock: Boolean = false,
    val universityProfileId: String = UniversityProfile.OFFICIAL_SU_ID
) {
    val resolvedDocumentTypeTitle: String
        get() {
            val base = if (documentType == SuDocumentType.CUSTOM) {
                customDocumentType.trim().ifBlank { "Assignment" }
            } else {
                documentType.label
            }
            val num = assignmentNo.trim()
            return if (num.isNotBlank()) "$base — $num" else base
        }

    val primaryStudent: StudentEntry
        get() = students.firstOrNull() ?: StudentEntry()

    val effectiveAccentPreset: SuAccentPreset
        get() = SuAccentPreset.fromId(accentColorId)
}

data class CoverPageHistory(
    val items: List<CoverPageData> = emptyList()
)
