package com.readawake.reader.data.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun picksApkAssetUrlWhenNewerVersionIsAvailable() {
        val json = """
            {
              "tag_name": "v1.2.0",
              "html_url": "https://github.com/MMMesbah/ReadAwakeReader/releases/tag/v1.2.0",
              "body": "Added TTS and Reading Ruler.",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt"
                },
                {
                  "name": "ReadAwakeReader-v1.2.0.apk",
                  "browser_download_url": "https://example.com/ReadAwakeReader-v1.2.0.apk"
                }
              ]
            }
        """.trimIndent()

        val result = UpdateChecker.parseLatestReleaseJson(json, currentVersion = "1.0.0")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val release = (result as UpdateCheckResult.UpdateAvailable).release
        assertEquals("v1.2.0", release.tagName)
        assertEquals("1.2.0", release.normalizedVersion)
        assertEquals("Added TTS and Reading Ruler.", release.releaseNotes)
        assertEquals("https://example.com/ReadAwakeReader-v1.2.0.apk", release.downloadUrl)
    }

    @Test
    fun fallsBackToHtmlUrlWhenNoApkAssetExists() {
        val json = """
            {
              "tag_name": "V2.0.0",
              "html_url": "https://github.com/MMMesbah/ReadAwakeReader/releases/tag/V2.0.0",
              "assets": []
            }
        """.trimIndent()

        val result = UpdateChecker.parseLatestReleaseJson(json, currentVersion = "1.5.0")
        assertTrue(result is UpdateCheckResult.UpdateAvailable)
        val release = (result as UpdateCheckResult.UpdateAvailable).release
        assertEquals(
            "https://github.com/MMMesbah/ReadAwakeReader/releases/tag/V2.0.0",
            release.downloadUrl
        )
    }

    @Test
    fun returnsUpToDateWhenTagMatchesOrIsOlder() {
        val json = """
            {
              "tag_name": "v1.0.0",
              "html_url": "https://github.com/MMMesbah/ReadAwakeReader/releases/tag/v1.0.0",
              "assets": []
            }
        """.trimIndent()

        val equalResult = UpdateChecker.parseLatestReleaseJson(json, currentVersion = "1.0.0")
        assertTrue(equalResult is UpdateCheckResult.UpToDate)
        assertEquals("1.0.0", (equalResult as UpdateCheckResult.UpToDate).latestVersion)

        val newerLocal = UpdateChecker.parseLatestReleaseJson(json, currentVersion = "1.1.0")
        assertTrue(newerLocal is UpdateCheckResult.UpToDate)
    }

    @Test
    fun returnsErrorWhenTagMissingOrJsonInvalid() {
        val missingTag = UpdateChecker.parseLatestReleaseJson("""{"html_url":"https://example.com"}""", "1.0.0")
        assertTrue(missingTag is UpdateCheckResult.Error)

        val malformed = UpdateChecker.parseLatestReleaseJson("{not valid json", "1.0.0")
        assertTrue(malformed is UpdateCheckResult.Error)
    }
}
