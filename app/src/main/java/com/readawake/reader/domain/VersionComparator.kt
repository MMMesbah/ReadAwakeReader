package com.readawake.reader.domain

object VersionComparator {

    fun normalizeVersion(version: String): String {
        return version.trim()
            .removePrefix("v")
            .removePrefix("V")
            .trim()
    }

    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        return compareVersions(latestTag, currentVersion) > 0
    }

    /**
     * Compares semantic/dotted versions (e.g. "v1.2.0" vs "1.1.9" or "1.0.0-beta.1" vs "1.0.0").
     * Returns > 0 if [first] > [second], 0 if equal, < 0 if [first] < [second].
     */
    fun compareVersions(first: String, second: String): Int {
        val normA = normalizeVersion(first)
        val normB = normalizeVersion(second)

        val parsedA = parse(normA)
        val parsedB = parse(normB)

        val maxLen = maxOf(parsedA.numbers.size, parsedB.numbers.size)
        for (i in 0 until maxLen) {
            val numA = parsedA.numbers.getOrElse(i) { 0 }
            val numB = parsedB.numbers.getOrElse(i) { 0 }
            if (numA != numB) {
                return numA.compareTo(numB)
            }
        }

        val preA = parsedA.preRelease
        val preB = parsedB.preRelease
        return when {
            preA == null && preB == null -> 0
            preA == null && preB != null -> 1
            preA != null && preB == null -> -1
            else -> (preA ?: "").compareTo(preB ?: "", ignoreCase = true)
        }
    }

    private data class ParsedVersion(
        val numbers: List<Int>,
        val preRelease: String?
    )

    private fun parse(normalized: String): ParsedVersion {
        val withoutBuildMeta = normalized.substringBefore('+')
        val dashIdx = withoutBuildMeta.indexOf('-')
        val core = if (dashIdx >= 0) withoutBuildMeta.substring(0, dashIdx) else withoutBuildMeta
        val pre = if (dashIdx >= 0) withoutBuildMeta.substring(dashIdx + 1).takeIf { it.isNotBlank() } else null

        val parts = core.split('.')
            .map { segment ->
                segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
            .ifEmpty { listOf(0) }

        return ParsedVersion(numbers = parts, preRelease = pre)
    }
}
