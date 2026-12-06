package com.readawake.reader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverPageCodecTest {

    @Test
    fun `student profile json round trip preserves all optional fields`() {
        val profile = StudentProfile(
            studentName = "Tanvir Hasan",
            studentId = "CSE2301029456",
            departmentCode = "CSE",
            batch = "29th",
            section = "A",
            campus = "Green Road (Panthapath) Campus",
            email = "tanvir@su.edu.bd",
            phone = "01700000000"
        )
        val encoded = CoverPageCodec.encodeStudentProfileJson(profile)
        val decoded = CoverPageCodec.decodeStudentProfileJson(encoded)
        assertEquals(profile, decoded)
    }

    @Test
    fun `group students json round trip preserves multiple student rows`() {
        val students = listOf(
            StudentEntry(studentName = "Ayesha Rahman", studentId = "EEE2202011", batch = "26th", section = "B"),
            StudentEntry(studentName = "সাকিব আল হাসান", studentId = "EEE2202012", batch = "26th", section = "B")
        )
        val json = CoverPageCodec.encodeStudentsJson(students)
        val restored = CoverPageCodec.decodeStudentsJson(json)
        assertEquals(students, restored)
    }

    @Test
    fun `export file name builder sanitizes course code and student id`() {
        val pdfName = CoverPageCodec.buildExportFileName(
            prefix = "SU_Cover",
            courseCode = "CSE 301/Lab",
            studentId = "23-010-294",
            extension = "pdf"
        )
        assertEquals("SU_Cover_CSE_301_Lab_23-010-294.pdf", pdfName)

        val fallbackMerged = CoverPageCodec.buildExportFileName(
            prefix = "SU_Submission",
            courseCode = "   ",
            studentId = "",
            extension = ".pdf"
        )
        assertEquals("SU_Submission_Course_Student.pdf", fallbackMerged)
    }

    @Test
    fun `cover page data preserves campus photo, watermark, and signature flags`() {
        val data = CoverPageData(
            templateId = CoverTemplateId.CAMPUS_HERO,
            campusPhotoPath = "/data/user/0/com.readawake.reader/files/cover_photos/campus.jpg",
            showWatermark = true,
            showSignatureBlock = true
        )
        assertEquals(CoverTemplateId.CAMPUS_HERO, data.templateId)
        assertEquals("/data/user/0/com.readawake.reader/files/cover_photos/campus.jpg", data.campusPhotoPath)
        assertTrue(data.showWatermark)
        assertTrue(data.showSignatureBlock)

        val defaults = CoverPageData()
        assertEquals("", defaults.campusPhotoPath)
        assertEquals(CampusPhotoPreset.AUTO_BY_CAMPUS, defaults.campusPhotoPreset)
        assertFalse(defaults.showSignatureBlock)
        assertTrue(defaults.showWatermark)
    }

    @Test
    fun `campus photo preset codec round-trips all presets with backward-compatible fallback`() {
        CampusPhotoPreset.entries.forEach { preset ->
            val encoded = CoverPageCodec.encodeCampusPhotoPreset(preset)
            val decoded = CoverPageCodec.decodeCampusPhotoPreset(encoded)
            assertEquals(preset, decoded)
        }

        // Case-insensitive match
        assertEquals(
            CampusPhotoPreset.MOHAKHALI,
            CoverPageCodec.decodeCampusPhotoPreset("mohakhali")
        )

        // Backward-compatible fallbacks for missing/legacy null/blank/unknown values
        assertEquals(
            CampusPhotoPreset.AUTO_BY_CAMPUS,
            CoverPageCodec.decodeCampusPhotoPreset(null)
        )
        assertEquals(
            CampusPhotoPreset.AUTO_BY_CAMPUS,
            CoverPageCodec.decodeCampusPhotoPreset("")
        )
        assertEquals(
            CampusPhotoPreset.AUTO_BY_CAMPUS,
            CoverPageCodec.decodeCampusPhotoPreset("LEGACY_UNKNOWN")
        )
    }

    @Test
    fun `auto campus photo preset resolves each SU campus to matching drawable preset`() {
        assertEquals(
            CampusPhotoPreset.PANTHAPATH,
            CampusPhotoPreset.AUTO_BY_CAMPUS.resolveForCampus("Green Road (Panthapath) Campus")
        )
        assertEquals(
            CampusPhotoPreset.MOHAKHALI,
            CampusPhotoPreset.AUTO_BY_CAMPUS.resolveForCampus("Mohakhali Campus")
        )
        assertEquals(
            CampusPhotoPreset.PERMANENT,
            CampusPhotoPreset.AUTO_BY_CAMPUS.resolveForCampus("Permanent Campus")
        )
        assertEquals(
            CampusPhotoPreset.CUSTOM_GALLERY,
            CampusPhotoPreset.CUSTOM_GALLERY.resolveForCampus("Mohakhali Campus")
        )
        assertEquals(
            CampusPhotoPreset.NONE,
            CampusPhotoPreset.NONE.resolveForCampus("Permanent Campus")
        )
    }

    @Test
    fun `multi-university filename builder prefixes sanitized short code`() {
        val diuPdf = CoverPageCodec.buildExportFilename(
            universityShortCode = "diu",
            kind = "Cover",
            courseCode = "CSE101",
            studentId = "230101",
            extension = "pdf"
        )
        assertEquals("DIU_Cover_CSE101_230101.pdf", diuPdf)

        val nsuMerged = CoverPageCodec.buildExportFilename(
            universityShortCode = " nsu/bd ",
            kind = "Submission",
            courseCode = "EEE 202",
            studentId = "22-015",
            extension = ".pdf"
        )
        assertEquals("NSU_BD_Submission_EEE_202_22-015.pdf", nsuMerged)

        val fallbackShort = CoverPageCodec.buildExportFilename(
            universityShortCode = "   ",
            kind = "Cover",
            courseCode = "BBA101",
            studentId = "1001",
            extension = "png"
        )
        assertEquals("SU_Cover_BBA101_1001.png", fallbackShort)
    }

    @Test
    fun `departments json round trip handles normal list and invalid inputs`() {
        val departments = listOf("CSE", "EEE", "BBA", "English")
        val json = CoverPageCodec.encodeDepartmentsJson(departments)
        assertEquals(departments, CoverPageCodec.decodeDepartmentsJson(json))

        assertEquals(emptyList<String>(), CoverPageCodec.decodeDepartmentsJson(null))
        assertEquals(emptyList<String>(), CoverPageCodec.decodeDepartmentsJson(""))
        assertEquals(emptyList<String>(), CoverPageCodec.decodeDepartmentsJson("not-json"))
    }
}
