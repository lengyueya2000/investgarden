package com.investgarden.investgarden.state

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.investgarden.investgarden.data.Storage
import com.investgarden.investgarden.data.UpdateCheckResult
import com.investgarden.investgarden.data.UpdateInfo
import com.investgarden.investgarden.data.UpdateService
import com.investgarden.investgarden.logic.EXP_PER_RECORD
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
import java.util.UUID

private val WARM_MESSAGES = listOf(
    "今天也为小家伙加了餐，它摇着尾巴谢谢你 🐾",
    "又和用户一起走了一天，稳稳的感觉真好",
    "记录不是负担，是给未来的自己留的一盏灯",
    "小家伙吃得好开心，明天也要来哦",
    "你和小狗都更稳了一点，继续慢慢来",
)

class AppState(private val storage: Storage, private val context: Context) : ViewModel() {
    private val _records = MutableStateFlow(storage.records)
    val records: StateFlow<List<InvestRecord>> = _records.asStateFlow()

    private val _profile = MutableStateFlow(storage.profile)
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private val _autoCheck = MutableStateFlow(storage.autoCheck)
    val autoCheck: StateFlow<Boolean> = _autoCheck.asStateFlow()

    val todayCount: Int get() = recordsTodayCount(_records.value)
    val uniqueDaysCount: Int get() = uniqueDays(_records.value)

    // ---- 更新检测 ----
    private val _updateEvent = MutableStateFlow<UpdateInfo?>(null)
    val updateEvent: StateFlow<UpdateInfo?> = _updateEvent.asStateFlow()
    fun dismissUpdate() { _updateEvent.value = null }
    fun showUpdateDialog(info: UpdateInfo) { _updateEvent.value = info }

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

    fun openDownload(info: UpdateInfo) {
        if (info.downloadUrl.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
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
