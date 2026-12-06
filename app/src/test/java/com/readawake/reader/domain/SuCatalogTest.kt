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
        assertEquals("147/I, Green Road, Panthapath, Tejgaon, Dhaka-1215", SuCatalog.MAIN_ADDRESS)
        assertEquals(3, SuCatalog.CAMPUSES.size)
        assertEquals(6, SuCatalog.TEACHER_DESIGNATIONS.size)
        assertEquals(6, SuDocumentType.entries.size)
    }

    @Test
    fun `campus address helper resolves exact addresses for all three campuses`() {
        assertEquals(
            "147/I, Green Road, Panthapath, Tejgaon, Dhaka-1215",
            SuCatalog.campusAddressFor("Green Road (Panthapath) Campus")
        )
        assertEquals(
            "GPJA 146 Wireless Gate, 32 Gulshan-Badda Link Road, Dhaka-1212",
            SuCatalog.campusAddressFor("Mohakhali Campus")
        )
        assertEquals(
            "Ward No-75, Dasher Kandi, Khilgaon, Dhaka-1219",
            SuCatalog.campusAddressFor("Permanent Campus")
        )
        assertEquals(SuCatalog.MAIN_ADDRESS, SuCatalog.campusAddressFor("Unknown"))
    }

    @Test
    fun `template enum provides all 5 designer templates and backward-compatible legacy mapping`() {
        assertEquals(5, CoverTemplateId.entries.size)
        assertEquals(CoverTemplateId.CAMPUS_HERO, CoverTemplateId.fromName("CAMPUS_HERO"))
        assertEquals(CoverTemplateId.HERITAGE_CREST, CoverTemplateId.fromName("HERITAGE_CREST"))
        assertEquals(CoverTemplateId.MODERN_GEOMETRIC, CoverTemplateId.fromName("MODERN_GEOMETRIC"))
        assertEquals(CoverTemplateId.FORMAL_LAB, CoverTemplateId.fromName("FORMAL_LAB"))
        assertEquals(CoverTemplateId.MINIMAL_EXECUTIVE, CoverTemplateId.fromName("MINIMAL_EXECUTIVE"))

        // Legacy Room DB v6 compatibility
        assertEquals(CoverTemplateId.HERITAGE_CREST, CoverTemplateId.fromName("CLASSIC_SU"))
        assertEquals(CoverTemplateId.MODERN_GEOMETRIC, CoverTemplateId.fromName("MODERN_ACCENT"))
        assertEquals(CoverTemplateId.FORMAL_LAB, CoverTemplateId.fromName("FORMAL_BORDER"))
        assertEquals(CoverTemplateId.MINIMAL_EXECUTIVE, CoverTemplateId.fromName("MINIMAL_BW"))
    }

    @Test
    fun `official accent presets match SU brand hex palette`() {
        assertEquals(4, SuAccentPreset.entries.size)
        assertEquals(0xFF302080L, SuAccentPreset.SU_INDIGO.colorArgb)
        assertEquals(0xFF902080L, SuAccentPreset.SU_MAGENTA.colorArgb)
        assertEquals(0xFF007B8AL, SuAccentPreset.SU_TEAL.colorArgb)
        assertEquals(0xFF1A1A1AL, SuAccentPreset.PRINT_BLACK.colorArgb)
        assertEquals(0xFFE87722L, SuCatalog.BRAND_ORANGE_ARGB)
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
