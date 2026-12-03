package com.readawake.reader.data.update

import com.readawake.reader.domain.VersionComparator
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ReleaseInfo(
    val tagName: String,
    val normalizedVersion: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlUrl: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val latestVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object UpdateChecker {

    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/MMMesbah/ReadAwakeReader/releases/latest"

    suspend fun checkForUpdates(currentVersion: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(LATEST_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ReadAwakeReader/$currentVersion")
                }

                val statusCode = connection.responseCode
                if (statusCode == HttpURLConnection.HTTP_OK) {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    parseLatestReleaseJson(body, currentVersion)
                } else if (statusCode == HttpURLConnection.HTTP_NOT_FOUND) {
                    UpdateCheckResult.Error("No published GitHub releases found yet.")
                } else {
                    UpdateCheckResult.Error("Unable to check for updates (HTTP $statusCode).")
                }
            } catch (_: IOException) {
                UpdateCheckResult.Error("Network unavailable. Check your internet connection.")
            } catch (e: Exception) {
                UpdateCheckResult.Error(e.message ?: "Failed to check for updates.")
            } finally {
                connection?.disconnect()
            }
        }

    fun parseLatestReleaseJson(
        jsonBody: String,
        currentVersion: String
    ): UpdateCheckResult {
        return try {
            val json = JSONObject(jsonBody)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return UpdateCheckResult.Error("Release tag is missing from server response.")
            }

            val htmlUrl = json.optString(
                "html_url",
                "https://github.com/MMMesbah/ReadAwakeReader/releases"
            ).trim()
            val releaseNotes = json.optString("body", "").trim()

            var apkDownloadUrl: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val url = asset.optString("browser_download_url", "").trim()
                    if (name.endsWith(".apk", ignoreCase = true) && url.isNotEmpty()) {
                        apkDownloadUrl = url
                        break
                    }
                }
            }

            val normalized = VersionComparator.normalizeVersion(tagName)
            val resolvedDownloadUrl = apkDownloadUrl ?: htmlUrl

            if (VersionComparator.isNewerVersion(tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        tagName = tagName,
                        normalizedVersion = normalized,
                        releaseNotes = releaseNotes,
                        downloadUrl = resolvedDownloadUrl,
                        htmlUrl = htmlUrl
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(latestVersion = normalized)
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error("Invalid update metadata received.")
        }
    }
}
