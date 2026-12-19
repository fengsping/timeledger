package io.github.fengsping.timeledger

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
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
        }
    }

    fun markIntroSeen() {
        _introShown.value = true
        viewModelScope.launch { store.saveIntroShown() }
    }

    fun setLang(lang: AppLang) {
        _lang.value = lang
        viewModelScope.launch { store.saveLang(lang) }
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
    }

    private fun persistRecords() {
        viewModelScope.launch { store.saveRecords(_records.value) }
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
