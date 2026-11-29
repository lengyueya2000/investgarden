package com.investgarden.investgarden.state

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investgarden.investgarden.data.Intake
import com.investgarden.investgarden.data.Storage
import com.investgarden.investgarden.data.UpdateCheckResult
import com.investgarden.investgarden.data.UpdateInfo
import com.investgarden.investgarden.data.UpdateService
import com.investgarden.investgarden.logic.EXP_PER_RECORD
import com.investgarden.investgarden.logic.GirlRules
import com.investgarden.investgarden.logic.TreatCatalog
import com.investgarden.investgarden.logic.TreatCategory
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/** 下载状态：null=空闲；否则为进度百分比或错误信息 */
data class DownloadState(val downloading: Boolean, val percent: Int, val error: String? = null)

/** 购买食品的结果：ok 表示是否成功，message 为给用户的提示 */
data class BuyResult(val ok: Boolean, val message: String)

/** 喂食结果：ok 是否成功，expression 少女表情，routineDone 今日喝+吃是否均达成 */
data class FeedResult(
    val ok: Boolean,
    val message: String,
    val expression: String,
    val routineDone: Boolean,
)

private val WARM_MESSAGES = listOf(
    "今天也记了一笔，攒下的金币够她喝杯热可可了 ☕",
    "又认真走了一天，泡杯茶陪她慢慢歇会儿吧",
    "记录不是负担，是给未来的自己留的一杯甜",
    "今天的努力换来了金币，给她带份小甜点吧 🍰",
    "你和她都更稳了一点，明天也来一起喝杯奶茶吧",
)

class AppState(private val storage: Storage, private val context: Context) : ViewModel() {
    private val _records = MutableStateFlow(storage.records)
    val records: StateFlow<List<InvestRecord>> = _records.asStateFlow()

    private val _profile = MutableStateFlow(storage.profile)
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private val _autoCheck = MutableStateFlow(storage.autoCheck)
    val autoCheck: StateFlow<Boolean> = _autoCheck.asStateFlow()

    // ---- 少女日常 ----
    private val _pantry = MutableStateFlow(storage.pantry)
    val pantry: StateFlow<Map<String, Int>> = _pantry.asStateFlow()

    private val _intake = MutableStateFlow(storage.intake)
    val intake: StateFlow<Intake> = _intake.asStateFlow()

    init {
        // 首次判定必须在任何日期重置写入之前取值：库存为空且 intake 日期为空才赠送初始饮品与点心。
        val firstRun = storage.pantry.isEmpty() && storage.intake.date.isBlank()

        // 今日日期串（本地时区）；非当天或空日期一律重置并持久化。
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        if (_intake.value.date.isBlank() || _intake.value.date != today) {
            val reset = Intake(today, 0, 0)
            _intake.value = reset
            storage.intake = reset
        }

        if (firstRun) {
            val gift = mapOf("boba" to 1, "cookie" to 1)
            _pantry.value = gift
            storage.pantry = gift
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

    // ---- 少女日常：商店与喂食 ----

    /** 用金币购买一份饮料/美食，成功后扣币、库存 +1，并同步 Storage。 */
    fun buyTreat(id: String): BuyResult {
        val item = TreatCatalog.byId(id) ?: return BuyResult(false, "商品不存在")
        if (_profile.value.coins < item.price) {
            return BuyResult(false, "金币不够，继续记录攒金币吧")
        }
        val p = _profile.value.copy(coins = _profile.value.coins - item.price)
        _profile.value = p
        storage.profile = p
        val next = _pantry.value.toMutableMap().apply { this[id] = (this[id] ?: 0) + 1 }
        _pantry.value = next
        storage.pantry = next
        return BuyResult(true, "买到了${item.name}，已放进库存")
    }

    /** 从库存喂一份食品给少女：库存 -1、今日对应计数 +1，返回表情与日常达成状态。 */
    fun feedTreat(id: String): FeedResult {
        val item = TreatCatalog.byId(id) ?: return FeedResult(false, "库存里没有这份，先去商店买吧", "calm", false)
        val count = _pantry.value[id] ?: 0
        if (count <= 0) {
            return FeedResult(false, "库存里没有这份，先去商店买吧", "calm", false)
        }
        val nextPantry = _pantry.value.toMutableMap().apply {
            if (count <= 1) remove(id) else this[id] = count - 1
        }
        _pantry.value = nextPantry
        storage.pantry = nextPantry

        val current = _intake.value
        val nextIntake = if (item.category == TreatCategory.DRINK) {
            current.copy(drinks = current.drinks + 1)
        } else {
            current.copy(foods = current.foods + 1)
        }
        _intake.value = nextIntake
        storage.intake = nextIntake

        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val recent = if (item.category == TreatCategory.DRINK) "drink" else "food"
        val expression = GirlRules.expressionFor(hour, recent)
        val routineDone = GirlRules.isRoutineDone(nextIntake.drinks, nextIntake.foods)
        val verb = if (item.category == TreatCategory.DRINK) "喝了" else "吃了"
        return FeedResult(true, "少女${verb}${item.name}，心情不错", expression, routineDone)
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
