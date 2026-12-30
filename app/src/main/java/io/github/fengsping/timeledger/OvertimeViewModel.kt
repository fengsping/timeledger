package io.github.fengsping.timeledger

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val latest: String) : UpdateState
    data class Newer(val latest: String) : UpdateState
    data object Failed : UpdateState
}

private const val RELEASES_API = "https://api.github.com/repos/fengsping/timeledger/releases/latest"

private fun parseVersion(v: String): List<Int> {
    val t = v.trim().removePrefix("v").removePrefix("V")
    return t.split(".").mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
}

private fun isNewerVersion(latest: String, current: String): Boolean {
    val a = parseVersion(latest)
    val b = parseVersion(current)
    val n = maxOf(a.size, b.size)
    for (i in 0 until n) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

data class MonthSummary(
    val recordCount: Int,
    val totalHours: Double,
    val weekdayHours: Double,
    val weekendHours: Double,
    val holidayHours: Double,
    val totalPay: Double,
)

class OvertimeViewModel(app: Application) : AndroidViewModel(app) {
    private val store = OvertimeStore(app)
    private val appContext = app.applicationContext

    private val _records = MutableStateFlow<List<OvertimeRecord>>(emptyList())
    val records: StateFlow<List<OvertimeRecord>> = _records

    private val _settings = MutableStateFlow(RateConfig())
    val settings: StateFlow<RateConfig> = _settings

    private val _lang = MutableStateFlow(AppLang.SYSTEM)
    val lang: StateFlow<AppLang> = _lang

    private val _introShown = MutableStateFlow(false)
    val introShown: StateFlow<Boolean> = _introShown

    private val _introLoaded = MutableStateFlow(false)
    val introLoaded: StateFlow<Boolean> = _introLoaded

    private val _reminder = MutableStateFlow(ReminderConfig())
    val reminder: StateFlow<ReminderConfig> = _reminder

    private val _reminderNext = MutableStateFlow(0L)
    val reminderNext: StateFlow<Long> = _reminderNext
    private val _reminderLastFire = MutableStateFlow(0L)
    val reminderLastFire: StateFlow<Long> = _reminderLastFire

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState

    private val _year = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    val year: StateFlow<Int> = _year

    private val _month = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    val month: StateFlow<Int> = _month

    // 统计页独立的月份（可与日历页不同）
    private val _statsYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    val statsYear: StateFlow<Int> = _statsYear

    private val _statsMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    val statsMonth: StateFlow<Int> = _statsMonth

    init {
        viewModelScope.launch {
            _records.value = store.loadRecords()
            _settings.value = store.loadSettings()
            _lang.value = store.loadLang()
            _introShown.value = store.loadIntroShown()
            _introLoaded.value = true
            _reminder.value = store.loadReminder()
            Reminder.schedule(appContext, _reminder.value)
            startReminderTimer()
            syncWidget()
        }
    }

    private var reminderTimer: Job? = null

    /**
     * 进程还活着时的兜底定时器：
     * 厂商 ROM 常把后台闹钟连同通知一起压住，只要进程在（例如锁在后台），这里就能准点弹出。
     */
    private fun startReminderTimer() {
        reminderTimer?.cancel()
        reminderTimer = viewModelScope.launch {
            while (true) {
                val cfg = _reminder.value
                if (!cfg.enabled) {
                    delay(60_000L)
                    continue
                }
                val target = Reminder.nextTrigger(cfg)
                val wait = target - System.currentTimeMillis()
                delay(wait.coerceAtLeast(1_000L))
                val cur = _reminder.value
                if (!cur.enabled) continue
                val now = System.currentTimeMillis()
                if (now + 2_000L < target) continue // 等待期间改过时间，重新算
                val today = DateUtil.isoOf(DateUtil.today())
                val logged = runCatching { store.loadRecords().any { it.date == today } }
                    .getOrDefault(false)
                if (!logged) Reminder.notifyNow(appContext)
                Reminder.schedule(appContext, cur)
            }
        }
    }

    /** 读取「下次提醒 / 上次触发」两个时间，供设置页显示 */
    fun refreshReminderStatus() {
        viewModelScope.launch {
            _reminderNext.value = runCatching { store.loadReminderNext() }.getOrDefault(0L)
            _reminderLastFire.value = runCatching { store.loadReminderLastFire() }.getOrDefault(0L)
        }
    }

    /** 回到前台时重排一次闹钟（系统或厂商可能清掉已排的提醒） */
    fun resyncReminder() {
        Reminder.schedule(appContext, _reminder.value)
        refreshReminderStatus()
    }

    fun updateReminder(cfg: ReminderConfig) {
        _reminder.value = cfg
        Reminder.schedule(appContext, cfg)
        startReminderTimer()
        viewModelScope.launch { store.saveReminder(cfg) }
    }

    fun testReminder() {
        Reminder.notifyNow(appContext)
    }

    fun markIntroSeen() {
        _introShown.value = true
        viewModelScope.launch { store.saveIntroShown() }
    }

    fun setLang(lang: AppLang) {
        _lang.value = lang
        viewModelScope.launch { store.saveLang(lang) }
        syncWidget()
    }

    fun importRecords(records: List<OvertimeRecord>) {
        _records.value = records.sortedWith(compareBy({ it.date }, { it.startMinute }))
        persistRecords()
    }

    fun checkUpdate() {
        viewModelScope.launch {
            _updateState.value = UpdateState.Checking
            val tag = withContext(Dispatchers.IO) { fetchLatestTag() }
            val current = currentVersion()
            _updateState.value = when {
                tag == null -> UpdateState.Failed
                isNewerVersion(tag, current) -> UpdateState.Newer(tag)
                else -> UpdateState.UpToDate(current)
            }
        }
    }

    private fun currentVersion(): String {
        val app = getApplication<Application>()
        return runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull() ?: "0.0.0"
    }

    private fun fetchLatestTag(): String? {
        var conn: HttpURLConnection? = null
        return runCatching {
            conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "timeledger-app")
            }
            val body = conn!!.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body).optString("tag_name").takeIf { it.isNotBlank() }
        }.getOrNull().also { conn?.disconnect() }
    }

    fun recordsOf(date: String): List<OvertimeRecord> =
        _records.value.filter { it.date == date }

    fun setMonth(y: Int, m: Int) {
        _year.value = y
        _month.value = m
    }

    fun goPrevMonth() {
        val c = Calendar.getInstance()
        c.clear()
        c.set(_year.value, _month.value - 1, 1)
        c.add(Calendar.MONTH, -1)
        _year.value = c.get(Calendar.YEAR)
        _month.value = c.get(Calendar.MONTH) + 1
    }

    fun goNextMonth() {
        val c = Calendar.getInstance()
        c.clear()
        c.set(_year.value, _month.value - 1, 1)
        c.add(Calendar.MONTH, 1)
        _year.value = c.get(Calendar.YEAR)
        _month.value = c.get(Calendar.MONTH) + 1
    }

    fun goToday() {
        val t = Calendar.getInstance()
        _year.value = t.get(Calendar.YEAR)
        _month.value = t.get(Calendar.MONTH) + 1
    }

    fun statsPrevMonth() = shiftStats(-1)

    fun statsNextMonth() = shiftStats(1)

    fun statsThisMonth() {
        val t = Calendar.getInstance()
        _statsYear.value = t.get(Calendar.YEAR)
        _statsMonth.value = t.get(Calendar.MONTH) + 1
    }

    private fun shiftStats(delta: Int) {
        val c = Calendar.getInstance()
        c.clear()
        c.set(_statsYear.value, _statsMonth.value - 1, 1)
        c.add(Calendar.MONTH, delta)
        _statsYear.value = c.get(Calendar.YEAR)
        _statsMonth.value = c.get(Calendar.MONTH) + 1
    }

    fun addRecord(r: OvertimeRecord) {
        // 一天只保留一条记录：已有当天记录时只允许编辑，不再追加
        if (_records.value.any { it.date == r.date }) return
        _records.value = (_records.value + r)
            .sortedWith(compareBy({ it.date }, { it.startMinute }))
        persistRecords()
    }

    fun updateRecord(r: OvertimeRecord) {
        _records.value = _records.value.map { if (it.id == r.id) r else it }
        persistRecords()
    }

    fun deleteRecord(id: String) {
        _records.value = _records.value.filterNot { it.id == id }
        persistRecords()
    }

    fun updateSettings(cfg: RateConfig) {
        _settings.value = cfg
        viewModelScope.launch { store.saveSettings(cfg) }
        syncWidget()
    }

    /** 把桌面组件需要的数字先算好写入缓存，再通知组件重绘 */
    private fun syncWidget() {
        runCatching {
            WidgetCache.write(appContext, _records.value, _settings.value, stringsFor(_lang.value))
                .also { WidgetUpdater.refresh(appContext) }
        }
    }

    private fun persistRecords() {
        viewModelScope.launch { store.saveRecords(_records.value) }
        syncWidget()
    }

    fun monthSummary(y: Int, m: Int): MonthSummary {
        val prefix = String.format("%04d-%02d", y, m)
        var wh = 0.0
        var weh = 0.0
        var hh = 0.0
        var pay = 0.0
        var count = 0
        val cfg = _settings.value
        for (r in _records.value) {
            if (r.date.startsWith(prefix)) {
                val h = r.hours()
                when (r.type) {
                    OvertimeType.WEEKDAY -> wh += h
                    OvertimeType.WEEKEND -> weh += h
                    OvertimeType.HOLIDAY -> hh += h
                }
                if (cfg.enablePayCalc) pay += r.pay(cfg)
                count++
            }
        }
        return MonthSummary(count, wh + weh + hh, wh, weh, hh, pay)
    }

    /** 某月每天的总工作小时数，key 为 yyyy-MM-dd */
    fun dayHours(y: Int, m: Int): Map<String, Double> {
        val prefix = String.format("%04d-%02d", y, m)
        val map = mutableMapOf<String, Double>()
        for (r in _records.value) {
            if (r.date.startsWith(prefix)) {
                map[r.date] = (map[r.date] ?: 0.0) + r.hours()
            }
        }
        return map
    }
}
