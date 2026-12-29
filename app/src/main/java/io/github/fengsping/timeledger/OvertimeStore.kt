package io.github.fengsping.timeledger

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.dataStore by preferencesDataStore("overtime")

/** DataStore 本地持久化：加班记录 + 设置，均以 JSON 字符串存储 */
class OvertimeStore(private val context: Context) {
    private val keyRecords = stringPreferencesKey("records")
    private val keySettings = stringPreferencesKey("settings")
    private val keyLang = stringPreferencesKey("lang")
    private val keyIntroShown = booleanPreferencesKey("intro_shown")
    private val keyReminderEnabled = booleanPreferencesKey("reminder_enabled")
    private val keyReminderHour = intPreferencesKey("reminder_hour")
    private val keyReminderMinute = intPreferencesKey("reminder_minute")
    private val keyReminderNext = longPreferencesKey("reminder_next")
    private val keyReminderLastFire = longPreferencesKey("reminder_last_fire")

    suspend fun loadReminder(): ReminderConfig {
        val prefs = context.dataStore.data.first()
        return ReminderConfig(
            enabled = prefs[keyReminderEnabled] ?: ReminderConfig().enabled,
            hour = prefs[keyReminderHour] ?: ReminderConfig().hour,
            minute = prefs[keyReminderMinute] ?: ReminderConfig().minute,
        )
    }

    suspend fun loadReminderNext(): Long = context.dataStore.data.first()[keyReminderNext] ?: 0L

    suspend fun saveReminderNext(t: Long) {
        context.dataStore.edit { it[keyReminderNext] = t }
    }

    suspend fun loadReminderLastFire(): Long = context.dataStore.data.first()[keyReminderLastFire] ?: 0L

    suspend fun saveReminderLastFire(t: Long) {
        context.dataStore.edit { it[keyReminderLastFire] = t }
    }

    suspend fun saveReminder(cfg: ReminderConfig) {
        context.dataStore.edit {
            it[keyReminderEnabled] = cfg.enabled
            it[keyReminderHour] = cfg.hour
            it[keyReminderMinute] = cfg.minute
        }
    }

    suspend fun loadIntroShown(): Boolean = context.dataStore.data.first()[keyIntroShown] ?: false

    suspend fun saveIntroShown() {
        context.dataStore.edit { it[keyIntroShown] = true }
    }

    suspend fun loadLang(): AppLang = AppLang.fromKey(context.dataStore.data.first()[keyLang])

    suspend fun saveLang(lang: AppLang) {
        context.dataStore.edit { it[keyLang] = lang.key }
    }

    suspend fun loadRecords(): List<OvertimeRecord> {
        val json = context.dataStore.data.first()[keyRecords] ?: "[]"
        val arr = JSONArray(json)
        val list = mutableListOf<OvertimeRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                OvertimeRecord(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    date = o.getString("date"),
                    startMinute = o.getInt("start"),
                    endMinute = o.getInt("end"),
                    type = OvertimeType.fromName(o.optString("type", "WEEKDAY")),
                    note = o.optString("note", ""),
                    durationMinute = if (o.has("duration") && !o.isNull("duration"))
                        o.getInt("duration") else null,
                )
            )
        }
        return list.sortedWith(compareBy({ it.date }, { it.startMinute }))
    }

    suspend fun saveRecords(records: List<OvertimeRecord>) {
        val arr = JSONArray()
        for (r in records) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("date", r.date)
                    put("start", r.startMinute)
                    put("end", r.endMinute)
                    put("type", r.type.name)
                    put("note", r.note)
                    put("duration", r.durationMinute ?: JSONObject.NULL)
                }
            )
        }
        context.dataStore.edit { it[keyRecords] = arr.toString() }
    }

    suspend fun loadSettings(): RateConfig {
        val json = context.dataStore.data.first()[keySettings] ?: return RateConfig()
        return try {
            val o = JSONObject(json)
            // 兼容旧版：旧数据可能只有月薪（monthlySalary），此时按月薪÷21.75天÷8小时折算时薪
            var hourly = if (o.has("hourlyRate") && !o.isNull("hourlyRate"))
                o.getDouble("hourlyRate") else 0.0
            if (hourly <= 0) {
                val ms = o.optDouble("monthlySalary", 0.0)
                val days = o.optDouble("workDays", 21.75)
                val hours = o.optDouble("workHours", 8.0)
                if (ms > 0 && days > 0 && hours > 0) hourly = ms / days / hours
            }
            RateConfig(
                enablePayCalc = o.optBoolean("enablePayCalc", true),
                useMultiplier = o.optBoolean("useMultiplier", true),
                hourlyRate = hourly,
                weekdayMultiplier = o.optDouble("multWeekday", 1.5),
                weekendMultiplier = o.optDouble("multWeekend", 2.0),
                holidayMultiplier = o.optDouble("multHoliday", 3.0),
            )
        } catch (e: Exception) {
            RateConfig()
        }
    }

    suspend fun saveSettings(cfg: RateConfig) {
        val o = JSONObject().apply {
            put("enablePayCalc", cfg.enablePayCalc)
            put("useMultiplier", cfg.useMultiplier)
            put("hourlyRate", cfg.hourlyRate)
            put("multWeekday", cfg.weekdayMultiplier)
            put("multWeekend", cfg.weekendMultiplier)
            put("multHoliday", cfg.holidayMultiplier)
        }
        context.dataStore.edit { it[keySettings] = o.toString() }
    }
}
