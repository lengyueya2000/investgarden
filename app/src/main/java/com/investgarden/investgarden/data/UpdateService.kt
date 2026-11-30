package com.investgarden.investgarden.data

import android.util.Log
import com.investgarden.investgarden.BuildConfig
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
        private const val TAG = "InvestGardenUpdate"
        /** 评审 B1：版本单一来源，值来自 build.gradle.kts 的 buildConfigField(APP_VERSION)。 */
        val APP_VERSION: String get() = BuildConfig.APP_VERSION

        /** GitHub 仓库 owner/repo 只允许这些字符，防止插值进入 URL 造成路径注入。 */
        private val SAFE_SEGMENT = Regex("[A-Za-z0-9_.-]+")
        /** 版本号只取前缀：`v2.0.7` / `V2.0.7` / `2.10.0-beta` → 数字部分。 */
        private val VERSION_PREFIX = Regex("^[vV]?(\\d+(?:\\.\\d+)*)")
    }

    suspend fun check(): Pair<UpdateCheckResult, UpdateInfo?> = withContext(Dispatchers.IO) {
        if (!safeSegment(owner) || !safeSegment(repo)) {
            Log.w(TAG, "Invalid update source owner/repo: '$owner'/'$repo'")
            return@withContext UpdateCheckResult.NO_SOURCE to null
        }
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
                // 评审 B4：404 表示仓库/发布不存在，是"无可用来源"而非"已是最新"。
                // 复用 NO_SOURCE 避免新增枚举项破坏 ProfilePage 的穷举 when。
                404 -> {
                    Log.w(TAG, "GitHub release endpoint returned 404 for '$owner/$repo'")
                    return@withContext UpdateCheckResult.NO_SOURCE to null
                }
                200 -> {
                    val body = conn.inputStream.use { it.bufferedReader().readText() }
                    val info = parse(JSONObject(body))
                    if (info == null) {
                        // 评审 B4：没有任何合法 APK asset 时，不用 asset[0] 兜底，明确失败。
                        Log.w(TAG, "No APK asset found in release payload for '$owner/$repo'")
                        return@withContext UpdateCheckResult.FAILED to null
                    }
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

    /** owner/repo 段合法性校验；非空且全部为 [A-Za-z0-9_.-]。 */
    internal fun safeSegment(segment: String): Boolean = SAFE_SEGMENT.matches(segment)

    /**
     * 从 release JSON 中挑出可安装的 APK asset：文件名以 `.apk` 结尾（忽略大小写），
     * 且 content_type 为 APK 或 octet-stream；同时必须有有效 asset id 供下载端点使用。
     * 没有任何符合项时返回 null（绝不用 assets[0] 兜底）。
     */
    private fun parse(json: JSONObject): UpdateInfo? {
        val tag = json.optString("tag_name", "")
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name", "").lowercase()
            val contentType = a.optString("content_type", "").lowercase()
            val isApkName = name.endsWith(".apk")
            val isApkType = contentType == "application/vnd.android.package-archive" ||
                contentType == "application/octet-stream"
            val id = a.optLong("id", 0L)
            if (isApkName && isApkType && id > 0L) {
                return UpdateInfo(
                    version = if (tag.startsWith("v", ignoreCase = true)) tag.drop(1) else tag,
                    tagName = tag,
                    changelog = json.optString("body", ""),
                    assetId = id,
                )
            }
        }
        return null
    }

    /**
     * 解析 APK 真实下载直链：请求 asset API（octet-stream），跟随 302 到
     * release-assets.githubusercontent.com（国内可达），返回最终 URL 供浏览器下载。
     * 只建立连接取重定向地址，不读取文件内容，因此很快。
     */
    suspend fun resolveDownloadUrl(assetId: Long, owner: String, repo: String): String? =
        withContext(Dispatchers.IO) {
            if (assetId <= 0L || !safeSegment(owner) || !safeSegment(repo)) return@withContext null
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
                val resolved = conn.url.toString()
                // 评审 B4：交给浏览器前确认 https 方案，避免 http/自定义 scheme 被 ACTION_VIEW 打开。
                return@withContext if (isHttpsUrl(resolved)) resolved else null
            } catch (_: Exception) {
                return@withContext null
            } finally {
                conn?.disconnect()
            }
        }

    /** 仅允许 https 方案；大小写不敏感（ scheme 在 URL 中规范为小写，这里仍做防御）。 */
    internal fun isHttpsUrl(value: String): Boolean =
        value.startsWith("https://", ignoreCase = true)

    /**
     * 下载 APK 到 [outFile]。走 api.github.com asset 端点 + application/octet-stream，
     * HttpURLConnection 自动跟随 302 到 release-assets.githubusercontent.com（国内可达），
     * 彻底绕开不可达的 github.com 下载页。
     */
    suspend fun downloadApk(assetId: Long, owner: String, repo: String, outFile: File, onProgress: DownloadProgress): Boolean =
        withContext(Dispatchers.IO) {
            if (assetId <= 0L || !safeSegment(owner) || !safeSegment(repo)) return@withContext false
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

    /**
     * 语义化版本比较：只解析版本字符串的[数字前缀]，忽略 `v`/`V` 前缀与 `-beta` 等后缀；
     * 逐段比较全部组件，短的一方按 0 补齐，因此 "2.10.0" > "2.0.6"。
     */
    fun isNewer(remote: String): Boolean {
        val cur = parseNumbers(currentVersion)
        val rem = parseNumbers(remote)
        val size = maxOf(cur.size, rem.size)
        for (i in 0 until size) {
            val a = if (i < cur.size) cur[i] else 0
            val b = if (i < rem.size) rem[i] else 0
            if (b > a) return true
            if (b < a) return false
        }
        return false
    }

    /** 只取数字前缀并按 `.` 拆段；非法/缺失段视为 0。 */
    private fun parseNumbers(v: String): List<Int> {
        val prefix = VERSION_PREFIX.find(v)?.groupValues?.get(1) ?: return emptyList()
        return prefix.split(".").map { it.toIntOrNull() ?: 0 }
    }
}
