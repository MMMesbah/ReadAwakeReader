package com.readawake.reader.domain

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

object CoverPageCodec {

    fun encodeStudentsJson(students: List<StudentEntry>): String {
        val array = JSONArray()
        students.forEach { entry ->
            val obj = JSONObject()
                .put("studentName", entry.studentName)
                .put("studentId", entry.studentId)
                .put("batch", entry.batch)
                .put("section", entry.section)
                .put("email", entry.email)
                .put("phone", entry.phone)
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeStudentsJson(json: String?): List<StudentEntry> {
        if (json.isNullOrBlank()) return listOf(StudentEntry())
        return runCatching {
            val array = JSONArray(json)
            val list = ArrayList<StudentEntry>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                list.add(
                    StudentEntry(
                        studentName = obj.optString("studentName", ""),
                        studentId = obj.optString("studentId", ""),
                        batch = obj.optString("batch", ""),
                        section = obj.optString("section", ""),
                        email = obj.optString("email", ""),
                        phone = obj.optString("phone", "")
                    )
                )
            }
            list.ifEmpty { listOf(StudentEntry()) }
        }.getOrElse { listOf(StudentEntry()) }
    }

    fun encodeStudentProfileJson(profile: StudentProfile): String {
        return JSONObject()
            .put("studentName", profile.studentName)
            .put("studentId", profile.studentId)
            .put("departmentCode", profile.departmentCode)
            .put("batch", profile.batch)
            .put("section", profile.section)
            .put("campus", profile.campus)
            .put("email", profile.email)
            .put("phone", profile.phone)
            .toString()
    }

    fun decodeStudentProfileJson(json: String?): StudentProfile {
        if (json.isNullOrBlank()) return StudentProfile()
        return runCatching {
            val obj = JSONObject(json)
            StudentProfile(
                studentName = obj.optString("studentName", ""),
                studentId = obj.optString("studentId", ""),
                departmentCode = obj.optString("departmentCode", SuCatalog.DEFAULT_DEPARTMENT_CODE)
                    .ifBlank { SuCatalog.DEFAULT_DEPARTMENT_CODE },
                batch = obj.optString("batch", ""),
                section = obj.optString("section", ""),
                campus = obj.optString("campus", SuCatalog.CAMPUSES.first())
                    .ifBlank { SuCatalog.CAMPUSES.first() },
                email = obj.optString("email", ""),
                phone = obj.optString("phone", "")
            )
        }.getOrElse { StudentProfile() }
    }

    fun encodeCampusPhotoPreset(preset: CampusPhotoPreset): String = preset.name

    fun decodeCampusPhotoPreset(raw: String?): CampusPhotoPreset =
        CampusPhotoPreset.fromName(raw)

    fun encodeDepartmentsJson(departments: List<String>): String {
        val array = JSONArray()
        departments.map { it.trim() }.filter { it.isNotBlank() }.distinct().forEach {
            array.put(it)
        }
        return array.toString()
    }

    fun decodeDepartmentsJson(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val value = array.optString(i, "").trim()
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrElse { emptyList() }
    }

    fun buildExportFilename(
        universityShortCode: String = "SU",
        kind: String = "Cover",
        courseCode: String,
        studentId: String,
        extension: String
    ): String {
        val safeShort = sanitizeSegment(universityShortCode).uppercase(Locale.ENGLISH).ifBlank { "SU" }
        val safeKind = sanitizeSegment(kind).ifBlank { "Cover" }
        return buildExportFileName(
            prefix = "${safeShort}_${safeKind}",
            courseCode = courseCode,
            studentId = studentId,
            extension = extension
        )
    }

    fun buildExportFileName(
        prefix: String,
        courseCode: String,
        studentId: String,
        extension: String
    ): String {
        val safeCourse = sanitizeSegment(courseCode).ifBlank { "Course" }
        val safeId = sanitizeSegment(studentId).ifBlank { "Student" }
        val safePrefix = sanitizeSegment(prefix).ifBlank { "SU_Cover" }
        return "${safePrefix}_${safeCourse}_${safeId}.${extension.trimStart('.')}"
    }

    private fun sanitizeSegment(raw: String): String {
        return raw.trim()
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
    }
}
