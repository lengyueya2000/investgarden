package com.investgarden.investgarden.state

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investgarden.investgarden.data.Storage
import com.investgarden.investgarden.data.UpdateCheckResult
import com.investgarden.investgarden.data.UpdateInfo
import com.investgarden.investgarden.data.UpdateService
import com.investgarden.investgarden.logic.EXP_PER_RECORD
import com.investgarden.investgarden.logic.RoomCatalog
import com.investgarden.investgarden.logic.RoomRules
import com.investgarden.investgarden.logic.applyDayCountBadges
import com.investgarden.investgarden.logic.COINS_PER_RECORD
import com.investgarden.investgarden.logic.applyRecord
import com.investgarden.investgarden.logic.recordsTodayCount
import com.investgarden.investgarden.logic.uniqueDays
import com.investgarden.investgarden.model.InvestRecord
import com.investgarden.investgarden.model.Profile
import com.investgarden.investgarden.model.RecordResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/** 下载状态：null=空闲；否则为进度百分比或错误信息 */
data class DownloadState(val downloading: Boolean, val percent: Int, val error: String? = null)

/** 购买家具的结果：ok 表示是否成功，message 为给用户的提示 */
data class BuyResult(val ok: Boolean, val message: String)

private val WARM_MESSAGES = listOf(
    "今天也为小屋添了一笔，花园也跟着热闹起来 🌱",
    "又和用户一起走了一天，稳稳的感觉真好",
    "记录不是负担，是给未来的自己留的一盏灯",
    "小屋又丰富了一点，明天也来坐坐吧",
    "你和记录都更稳了一点，继续慢慢来",
)

class AppState(private val storage: Storage, private val context: Context) : ViewModel() {
    private val _records = MutableStateFlow(storage.records)
    val records: StateFlow<List<InvestRecord>> = _records.asStateFlow()

    private val _profile = MutableStateFlow(storage.profile)
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private val _autoCheck = MutableStateFlow(storage.autoCheck)
    val autoCheck: StateFlow<Boolean> = _autoCheck.asStateFlow()

    private val _decor = MutableStateFlow(storage.decor)
    val decor: StateFlow<Set<String>> = _decor.asStateFlow()
    private val _layout = MutableStateFlow(storage.layout)
    val layout: StateFlow<Map<String, String>> = _layout.asStateFlow()

    init {
        // 仅当家具与摆位都为空时才赠送初始地毯，避免覆盖用户已有的摆放
        if (_decor.value.isEmpty() && _layout.value.isEmpty()) {
            _decor.value = setOf("rug")
            _layout.value = mapOf("floor_1" to "rug")
            storage.decor = _decor.value
            storage.layout = _layout.value
        }
    }

    val todayCount: Int get() = recordsTodayCount(_records.value)
    val uniqueDaysCount: Int get() = uniqueDays(_records.value)

    // ---- 更新检测 ----
    private val _updateEvent = MutableStateFlow<UpdateInfo?>(null)
    val updateEvent: StateFlow<UpdateInfo?> = _updateEvent.asStateFlow()
    fun dismissUpdate() { _updateEvent.value = null }
    fun showUpdateDialog(info: UpdateInfo) { _updateEvent.value = info }

    private val _downloadState = MutableStateFlow(DownloadState(false, 0))
    val downloadState: StateFlow<DownloadState> = _downloadState.asStateFlow()

    /**
     * 下载并安装更新：走 api.github.com asset 端点（国内可达），不依赖 github.com 网页。
     */
    fun downloadAndInstall(info: UpdateInfo) {
        if (_downloadState.value.downloading) return
        _downloadState.value = DownloadState(true, 0)
        viewModelScope.launch {
            val file = File(context.cacheDir, "update-${info.version}.apk")
            val ok = buildUpdateService().downloadApk(
                assetId = info.assetId,
                owner = storage.repoOwner,
                repo = storage.repoName,
                outFile = file,
                onProgress = { done, total ->
                    val pct = if (total > 0) (done * 100 / total).toInt() else 0
                    _downloadState.value = DownloadState(true, pct)
                },
            )
            if (!ok) {
                _downloadState.value = DownloadState(false, 0, "下载失败，请检查网络后重试")
                return@launch
            }
            _downloadState.value = DownloadState(false, 100)
            try {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val install = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(install)
            } catch (_: Exception) {
                _downloadState.value = DownloadState(false, 0, "无法打开安装界面")
            }
        }
    }

    fun buildUpdateService() = UpdateService(UpdateService.APP_VERSION, storage.repoOwner, storage.repoName)

    /** 启动自动检查：仅当开启且距上次 > 24h */
    fun autoCheckOnStartup() {
        if (!storage.autoCheck) return
        val last = storage.lastCheck
        if (last != 0L && System.currentTimeMillis() - last < 24 * 60 * 60 * 1000L) return
        storage.lastCheck = System.currentTimeMillis()
        viewModelScope.launch {
            val (result, info) = buildUpdateService().check()
            if (result == UpdateCheckResult.AVAILABLE) _updateEvent.value = info
        }
    }

