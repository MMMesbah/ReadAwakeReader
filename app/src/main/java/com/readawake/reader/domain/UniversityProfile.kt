package com.readawake.reader.domain

import java.time.LocalDate
import java.util.Locale

enum class InstitutionSemesterSystem(val label: String, val shortLabel: String) {
    TRI_SEMESTER("Tri-Semester (Spring/Summer/Fall)", "Tri-Semester"),
    BI_SEMESTER("Bi-Semester (Spring/Fall)", "Bi-Semester"),
    ANNUAL_YEAR("Annual / Year", "Annual / Year");

    companion object {
        fun fromName(raw: String?): InstitutionSemesterSystem =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: TRI_SEMESTER
    }
}

data class AcademicBrandColor(
    val id: String,
    val label: String,
    val colorArgb: Long
)

data class UniversityProfile(
    val id: String,
    val name: String,
    val shortCode: String,
    val tagline: String = "",
    val address: String = "",
    val semesterSystem: InstitutionSemesterSystem = InstitutionSemesterSystem.TRI_SEMESTER,
    val primaryColorArgb: Long = 0xFF302080L,
    val secondaryColorArgb: Long = 0xFF902080L,
    val crestLogoPath: String? = null,
    val bannerLogoPath: String? = null,
    val campusPhotoPath: String? = null,
    val customDepartments: List<String> = emptyList(),
    val isOfficialPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun sanitizedShortCode(): String {
        val cleaned = shortCode.trim()
            .replace(Regex("[^A-Za-z0-9_-]+"), "")
            .uppercase(Locale.ENGLISH)
        if (cleaned.isNotBlank()) return cleaned
        val initials = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it.first().isLetterOrDigit() }
            .take(4)
            .joinToString("") { it.first().uppercaseChar().toString() }
        return initials.ifBlank { "UNI" }
    }

    fun semesterOptions(referenceDate: LocalDate = LocalDate.now()): List<String> =
        semesterOptionsForSystem(semesterSystem, referenceDate)

    fun defaultSemester(referenceDate: LocalDate = LocalDate.now()): String =
        defaultSemesterForSystem(semesterSystem, referenceDate)

    companion object {
        const val OFFICIAL_SU_ID = "su_official"

        val ACADEMIC_COLOR_PALETTE: List<AcademicBrandColor> = listOf(
            AcademicBrandColor("indigo", "Indigo", 0xFF302080L),
            AcademicBrandColor("maroon", "Maroon", 0xFF7B1E3AL),
            AcademicBrandColor("forest_green", "Forest Green", 0xFF1B5E20L),
            AcademicBrandColor("royal_blue", "Royal Blue", 0xFF1565C0L),
            AcademicBrandColor("crimson", "Crimson", 0xFFB71C1CL),
            AcademicBrandColor("teal", "Teal", 0xFF00796BL),
            AcademicBrandColor("slate_navy", "Slate Navy", 0xFF1F3A5FL),
            AcademicBrandColor("charcoal", "Charcoal", 0xFF2B2D36L)
        )

        val OFFICIAL_SU_PRESET: UniversityProfile = UniversityProfile(
            id = OFFICIAL_SU_ID,
            name = SuCatalog.UNIVERSITY_NAME,
            shortCode = "SU",
            tagline = SuCatalog.UNIVERSITY_TAGLINE,
            address = SuCatalog.MAIN_ADDRESS,
            semesterSystem = InstitutionSemesterSystem.TRI_SEMESTER,
            primaryColorArgb = 0xFF302080L,
            secondaryColorArgb = 0xFF902080L,
            crestLogoPath = null,
            bannerLogoPath = null,
            campusPhotoPath = null,
            customDepartments = SuCatalog.DEPARTMENTS.map { it.code },
            isOfficialPreset = true,
            createdAt = 0L
        )

        fun semesterOptionsForSystem(
            system: InstitutionSemesterSystem,
            referenceDate: LocalDate = LocalDate.now()
        ): List<String> {
            val year = referenceDate.year
            return when (system) {
                InstitutionSemesterSystem.TRI_SEMESTER -> buildList {
                    for (y in year..(year + 1)) {
                        listOf("Spring", "Summer", "Fall").forEach { s -> add("$s $y") }
                    }
                }
                InstitutionSemesterSystem.BI_SEMESTER -> buildList {
                    for (y in year..(year + 1)) {
                        listOf("Spring", "Fall").forEach { s -> add("$s $y") }
                    }
                }
                InstitutionSemesterSystem.ANNUAL_YEAR -> listOf(
                    "1st Year ($year)",
                    "2nd Year ($year)",
                    "3rd Year ($year)",
                    "4th Year ($year)",
                    "Annual $year",
                    "Annual ${year + 1}"
                )
            }
        }

        fun defaultSemesterForSystem(
            system: InstitutionSemesterSystem,
            referenceDate: LocalDate = LocalDate.now()
        ): String {
            val year = referenceDate.year
            val month = referenceDate.monthValue
            return when (system) {
                InstitutionSemesterSystem.TRI_SEMESTER -> {
                    val season = when (month) {
                        in 1..4 -> "Spring"
                        in 5..8 -> "Summer"
                        else -> "Fall"
                    }
                    "$season $year"
                }
                InstitutionSemesterSystem.BI_SEMESTER -> {
                    val season = if (month in 1..6) "Spring" else "Fall"
                    "$season $year"
                }
                InstitutionSemesterSystem.ANNUAL_YEAR -> "Annual $year"
            }
        }

        fun parseDepartmentsInput(raw: String): List<String> =
            raw.split(',', '\n')
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
    }
}
