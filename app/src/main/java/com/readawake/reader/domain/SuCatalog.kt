package com.readawake.reader.domain

import java.time.LocalDate

enum class SuFaculty(val label: String) {
    SCIENCE_ENGINEERING("Faculty of Science & Engineering"),
    BUSINESS("Faculty of Business"),
    ARTS_HUMANITIES("Faculty of Arts & Humanities")
}

enum class SuSemesterSystem {
    TRI_SEMESTER,
    BI_SEMESTER
}

data class SuDepartment(
    val code: String,
    val name: String,
    val faculty: SuFaculty,
    val semesterSystem: SuSemesterSystem
)

enum class SuDocumentType(val label: String) {
    ASSIGNMENT("Assignment"),
    LAB_REPORT("Lab Report"),
    EXPERIMENT("Experiment"),
    CASE_STUDY("Case Study"),
    PROJECT_REPORT("Project Report"),
    CUSTOM("Custom")
}

enum class SuAccentPreset(
    val id: String,
    val label: String,
    val colorArgb: Long
) {
    SU_INDIGO("su_indigo", "SU Indigo", 0xFF302080L),
    SU_MAGENTA("su_magenta", "SU Magenta", 0xFF902080L),
    SU_TEAL("su_teal", "SU Teal", 0xFF007B8AL),
    PRINT_BLACK("print_black", "Print Black", 0xFF1A1A1AL);

    companion object {
        const val PROFILE_BRAND_ID = "profile_brand"

        fun fromId(id: String?): SuAccentPreset =
            entries.firstOrNull { it.id == id } ?: SU_INDIGO
    }
}

enum class CoverTemplateId(
    val label: String,
    val subtitle: String,
    val defaultBannerHeader: Boolean,
    val defaultWatermark: Boolean,
    val defaultSignatureBlock: Boolean
) {
    CAMPUS_HERO(
        label = "Campus Hero",
        subtitle = "Campus photo scrim & crest badge",
        defaultBannerHeader = false,
        defaultWatermark = false,
        defaultSignatureBlock = false
    ),
    HERITAGE_CREST(
        label = "Heritage Crest",
        subtitle = "Luxury crest, ribbon & watermark",
        defaultBannerHeader = false,
        defaultWatermark = true,
        defaultSignatureBlock = false
    ),
    MODERN_GEOMETRIC(
        label = "Modern Geo",
        subtitle = "Diagonal polygons & banner layout",
        defaultBannerHeader = true,
        defaultWatermark = false,
        defaultSignatureBlock = false
    ),
    FORMAL_LAB(
        label = "Formal Lab",
        subtitle = "Precision table & signature grid",
        defaultBannerHeader = false,
        defaultWatermark = false,
        defaultSignatureBlock = true
    ),
    MINIMAL_EXECUTIVE(
        label = "Minimal B&W",
        subtitle = "Print-friendly editorial monochrome",
        defaultBannerHeader = false,
        defaultWatermark = false,
        defaultSignatureBlock = false
    );

    companion object {
        fun fromName(name: String?): CoverTemplateId {
            entries.firstOrNull { it.name == name }?.let { return it }
            return when (name) {
                "CLASSIC_SU" -> HERITAGE_CREST
                "MODERN_ACCENT" -> MODERN_GEOMETRIC
                "FORMAL_BORDER" -> FORMAL_LAB
                "MINIMAL_BW" -> MINIMAL_EXECUTIVE
                else -> HERITAGE_CREST
            }
        }
    }
}

object SuCatalog {
    const val UNIVERSITY_NAME = "Sonargaon University (SU)"
    const val UNIVERSITY_TAGLINE = "We will rise up, We will shine"
    const val MAIN_ADDRESS = "147/I, Green Road, Panthapath, Tejgaon, Dhaka-1215"
    const val DEFAULT_DEPARTMENT_CODE = "CSE"
    const val BRAND_ORANGE_ARGB = 0xFFE87722L

    val CAMPUS_ADDRESSES: Map<String, String> = mapOf(
        "Green Road (Panthapath) Campus" to "147/I, Green Road, Panthapath, Tejgaon, Dhaka-1215",
        "Mohakhali Campus" to "GPJA 146 Wireless Gate, 32 Gulshan-Badda Link Road, Dhaka-1212",
        "Permanent Campus" to "Ward No-75, Dasher Kandi, Khilgaon, Dhaka-1219"
    )

