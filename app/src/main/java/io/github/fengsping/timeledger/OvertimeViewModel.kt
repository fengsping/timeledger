package io.github.fengsping.timeledger

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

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
        }
    }

    fun setLang(lang: AppLang) {
        _lang.value = lang
        viewModelScope.launch { store.saveLang(lang) }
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