    suspend fun checkForUpdate(): Pair<UpdateCheckResult, UpdateInfo?> {
        val result = buildUpdateService().check()
        storage.lastCheck = System.currentTimeMillis()
        return result
    }

    /**
     * 跳转浏览器下载：先把 asset 端点解析成可达的 CDN 直链，再用浏览器打开。
     * 解析失败时回退到 api.github.com 的 asset 端点。
     */
    fun openInBrowser(info: UpdateInfo) {
        _downloadState.value = DownloadState(true, 0)
        viewModelScope.launch {
            val service = buildUpdateService()
            val resolved = service.resolveDownloadUrl(info.assetId, storage.repoOwner, storage.repoName)
            _downloadState.value = DownloadState(false, 0)
            val url = resolved ?: "https://api.github.com/repos/${storage.repoOwner}/${storage.repoName}/releases/assets/${info.assetId}"
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                dismissUpdate()
            } catch (_: Exception) {
                _downloadState.value = DownloadState(false, 0, "无法打开浏览器，请安装浏览器后重试")
            }
        }
    }

    fun setDarkMode(value: Boolean) {
        val p = _profile.value.copy(darkMode = value)
        _profile.value = p
        storage.profile = p
    }

    fun setSound(value: Boolean) {
        val p = _profile.value.copy(soundOn = value)
        _profile.value = p
        storage.profile = p
    }

    fun setAutoCheck(value: Boolean) {
        storage.autoCheck = value
        _autoCheck.value = value
    }

    // ---- 装扮小屋 ----

    fun buyFurniture(id: String): BuyResult {
        val item = RoomCatalog.byId(id) ?: return BuyResult(false, "家具不存在")
        if (id in _decor.value) return BuyResult(false, "已经拥有这件家具")
        if (_profile.value.coins < item.price) return BuyResult(false, "金币不够，继续记录攒金币吧")
        val slot = RoomRules.firstEmptySlot(item.category, _layout.value)
            ?: return BuyResult(false, "该类摆位已满，先移除一件吧")
        val p = _profile.value.copy(coins = _profile.value.coins - item.price)
        _profile.value = p
        storage.profile = p
        _decor.value = _decor.value + id
        _layout.value = _layout.value + (slot to id)
        storage.decor = _decor.value
        storage.layout = _layout.value
        return BuyResult(true, "买到了${item.name}，已摆进小屋")
    }

    fun placeOwnedFurniture(id: String): Boolean {
        val item = RoomCatalog.byId(id) ?: return false
        if (id !in _decor.value) return false
        if (_layout.value.values.contains(id)) return false
        val slot = RoomRules.firstEmptySlot(item.category, _layout.value) ?: return false
        _layout.value = _layout.value + (slot to id)
        storage.layout = _layout.value
        return true
    }

    fun moveFurniture(fromSlot: String, toSlot: String): Boolean {
        if (!RoomRules.canMove(fromSlot, toSlot)) return false
        val id = _layout.value[fromSlot] ?: return false
        if (toSlot in _layout.value) return false
        val next = _layout.value.toMutableMap().apply {
            remove(fromSlot)
            put(toSlot, id)
        }
        _layout.value = next
        storage.layout = next
        return true
    }

    fun removeFurniture(slot: String): Boolean {
        if (slot !in _layout.value) return false
        val next = _layout.value.toMutableMap().apply { remove(slot) }
        _layout.value = next
        storage.layout = next
        return true
    }

    /** 记录一笔投资，返回结算结果用于庆祝动画 */
    fun addRecord(assets: Double, profit: Double, note: String): RecordResult {
        val now = System.currentTimeMillis()
        val record = InvestRecord(
            id = UUID.randomUUID().toString(),
            dateMillis = now,
            assets = assets,
            profit = profit,
            note = note,
        )
        val oldLevel = _profile.value.level
        val newProfile = applyRecord(_profile.value, record, now)
        val finalProfile = newProfile.copy(
            badges = applyDayCountBadges(newProfile.badges, uniqueDaysCount + 1)
        )
        _records.value = listOf(record) + _records.value
        _profile.value = finalProfile
        storage.records = _records.value
        storage.profile = finalProfile

        val count = recordsTodayCount(_records.value)
        val message = WARM_MESSAGES[(record.dateMillis / 86_400_000L + count - 1).mod(WARM_MESSAGES.size).toInt()]
        return RecordResult(
            expGained = EXP_PER_RECORD,
            coinsGained = COINS_PER_RECORD,
            streak = finalProfile.streak,
            leveledUp = finalProfile.level > oldLevel,
            newLevel = finalProfile.level,
            message = message,
            todayCount = count,
        )
    }

    class Factory(private val storage: Storage, private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AppState(storage, context) as T
    }
}