    val CAMPUSES: List<String> = CAMPUS_ADDRESSES.keys.toList()

    fun campusAddressFor(campus: String?): String {
        val trimmed = campus?.trim().orEmpty()
        return CAMPUS_ADDRESSES.entries.firstOrNull {
            it.key.equals(trimmed, ignoreCase = true)
        }?.value ?: MAIN_ADDRESS
    }

    val TEACHER_DESIGNATIONS: List<String> = listOf(
        "Lecturer",
        "Senior Lecturer",
        "Assistant Professor",
        "Associate Professor",
        "Professor",
        "Adjunct Faculty"
    )

    val DEPARTMENTS: List<SuDepartment> = listOf(
        // Faculty of Science & Engineering
        SuDepartment(
            code = "CSE",
            name = "Department of Computer Science & Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        SuDepartment(
            code = "EEE",
            name = "Department of Electrical & Electronic Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        SuDepartment(
            code = "ME",
            name = "Department of Mechanical Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        SuDepartment(
            code = "CE",
            name = "Department of Civil Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        SuDepartment(
            code = "TE",
            name = "Department of Textile Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        SuDepartment(
            code = "NAME",
            name = "Department of Naval Architecture & Marine Engineering",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "BARC",
            name = "Department of Architecture",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "AMT",
            name = "Department of Apparel Manufacture & Technology",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "FDT",
            name = "Department of Fashion Design & Technology",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "BS",
            name = "Department of Basic Science",
            faculty = SuFaculty.SCIENCE_ENGINEERING,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        // Faculty of Business
        SuDepartment(
            code = "BBA / MBA / EMBA",
            name = "Department of Business Administration",
            faculty = SuFaculty.BUSINESS,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        ),
        // Faculty of Arts & Humanities
        SuDepartment(
            code = "LLB / LLM",
            name = "Department of Law",
            faculty = SuFaculty.ARTS_HUMANITIES,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "Bangla",
            name = "Department of Bangla Language & Literature",
            faculty = SuFaculty.ARTS_HUMANITIES,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "JMS",
            name = "Department of Journalism & Media Studies",
            faculty = SuFaculty.ARTS_HUMANITIES,
            semesterSystem = SuSemesterSystem.BI_SEMESTER
        ),
        SuDepartment(
            code = "GED",
            name = "Department of General Education",
            faculty = SuFaculty.ARTS_HUMANITIES,
            semesterSystem = SuSemesterSystem.TRI_SEMESTER
        )
    )

    val departmentsByFaculty: Map<SuFaculty, List<SuDepartment>> =
        DEPARTMENTS.groupBy { it.faculty }

    fun findDepartment(codeOrName: String?): SuDepartment? {
        if (codeOrName.isNullOrBlank()) return null
        val trimmed = codeOrName.trim()
        return DEPARTMENTS.firstOrNull {
            it.code.equals(trimmed, ignoreCase = true) ||
                it.name.equals(trimmed, ignoreCase = true)
        }
    }

    fun semesterOptionsFor(
        departmentCode: String,
        referenceDate: LocalDate = LocalDate.now()
    ): List<String> {
        val dept = findDepartment(departmentCode)
        val system = dept?.semesterSystem ?: SuSemesterSystem.TRI_SEMESTER
        val seasons = when (system) {
            SuSemesterSystem.TRI_SEMESTER -> listOf("Spring", "Summer", "Fall")
            SuSemesterSystem.BI_SEMESTER -> listOf("Spring", "Fall")
        }
        val year = referenceDate.year
        return buildList {
            for (y in year..(year + 1)) {
                for (season in seasons) {
                    add("$season $y")
                }
            }
        }
    }

    fun defaultSemesterFor(
        departmentCode: String,
        referenceDate: LocalDate = LocalDate.now()
    ): String {
        val dept = findDepartment(departmentCode)
        val system = dept?.semesterSystem ?: SuSemesterSystem.TRI_SEMESTER
        val month = referenceDate.monthValue
        val season = when (system) {
            SuSemesterSystem.TRI_SEMESTER -> when (month) {
                in 1..4 -> "Spring"
                in 5..8 -> "Summer"
                else -> "Fall"
            }
            SuSemesterSystem.BI_SEMESTER -> when (month) {
                in 1..6 -> "Spring"
                else -> "Fall"
            }
        }
        return "$season ${referenceDate.year}"
    }
}
