package com.investgarden.investgarden.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** 下载进度回调：(已下载字节, 总字节) */
typealias DownloadProgress = (Long, Long) -> Unit

/** 来自 GitHub Release 的更新信息 */
data class UpdateInfo(
    val version: String,
    val tagName: String,
    val changelog: String,
    val downloadUrl: String,
    /** GitHub asset 数字 id，用于走 api.github.com 下载（绕开国内不可达的 github.com 网页） */
    val assetId: Long = 0L,
)

enum class UpdateCheckResult { AVAILABLE, UP_TO_DATE, NO_SOURCE, FAILED }

/** 通过 GitHub Releases API 检测最新版本（系统 HttpURLConnection，零第三方依赖） */
class UpdateService(
    private val currentVersion: String,
    private val owner: String,
    private val repo: String,
) {
    companion object {
        const val APP_VERSION = "2.0.6"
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
        var assetId = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "").lowercase()
                if (name.endsWith(".apk")) {
                    download = a.optString("browser_download_url", "")
                    assetId = a.optLong("id", 0L)
                    break
                }
            }
            if (download.isEmpty() && assets.length() > 0) {
                val a = assets.getJSONObject(0)
                download = a.optString("browser_download_url", "")
                assetId = a.optLong("id", 0L)
            }
        }
        return UpdateInfo(
            version = tag.removePrefix("v"),
            tagName = tag,
            changelog = json.optString("body", ""),
            downloadUrl = download,
            assetId = assetId,
        )
    }

    /**
     * 解析 APK 真实下载直链：请求 asset API（octet-stream），跟随 302 到
     * release-assets.githubusercontent.com（国内可达），返回最终 URL 供浏览器下载。
     * 只建立连接取重定向地址，不读取文件内容，因此很快。
     */
    suspend fun resolveDownloadUrl(assetId: Long, owner: String, repo: String): String? =
        withContext(Dispatchers.IO) {
            if (assetId <= 0L) return@withContext null
            val url = URL("https://api.github.com/repos/$owner/$repo/releases/assets/$assetId")
            var conn: HttpURLConnection? = null
            try {
                conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 15000
                conn.readTimeout = 15000
                conn.setRequestProperty("Accept", "application/octet-stream")
                conn.setRequestProperty("User-Agent", "InvestGarden-Android")
                conn.instanceFollowRedirects = true
                if (conn.responseCode != 200) return@withContext null
                return@withContext conn.url.toString()
            } catch (_: Exception) {
                return@withContext null
            } finally {
                conn?.disconnect()
            }
        }

    /**
     * 下载 APK 到 [outFile]。走 api.github.com asset 端点 + application/octet-stream，
     * HttpURLConnection 自动跟随 302 到 release-assets.githubusercontent.com（国内可达），
     * 彻底绕开不可达的 github.com 下载页。
     */
    suspend fun downloadApk(assetId: Long, owner: String, repo: String, outFile: File, onProgress: DownloadProgress): Boolean =
        withContext(Dispatchers.IO) {
            if (assetId <= 0L) return@withContext false
            val url = URL("https://api.github.com/repos/$owner/$repo/releases/assets/$assetId")
            var conn: HttpURLConnection? = null
            try {
                conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.setRequestProperty("Accept", "application/octet-stream")
                conn.setRequestProperty("User-Agent", "InvestGarden-Android")
                conn.instanceFollowRedirects = true
                if (conn.responseCode != 200) return@withContext false
                val total = conn.contentLength.toLong()
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            onProgress(downloaded, total)
                        }
                    }
                }
                return@withContext outFile.length() > 0L
            } catch (_: Exception) {
                outFile.delete()
                return@withContext false
            } finally {
                conn?.disconnect()
            }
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
