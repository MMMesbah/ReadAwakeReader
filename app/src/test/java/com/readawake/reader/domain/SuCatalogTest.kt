package com.readawake.reader.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuCatalogTest {

    @Test
    fun `catalog contains all 15 Sonargaon University departments grouped into 3 faculties`() {
        assertEquals(15, SuCatalog.DEPARTMENTS.size)
        assertEquals(10, SuCatalog.departmentsByFaculty[SuFaculty.SCIENCE_ENGINEERING]?.size)
        assertEquals(1, SuCatalog.departmentsByFaculty[SuFaculty.BUSINESS]?.size)
        assertEquals(4, SuCatalog.departmentsByFaculty[SuFaculty.ARTS_HUMANITIES]?.size)
        assertEquals("Sonargaon University (SU)", SuCatalog.UNIVERSITY_NAME)
        assertEquals("We will rise up, We will shine", SuCatalog.UNIVERSITY_TAGLINE)
        assertEquals("147/I, Green Road, Panthapath, Tejgaon, Dhaka", SuCatalog.MAIN_ADDRESS)
        assertEquals(3, SuCatalog.CAMPUSES.size)
        assertEquals(6, SuCatalog.TEACHER_DESIGNATIONS.size)
        assertEquals(6, SuDocumentType.entries.size)
    }

    @Test
    fun `official accent presets match SU brand hex palette`() {
        assertEquals(4, SuAccentPreset.entries.size)
        assertEquals(0xFF302080L, SuAccentPreset.SU_INDIGO.colorArgb)
        assertEquals(0xFF902080L, SuAccentPreset.SU_MAGENTA.colorArgb)
        assertEquals(0xFF007B8AL, SuAccentPreset.SU_TEAL.colorArgb)
        assertEquals(0xFF1A1A1AL, SuAccentPreset.PRINT_BLACK.colorArgb)
    }

    @Test
    fun `tri-semester departments generate Spring Summer Fall for current and next year`() {
        val ref = LocalDate.of(2026, 12, 6)
        val cseOptions = SuCatalog.semesterOptionsFor("CSE", ref)
        assertEquals(
            listOf(
                "Spring 2026",
                "Summer 2026",
                "Fall 2026",
                "Spring 2027",
                "Summer 2027",
                "Fall 2027"
            ),
            cseOptions
        )
        assertEquals("Fall 2026", SuCatalog.defaultSemesterFor("CSE", LocalDate.of(2026, 12, 6)))
        assertEquals("Spring 2026", SuCatalog.defaultSemesterFor("BBA / MBA / EMBA", LocalDate.of(2026, 2, 10)))
        assertEquals("Summer 2026", SuCatalog.defaultSemesterFor("EEE", LocalDate.of(2026, 6, 15)))
    }

    @Test
    fun `bi-semester departments exclude Summer semester`() {
        val ref = LocalDate.of(2026, 12, 6)
        val lawOptions = SuCatalog.semesterOptionsFor("LLB / LLM", ref)
        assertEquals(
            listOf("Spring 2026", "Fall 2026", "Spring 2027", "Fall 2027"),
            lawOptions
        )
        assertFalse(lawOptions.any { it.startsWith("Summer") })
        assertTrue(SuCatalog.defaultSemesterFor("NAME", LocalDate.of(2026, 5, 10)) == "Spring 2026")
        assertTrue(SuCatalog.defaultSemesterFor("Bangla", LocalDate.of(2026, 9, 1)) == "Fall 2026")
    }
}
