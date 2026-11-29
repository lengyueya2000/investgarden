package com.investgarden.investgarden.data

import android.content.Context
import com.investgarden.investgarden.model.InvestRecord
import com.investgarden.investgarden.model.Profile
import org.json.JSONArray
import org.json.JSONObject

/** 本地持久化：SharedPreferences + org.json */
class Storage(context: Context) {
    private val prefs = context.getSharedPreferences("investgarden", Context.MODE_PRIVATE)

    var records: List<InvestRecord>
        get() {
            val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
            return try {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { InvestRecord.fromJson(arr.getJSONObject(it)) }
                    .sortedByDescending { it.dateMillis }
            } catch (_: Exception) {
                emptyList()
            }
        }
        set(value) {
            val arr = JSONArray()
            value.forEach { arr.put(it.toJson()) }
            prefs.edit().putString(KEY_RECORDS, arr.toString()).apply()
        }

    var profile: Profile
        get() {
            val raw = prefs.getString(KEY_PROFILE, null) ?: return Profile()
            return try {
                Profile.fromJson(JSONObject(raw))
            } catch (_: Exception) {
                Profile()
            }
        }
        set(value) {
            prefs.edit().putString(KEY_PROFILE, value.toJson().toString()).apply()
        }

    var repoOwner: String
        get() = prefs.getString(KEY_OWNER, DEFAULT_OWNER) ?: DEFAULT_OWNER
        set(value) { prefs.edit().putString(KEY_OWNER, value.trim()).apply() }

    var repoName: String
        get() = prefs.getString(KEY_REPO, DEFAULT_REPO) ?: DEFAULT_REPO
        set(value) { prefs.edit().putString(KEY_REPO, value.trim()).apply() }

    var autoCheck: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CHECK, false)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_CHECK, value).apply() }

    var lastCheck: Long
        get() = prefs.getLong(KEY_LAST_CHECK, 0L)
        set(value) { prefs.edit().putLong(KEY_LAST_CHECK, value).apply() }

    /** 少女日常：食品库存（id -> 份数），由 PantryCodec 编解码 */
    var pantry: Map<String, Int>
        get() = PantryCodec.decodePantry(prefs.getString(KEY_PANTRY, null))
        set(value) { prefs.edit().putString(KEY_PANTRY, PantryCodec.encodePantry(value)).apply() }

    /** 少女日常：今日吃喝记录（日期串 + 杯数/份数），由 IntakeCodec 编解码 */
    var intake: Intake
        get() = IntakeCodec.decode(prefs.getString(KEY_INTAKE, null))
        set(value) { prefs.edit().putString(KEY_INTAKE, IntakeCodec.encode(value)).apply() }

    companion object {
        private const val KEY_RECORDS = "ig_native_records"
        private const val KEY_PROFILE = "ig_native_profile"
        private const val KEY_OWNER = "ig_native_repo_owner"
        private const val KEY_REPO = "ig_native_repo_name"
        private const val KEY_AUTO_CHECK = "ig_native_auto_check"
        private const val KEY_LAST_CHECK = "ig_native_last_check"
        private const val KEY_PANTRY = "ig_native_pantry"
        private const val KEY_INTAKE = "ig_native_intake"
        const val DEFAULT_OWNER = "lengyueya2000"
        const val DEFAULT_REPO = "investgarden"
    }
}
