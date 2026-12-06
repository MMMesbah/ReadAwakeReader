package com.readawake.reader.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UniversityProfileTest {

    @Test
    fun `official SU preset has canonical defaults and non-deletable flag`() {
        val su = UniversityProfile.OFFICIAL_SU_PRESET
        assertEquals("su_official", UniversityProfile.OFFICIAL_SU_ID)
        assertEquals(UniversityProfile.OFFICIAL_SU_ID, su.id)
        assertEquals("Sonargaon University (SU)", su.name)
        assertEquals("SU", su.shortCode)
        assertTrue(su.isOfficialPreset)
        assertEquals(15, su.customDepartments.size)
        assertEquals(0xFF302080L, su.primaryColorArgb)
        assertEquals(0xFF902080L, su.secondaryColorArgb)
        assertEquals(8, UniversityProfile.ACADEMIC_COLOR_PALETTE.size)
    }

    @Test
    fun `custom university profile shortCode sanitizes symbols and falls back to initials`() {
        val explicit = UniversityProfile(
            id = "u1",
            name = "Dhaka International University",
            shortCode = " diu-bd! ",
            isOfficialPreset = false
        )
        assertFalse(explicit.isOfficialPreset)
        assertEquals("DIU-BD", explicit.sanitizedShortCode())

        val blankShort = UniversityProfile(
            id = "u2",
            name = "North South University",
            shortCode = "   ",
            isOfficialPreset = false
        )
        assertEquals("NSU", blankShort.sanitizedShortCode())
    }

    @Test
    fun `semester options and defaults work cleanly for tri, bi, and annual systems`() {
        val springRef = LocalDate.of(2026, 2, 15)
        val summerRef = LocalDate.of(2026, 7, 1)
        val fallRef = LocalDate.of(2026, 11, 10)

        val triOptions = UniversityProfile.semesterOptionsForSystem(InstitutionSemesterSystem.TRI_SEMESTER, springRef)
        assertEquals(listOf("Spring 2026", "Summer 2026", "Fall 2026", "Spring 2027", "Summer 2027", "Fall 2027"), triOptions)
        assertEquals("Spring 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.TRI_SEMESTER, springRef))
        assertEquals("Summer 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.TRI_SEMESTER, summerRef))
        assertEquals("Fall 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.TRI_SEMESTER, fallRef))

        val biOptions = UniversityProfile.semesterOptionsForSystem(InstitutionSemesterSystem.BI_SEMESTER, springRef)
        assertEquals(listOf("Spring 2026", "Fall 2026", "Spring 2027", "Fall 2027"), biOptions)
        assertEquals("Spring 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.BI_SEMESTER, springRef))
        assertEquals("Fall 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.BI_SEMESTER, summerRef))

        val annualOptions = UniversityProfile.semesterOptionsForSystem(InstitutionSemesterSystem.ANNUAL_YEAR, springRef)
        assertTrue("1st Year (2026)" in annualOptions)
        assertTrue("4th Year (2026)" in annualOptions)
        assertTrue("Annual 2026" in annualOptions)
        assertEquals("Annual 2026", UniversityProfile.defaultSemesterForSystem(InstitutionSemesterSystem.ANNUAL_YEAR, springRef))
    }

    @Test
    fun `comma and newline separated department parser cleans and deduplicates entries`() {
        val parsed = UniversityProfile.parseDepartmentsInput("CSE, EEE, , BBA\nEnglish, CSE, Law ")
        assertEquals(listOf("CSE", "EEE", "BBA", "English", "Law"), parsed)
    }

    @Test
    fun `cover page data defaults backward-compatibly to su_official`() {
        val data = CoverPageData()
        assertEquals("su_official", data.universityProfileId)
        assertEquals(UniversityProfile.OFFICIAL_SU_ID, data.universityProfileId)
    }
}
