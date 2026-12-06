package com.readawake.reader.domain

import org.junit.Assert.assertEquals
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
}
