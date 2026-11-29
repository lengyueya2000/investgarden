package com.investgarden.investgarden.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/** 来自 GitHub Release 的更新信息 */
data class UpdateInfo(
    val version: String,
    val tagName: String,
    val changelog: String,
    val downloadUrl: String,
)

enum class UpdateCheckResult { AVAILABLE, UP_TO_DATE, NO_SOURCE, FAILED }

/** 通过 GitHub Releases API 检测最新版本（系统 HttpURLConnection，零第三方依赖） */
class UpdateService(
    private val currentVersion: String,
    private val owner: String,
    private val repo: String,
) {
    companion object {
        const val APP_VERSION = "2.0.1"
    }

    suspend fun check(): Pair<UpdateCheckResult, UpdateInfo?> = withContext(Dispatchers.IO) {
        if (owner.isEmpty() || repo.isEmpty()) return@withContext UpdateCheckResult.NO_SOURCE to null
        val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
        var conn: HttpURLConnection? = null
        try {
            conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "InvestGarden-Android")
            when (conn.responseCode) {
                404 -> return@withContext UpdateCheckResult.UP_TO_DATE to null
                200 -> {
                    val body = conn.inputStream.use { it.bufferedReader().readText() }
                    val info = parse(JSONObject(body))
                    val result = if (isNewer(info.version)) UpdateCheckResult.AVAILABLE else UpdateCheckResult.UP_TO_DATE
                    return@withContext result to info
                }
                else -> return@withContext UpdateCheckResult.FAILED to null
            }
        } catch (_: Exception) {
            return@withContext UpdateCheckResult.FAILED to null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parse(json: JSONObject): UpdateInfo {
        val tag = json.optString("tag_name", "")
        val assets = json.optJSONArray("assets")
        var download = ""
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "").lowercase()
                if (name.endsWith(".apk")) {
                    download = a.optString("browser_download_url", "")
                    break
                }
            }
            if (download.isEmpty() && assets.length() > 0) {
                download = assets.getJSONObject(0).optString("browser_download_url", "")
            }
        }
        return UpdateInfo(
            version = tag.removePrefix("v"),
            tagName = tag,
            changelog = json.optString("body", ""),
            downloadUrl = download,
        )
    }

    /** 语义化版本比较，供测试与内部使用 */
    fun isNewer(remote: String): Boolean {
        val cur = parseNumbers(currentVersion)
        val rem = parseNumbers(remote)
        for (i in 0 until 3) {
            val a = if (i < cur.size) cur[i] else 0
            val b = if (i < rem.size) rem[i] else 0
            if (b > a) return true
            if (b < a) return false
        }
        return false
    }

    private fun parseNumbers(v: String): List<Int> = v.split(".").map { part ->
        part.filter { it.isDigit() }.toIntOrNull() ?: 0
    }
}
