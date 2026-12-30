package io.github.fengsping.timeledger

import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

/** 界面语言：跟随系统 / 中文 / English / Русский */
enum class AppLang(val key: String) {
    SYSTEM("system"),
    ZH("zh"),
    EN("en"),
    RU("ru");

    companion object {
        fun fromKey(k: String?): AppLang = entries.firstOrNull { it.key == k } ?: SYSTEM
    }
}

/** 全部界面文案。中英文各一份实现，UI 通过 LocalStrings 取值。 */
interface Strings {
    val langKey: String

    /** 单位后缀，用于大号数字旁的小字 */
    val unitHours: String
    val unitDays: String

    val appName: String
    val tabCalendar: String
    val tabStats: String
    val tabSettings: String
    val save: String
    val cancel: String
    val delete: String
    val close: String
    val back: String

    fun typeLabel(t: OvertimeType): String

    val prevMonth: String
    val nextMonth: String
    val backToToday: String
    val monthWorked: String
    val widgetToday: String
    val estWage: String
    fun monthTitle(y: Int, m: Int): String
    fun hours(h: Double): String
    fun money(v: Double): String
    fun weekdayHeader(col: Int): String
    fun prettyDate(iso: String): String

    val noRecords: String
    val newYearTitle: String
    val newYearWish: String
    val newYearShort: String
    val newYearFormTip: String
    val addRecordAction: String

    val addRecordTitle: String
    val editRecordTitle: String
    fun autoTypeHint(label: String): String
    val startLabel: String
    val endLabel: String
    val durationLabel: String
    val durationHint: String
    val noteLabel: String
    fun preview(hours: Double, pay: Double?, mult: String?): String
    val errNeedTimeOrDuration: String
    val errTimePair: String
    val errEndAfterStart: String
    val errDurationPositive: String
    val errDurationTooLong: String
    val errGuessEndOverflow: String
    val errGuessStartOverflow: String
    fun errMismatch(durationHours: String, rangeHours: String): String

    val statsTitle: String
    fun statsMonthTitle(y: Int, m: Int): String
    val backToThisMonth: String
    val workDays: String
    val totalHours: String
    fun typeWithMult(label: String, mult: String): String
    fun rateNote(rate: Double): String
    val payOffNote: String
    val dailyHours: String
    val noRecordsStats: String
    fun dayOfMonth(d: Int): String

    val settingsTitle: String
    val wageSettings: String
    val aboutApp: String
    val wageSumOff: String
    val wageSumNoRate: String
    fun wageSumRate(rate: Double, useMult: Boolean): String
    val calcWage: String
    val hourlyRateLabel: String
    val useMultiplierLabel: String
    val multWeekdayLabel: String
    val multWeekendLabel: String
    val multHolidayLabel: String
    val saved: String
    val errNeedRate: String
    val errMultiplierPositive: String
    val language: String
    val langSystem: String
    val langChinese: String
    val langEnglish: String
    val langRussian: String

    // 功能设置：每日记录提醒
    val featureSettings: String
    val reminderTitle: String
    val reminderOn: String
    fun reminderSubAt(time: String): String
    val reminderOff: String
    val reminderTime: String
    val reminderPermission: String
    val reminderPermissionAction: String
    val reminderTest: String
    val reminderTestDone: String
    val reminderTip: String
    val reminderBattery: String
    val reminderExactAlarm: String
    val reminderNextLabel: String
    val reminderLastLabel: String
    val reminderNever: String
    val errOnePerDay: String

    val versionPrefix: String
    val acknowledgements: String
    val ackDesc: String
    val aiNotice: String
    val licenseNotice: String
    val sourceCode: String
    val sourceCodeSubtitle: String
    val checkUpdate: String
    val checkUpdateSubtitle: String
    val exportData: String
    val exportSubtitle: String
    val importData: String
    val importSubtitle: String
    val updateChecking: String
    val updateUpToDate: String
    val updateNewer: String
    val updateFailed: String
    val exportDone: String
    val importDone: String
    val importFailed: String
    val starTitle: String
    val starSubtitle: String
    val introTitle: String
    val introPurpose: String
    val introLicense: String
    val introLocal: String
    val introDisclaimer: String
    val introAccept: String
}

private fun fmtHours(v: Double): String = String.format(Locale.getDefault(), "%.1f", v)
private fun fmt2(v: Double): String = String.format(Locale.getDefault(), "%.2f", v)

object ZhStrings : Strings {
    override val langKey = "zh"

    override val unitHours = "小时"
    override val unitDays = "天"

    override val appName = "TimeLedger"
    override val tabCalendar = "日历"
    override val tabStats = "统计"
    override val tabSettings = "设置"
    override val save = "保存"
    override val cancel = "取消"
    override val delete = "删除"
    override val close = "关闭"
    override val back = "返回"

    override fun typeLabel(t: OvertimeType): String = when (t) {
        OvertimeType.WEEKDAY -> "工作日"
        OvertimeType.WEEKEND -> "休息日"
        OvertimeType.HOLIDAY -> "法定节假日"
    }

    override val prevMonth = "上月"
    override val nextMonth = "下月"
    override val backToToday = "回到今天"
    override val monthWorked = "本月工作"
    override val widgetToday = "今日"
    override val estWage = "预计工资"
    override fun monthTitle(y: Int, m: Int) = "${y}年${m}月"
    override fun hours(h: Double) = fmtHours(h) + " 小时"
    override fun money(v: Double) = "¥" + fmtHours(v)
    override fun weekdayHeader(col: Int) = arrayOf("日", "一", "二", "三", "四", "五", "六")[col]
    override fun prettyDate(iso: String): String {
        val p = DateUtil.parseIso(iso)
        val w = DateUtil.weekdayOf(p[0], p[1], p[2]) - 1
        return "${p[0]}年${p[1]}月${p[2]}日（周${arrayOf("日", "一", "二", "三", "四", "五", "六")[w]}）"
    }

    override val noRecords = "这一天还没有工作记录"
    override val newYearTitle = "元旦快乐 🎉"
    override val newYearWish = "新的一年，从记录第一天开始。\n愿这一年的工时都准时，工资都到账。\n少加点班，多留点时间给自己。\n2027，把每一天都记清楚。"
    override val newYearShort = "新的一年，从记录第一天开始"
    override val newYearFormTip = "🎊 元旦快乐，愿这一天轻松一点"
    override val addRecordAction = "＋ 添加记录"

    override val addRecordTitle = "添加工作记录"
    override val editRecordTitle = "编辑工作记录"
    override fun autoTypeHint(label: String) = "已按「$label」自动选择，可手动修改"
    override val startLabel = "开始"
    override val endLabel = "结束"
    override val durationLabel = "工作时长（小时）"
    override val durationHint = "填开始/结束时间，或直接填工作时长；两个都填时需一致，冲突会提醒"
    override val noteLabel = "备注（可选）"
    override fun preview(hours: Double, pay: Double?, mult: String?): String =
        if (pay != null && mult != null) "时长 ${fmtHours(hours)} 小时 · 工资 ¥${fmtHours(pay)}（×$mult）"
        else "时长 ${fmtHours(hours)} 小时"
    override val errNeedTimeOrDuration = "请填写开始/结束时间，或直接填写工作时长"
    override val errTimePair = "开始和结束时间需成对填写（或直接填工作时长）"
    override val errEndAfterStart = "结束时间必须晚于开始时间"
    override val errDurationPositive = "工作时长需大于 0"
    override val errDurationTooLong = "工作时长不能超过 24 小时"
    override val errGuessEndOverflow = "⚠ 按开始时间和时长推算的结束时间超出当天范围，请调整"
    override val errGuessStartOverflow = "⚠ 按结束时间和时长推算的开始时间早于当天 0 点，请调整"
    override fun errMismatch(durationHours: String, rangeHours: String) =
        "⚠ 填写的时长（$durationHours 小时）与开始-结束时间（$rangeHours 小时）不一致，请修改其中一项"

    override val statsTitle = "统计"
    override fun statsMonthTitle(y: Int, m: Int) = "${y}年${m}月工资统计"
    override val backToThisMonth = "回到本月"
    override val workDays = "工作天数"
    override val totalHours = "工作总时长"
    override fun typeWithMult(label: String, mult: String) = "$label（×$mult）"
    override fun rateNote(rate: Double) = "按时薪 ¥${fmt2(rate)} 计算"
    override val payOffNote = "未开启工资计算，仅统计时长"
    override val dailyHours = "每日工作时长"
    override val noRecordsStats = "本月暂无记录，去「日历」页添加吧"
    override fun dayOfMonth(d: Int) = "${d}日"

    override val settingsTitle = "设置"
    override val wageSettings = "工资设置"
    override val aboutApp = "关于本应用"
    override val wageSumOff = "未开启 · 仅记录工作时长"
    override val wageSumNoRate = "已开启 · 时薪未填写"
    override fun wageSumRate(rate: Double, useMult: Boolean) =
        "¥${fmt2(rate)}/小时" + if (useMult) " · 使用倍数" else ""
    override val calcWage = "计算工资"
    override val hourlyRateLabel = "时薪（元/小时）"
    override val useMultiplierLabel = "使用倍数"
    override val multWeekdayLabel = "工作日"
    override val multWeekendLabel = "休息日"
    override val multHolidayLabel = "节假日"
    override val saved = "已保存"
    override val errNeedRate = "请填写时薪（元/小时）"
    override val errMultiplierPositive = "倍数需为大于 0 的数字"
    override val language = "语言"
    override val langSystem = "跟随系统"
    override val langChinese = "中文"
    override val langEnglish = "English"
    override val langRussian = "Русский"

    override val featureSettings = "功能设置"
    override val reminderTitle = "记录提醒"
    override val reminderOn = "已开启"
    override fun reminderSubAt(time: String) = "每天 $time 提醒记录当天工作"
    override val reminderOff = "已关闭"
    override val reminderTime = "提醒时间"
    override val reminderPermission = "系统未允许通知，提醒不会出现。请到系统设置中为 TimeLedger 打开通知权限。"
    override val reminderPermissionAction = "去允许"
    override val reminderTest = "发送测试提醒"
    override val reminderTestDone = "已发送测试提醒"
    override val reminderTip = "把应用从多任务里划掉会让系统取消提醒。想稳定收到，请在系统设置里把 TimeLedger 锁定后台。"
    override val reminderBattery = "系统正在限制 TimeLedger 后台耗电，到点可能被推迟。请在电池设置里允许它后台高耗电。"
    override val reminderExactAlarm = "系统未允许精确闹钟，提醒可能不准时。"
    override val reminderNextLabel = "下次提醒"
    override val reminderLastLabel = "上次触发"
    override val reminderNever = "从未"
    override val errOnePerDay = "一天只保留一条工作记录，点下方记录即可编辑"

    override val versionPrefix = "版本 "
    override val acknowledgements = "鸣谢"
    override val ackDesc = "本应用基于以下开源项目构建，感谢作者与社区。"
    override val aiNotice = "本应用的全部代码与界面均由 AI 生成，人工只负责提需求与验收。"
    override val licenseNotice = "开源许可证：GPL-3.0"
    override val sourceCode = "源代码"
    override val sourceCodeSubtitle = "查看本项目的 GitHub 仓库"
    override val checkUpdate = "检查更新"
    override val checkUpdateSubtitle = "查看最新版本与更新日志"
    override val exportData = "导出数据"
    override val exportSubtitle = "备份工作记录为 JSON 文件"
    override val importData = "导入数据"
    override val importSubtitle = "从备份文件恢复记录"
    override val updateChecking = "正在检查更新…"
    override val updateUpToDate = "已是最新版本（%s）"
    override val updateNewer = "发现新版本 %s，点击查看"
    override val updateFailed = "检查失败，请稍后再试"
    override val exportDone = "已导出备份文件"
    override val importDone = "导入完成，共 %d 条记录"
    override val importFailed = "导入失败：文件格式不正确"
    override val starTitle = "给项目点个星标"
    override val starSubtitle = "如果本应用对你有帮助，欢迎在 GitHub 上点个 Star"
    override val introTitle = "使用声明"
    override val introPurpose = "本应用用于记录每日工作时长与加班情况，并按你填写的时薪与倍数估算工资。"
    override val introLicense = "本项目以 GPL-3.0 协议开源，代码与界面全部由 AI 生成。"
    override val introLocal = "所有记录与设置仅保存在本机，不会上传到任何服务器。"
    override val introDisclaimer = "所有数据无论以任何方式丢失，均与作者无关；请自行定期导出备份。"
    override val introAccept = "我已了解，开始使用"
}

object EnStrings : Strings {
    override val langKey = "en"

    override val unitHours = "h"
    override val unitDays = "d"

    override val appName = "TimeLedger"
    override val tabCalendar = "Calendar"
    override val tabStats = "Stats"
    override val tabSettings = "Settings"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val close = "Close"
    override val back = "Back"

    override fun typeLabel(t: OvertimeType): String = when (t) {
        OvertimeType.WEEKDAY -> "Workday"
        OvertimeType.WEEKEND -> "Weekend"
        OvertimeType.HOLIDAY -> "Holiday"
    }

    override val prevMonth = "Previous month"
    override val nextMonth = "Next month"
    override val backToToday = "Today"
    override val monthWorked = "Worked this month"
    override val widgetToday = "Today"
    override val estWage = "Est. pay"
    override fun monthTitle(y: Int, m: Int) =
        arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[m - 1] + " " + y
    override fun hours(h: Double) = fmtHours(h) + " h"
    override fun money(v: Double) = "¥" + fmtHours(v)
    override fun weekdayHeader(col: Int) = arrayOf("S", "M", "T", "W", "T", "F", "S")[col]
    override fun prettyDate(iso: String): String {
        val p = DateUtil.parseIso(iso)
        val w = DateUtil.weekdayOf(p[0], p[1], p[2]) - 1
        val dow = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")[w]
        val mon = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[p[1] - 1]
        return "$dow, $mon ${p[2]}, ${p[0]}"
    }

    override val noRecords = "No work records for this day"
    override val newYearTitle = "Happy New Year 🎉"
    override val newYearWish = "A new year starts with your first entry.\nMay your hours be logged on time and your pay arrive.\nA little less overtime, a little more time for yourself.\n2027 — let every day be accounted for."
    override val newYearShort = "A new year starts with your first entry"
    override val newYearFormTip = "🎊 Happy New Year — take this day easy"
    override val addRecordAction = "＋ Add record"

    override val addRecordTitle = "Add work record"
    override val editRecordTitle = "Edit work record"
    override fun autoTypeHint(label: String) = "Auto-selected \"$label\" — you can change it"
    override val startLabel = "Start"
    override val endLabel = "End"
    override val durationLabel = "Hours worked"
    override val durationHint = "Enter start/end times, or just the hours worked. If both are filled they must match."
    override val noteLabel = "Note (optional)"
    override fun preview(hours: Double, pay: Double?, mult: String?): String =
        if (pay != null && mult != null) "${fmtHours(hours)} h · ¥${fmtHours(pay)} (×$mult)"
        else "${fmtHours(hours)} h"
    override val errNeedTimeOrDuration = "Enter start and end times, or the hours worked"
    override val errTimePair = "Start and end times must be filled together (or just enter hours)"
    override val errEndAfterStart = "End time must be later than start time"
    override val errDurationPositive = "Hours worked must be greater than 0"
    override val errDurationTooLong = "Hours worked cannot exceed 24"
    override val errGuessEndOverflow = "⚠ End time derived from start + hours goes past midnight. Please adjust."
    override val errGuessStartOverflow = "⚠ Start time derived from end − hours is before midnight. Please adjust."
    override fun errMismatch(durationHours: String, rangeHours: String) =
        "⚠ Hours entered ($durationHours) don't match the start–end range ($rangeHours). Please adjust one."

    override val statsTitle = "Stats"
    override fun statsMonthTitle(y: Int, m: Int) = "Pay summary · " + monthTitle(y, m)
    override val backToThisMonth = "This month"
    override val workDays = "Days worked"
    override val totalHours = "Total hours"
    override fun typeWithMult(label: String, mult: String) = "$label (×$mult)"
    override fun rateNote(rate: Double) = "Based on ¥${fmt2(rate)}/h"
    override val payOffNote = "Pay calculation is off — hours only"
    override val dailyHours = "Daily hours"
    override val noRecordsStats = "No records this month. Add some on the Calendar tab."
    override fun dayOfMonth(d: Int) = "$d"

    override val settingsTitle = "Settings"
    override val wageSettings = "Pay settings"
    override val aboutApp = "About"
    override val wageSumOff = "Off · hours only"
    override val wageSumNoRate = "On · rate not set"
    override fun wageSumRate(rate: Double, useMult: Boolean) =
        "¥${fmt2(rate)}/h" + if (useMult) " · multipliers on" else ""
    override val calcWage = "Calculate pay"
    override val hourlyRateLabel = "Hourly rate (¥/h)"
    override val useMultiplierLabel = "Use multipliers"
    override val multWeekdayLabel = "Workday"
    override val multWeekendLabel = "Weekend"
    override val multHolidayLabel = "Holiday"
    override val saved = "Saved"
    override val errNeedRate = "Enter the hourly rate"
    override val errMultiplierPositive = "Multipliers must be greater than 0"
    override val language = "Language"
    override val langSystem = "Follow system"
    override val langChinese = "中文"
    override val langEnglish = "English"
    override val langRussian = "Русский"

    override val featureSettings = "Features"
    override val reminderTitle = "Daily reminder"
    override val reminderOn = "On"
    override fun reminderSubAt(time: String) = "Every day at $time"
    override val reminderOff = "Off"
    override val reminderTime = "Reminder time"
    override val reminderPermission = "Notifications are blocked by the system, so the reminder won't appear. Allow them in system settings."
    override val reminderPermissionAction = "Allow"
    override val reminderTest = "Send a test reminder"
    override val reminderTestDone = "Test reminder sent"
    override val reminderTip = "Swiping the app away cancels the alarm. For reliable reminders, lock TimeLedger in the background in system settings."
    override val reminderBattery = "The system is limiting TimeLedger\'s background power use, so reminders may be delayed. Allow high background power use in battery settings."
    override val reminderExactAlarm = "Exact alarms are not allowed for this app, so reminders may be late."
    override val reminderNextLabel = "Next reminder"
    override val reminderLastLabel = "Last fired"
    override val reminderNever = "never"
    override val errOnePerDay = "Only one record per day — tap the record below to edit it"

    override val versionPrefix = "Version "
    override val acknowledgements = "Acknowledgements"
    override val ackDesc = "Built on the following open-source projects. Thanks to their authors and communities."
    override val aiNotice = "Every line of code and every screen in this app was written by AI; humans only set the requirements and reviewed the result."
    override val licenseNotice = "License: GPL-3.0"
    override val sourceCode = "Source code"
    override val sourceCodeSubtitle = "View this project on GitHub"
    override val checkUpdate = "Check for updates"
    override val checkUpdateSubtitle = "See the latest release and changelog"
    override val exportData = "Export data"
    override val exportSubtitle = "Back up work records to a JSON file"
    override val importData = "Import data"
    override val importSubtitle = "Restore records from a backup file"
    override val updateChecking = "Checking for updates…"
    override val updateUpToDate = "You're on the latest version (%s)"
    override val updateNewer = "New version %s found — tap to view"
    override val updateFailed = "Check failed. Please try again later."
    override val exportDone = "Backup exported"
    override val importDone = "Imported %d records"
    override val importFailed = "Import failed: invalid file"
    override val starTitle = "Star the project"
    override val starSubtitle = "If this app helps you, feel free to leave a Star on GitHub"
    override val introTitle = "Terms of use"
    override val introPurpose = "This app records your daily and overtime hours, and estimates pay from the hourly rate and multipliers you set."
    override val introLicense = "This project is open source under GPL-3.0; all code and screens were generated by AI."
    override val introLocal = "All records and settings are stored only on your device and are never uploaded to any server."
    override val introDisclaimer = "The author bears no responsibility for any data loss in any form whatsoever. Please back up your data regularly."
    override val introAccept = "I understand, let's start"
}

private val RU_MONTHS = arrayOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

private val RU_DOW = arrayOf("вс", "пн", "вт", "ср", "чт", "пт", "сб")

object RuStrings : Strings {
    override val langKey = "ru"

    override val unitHours = "ч"
    override val unitDays = "дн"

    override val appName = "TimeLedger"
    override val tabCalendar = "Календарь"
    override val tabStats = "Статистика"
    override val tabSettings = "Настройки"
    override val save = "Сохранить"
    override val cancel = "Отмена"
    override val delete = "Удалить"
    override val close = "Закрыть"
    override val back = "Назад"

    override fun typeLabel(t: OvertimeType): String = when (t) {
        OvertimeType.WEEKDAY -> "Рабочий день"
        OvertimeType.WEEKEND -> "Выходной"
        OvertimeType.HOLIDAY -> "Праздник"
    }

    override val prevMonth = "Предыдущий месяц"
    override val nextMonth = "Следующий месяц"
    override val backToToday = "Сегодня"
    override val monthWorked = "Отработано за месяц"
    override val widgetToday = "Сегодня"
    override val estWage = "Ожидаемая оплата"
    override fun monthTitle(y: Int, m: Int) = RU_MONTHS[m - 1] + " " + y
    override fun hours(h: Double) = fmtHours(h) + " ч"
    override fun money(v: Double) = "¥" + fmtHours(v)
    override fun weekdayHeader(col: Int) = RU_DOW[col]
    override fun prettyDate(iso: String): String {
        val p = DateUtil.parseIso(iso)
        val w = DateUtil.weekdayOf(p[0], p[1], p[2]) - 1
        return "${p[2]} ${RU_MONTHS[p[1] - 1]} ${p[0]}, ${RU_DOW[w]}"
    }

    override val noRecords = "На этот день записей нет"
    override val newYearTitle = "С Новым годом 🎉"
    override val newYearWish = "Новый год начинается с первой записи.\nПусть часы считаются вовремя, а оплата приходит.\nМеньше переработок, больше времени для себя.\n2027 — пусть каждый день будет учтён."
    override val newYearShort = "Новый год начинается с первой записи"
    override val newYearFormTip = "🎊 С Новым годом — пусть день будет лёгким"
    override val addRecordAction = "＋ Добавить запись"

    override val addRecordTitle = "Новая запись"
    override val editRecordTitle = "Изменить запись"
    override fun autoTypeHint(label: String) = "Выбрано «$label» — можно изменить"
    override val startLabel = "Начало"
    override val endLabel = "Конец"
    override val durationLabel = "Часы работы"
    override val durationHint = "Укажите начало и конец или просто часы. Если заполнено и то и другое, значения должны совпадать."
    override val noteLabel = "Заметка (необязательно)"
    override fun preview(hours: Double, pay: Double?, mult: String?): String =
        if (pay != null && mult != null) "${fmtHours(hours)} ч · ¥${fmtHours(pay)} (×$mult)"
        else "${fmtHours(hours)} ч"
    override val errNeedTimeOrDuration = "Укажите начало и конец или часы работы"
    override val errTimePair = "Начало и конец заполняются вместе (или укажите часы)"
    override val errEndAfterStart = "Конец должен быть позже начала"
    override val errDurationPositive = "Часы работы должны быть больше 0"
    override val errDurationTooLong = "Часы работы не могут превышать 24"
    override val errGuessEndOverflow = "⚠ Конец, вычисленный по началу и часам, выходит за полночь. Измените данные."
    override val errGuessStartOverflow = "⚠ Начало, вычисленное по концу и часам, раньше полуночи. Измените данные."
    override fun errMismatch(durationHours: String, rangeHours: String) =
        "⚠ Часы ($durationHours) не совпадают с интервалом ($rangeHours). Исправьте одно из значений."

    override val statsTitle = "Статистика"
    override fun statsMonthTitle(y: Int, m: Int) = "Оплата · " + monthTitle(y, m)
    override val backToThisMonth = "Этот месяц"
    override val workDays = "Дней работы"
    override val totalHours = "Всего часов"
    override fun typeWithMult(label: String, mult: String) = "$label (×$mult)"
    override fun rateNote(rate: Double) = "Расчёт по ¥${fmt2(rate)}/ч"
    override val payOffNote = "Расчёт оплаты выключен — только часы"
    override val dailyHours = "Часы по дням"
    override val noRecordsStats = "В этом месяце записей нет. Добавьте их на вкладке «Календарь»."
    override fun dayOfMonth(d: Int) = "$d"

    override val settingsTitle = "Настройки"
    override val wageSettings = "Оплата"
    override val aboutApp = "О приложении"
    override val wageSumOff = "Выкл. · только часы"
    override val wageSumNoRate = "Вкл. · ставка не задана"
    override fun wageSumRate(rate: Double, useMult: Boolean) =
        "¥${fmt2(rate)}/ч" + if (useMult) " · множители" else ""
    override val calcWage = "Считать оплату"
    override val hourlyRateLabel = "Ставка (¥/ч)"
    override val useMultiplierLabel = "Использовать множители"
    override val multWeekdayLabel = "Рабочий"
    override val multWeekendLabel = "Выходной"
    override val multHolidayLabel = "Праздник"
    override val saved = "Сохранено"
    override val errNeedRate = "Укажите ставку (¥/ч)"
    override val errMultiplierPositive = "Множители должны быть больше 0"
    override val language = "Язык"
    override val langSystem = "Как в системе"
    override val langChinese = "中文"
    override val langEnglish = "English"
    override val langRussian = "Русский"

    override val featureSettings = "Функции"
    override val reminderTitle = "Напоминание"
    override val reminderOn = "Включено"
    override fun reminderSubAt(time: String) = "Каждый день в $time"
    override val reminderOff = "Выключено"
    override val reminderTime = "Время напоминания"
    override val reminderPermission = "Система запрещает уведомления — напоминание не появится. Разрешите их в настройках системы."
    override val reminderPermissionAction = "Разрешить"
    override val reminderTest = "Отправить тестовое напоминание"
    override val reminderTestDone = "Тестовое напоминание отправлено"
    override val reminderTip = "Если смахнуть приложение из списка задач, системный будильник отменяется. Для надёжных напоминаний закрепите TimeLedger в фоне в настройках системы."
    override val reminderBattery = "Система ограничивает фоновый расход энергии TimeLedger, напоминание может задержаться. Разрешите высокий фоновый расход в настройках батареи."
    override val reminderExactAlarm = "Точные будильники запрещены для приложения, напоминание может быть неточным."
    override val reminderNextLabel = "Следующее напоминание"
    override val reminderLastLabel = "Последний запуск"
    override val reminderNever = "никогда"
    override val errOnePerDay = "В день допускается одна запись — нажмите на неё ниже, чтобы изменить"

    override val versionPrefix = "Версия "
    override val acknowledgements = "Благодарности"
    override val ackDesc = "Приложение построено на следующих open-source проектах. Спасибо авторам и сообществам."
    override val aiNotice = "Весь код и интерфейс этого приложения написаны ИИ; человек только ставил задачи и принимал результат."
    override val licenseNotice = "Лицензия: GPL-3.0"
    override val sourceCode = "Исходный код"
    override val sourceCodeSubtitle = "Репозиторий проекта на GitHub"
    override val checkUpdate = "Проверить обновления"
    override val checkUpdateSubtitle = "Последняя версия и список изменений"
    override val exportData = "Экспорт данных"
    override val exportSubtitle = "Сохранить записи в JSON-файл"
    override val importData = "Импорт данных"
    override val importSubtitle = "Восстановить записи из файла"
    override val updateChecking = "Проверка обновлений…"
    override val updateUpToDate = "У вас последняя версия (%s)"
    override val updateNewer = "Доступна версия %s — нажмите, чтобы открыть"
    override val updateFailed = "Не удалось проверить. Попробуйте позже."
    override val exportDone = "Резервная копия сохранена"
    override val importDone = "Импортировано записей: %d"
    override val importFailed = "Ошибка импорта: неверный файл"
    override val starTitle = "Поставить звезду"
    override val starSubtitle = "Если приложение полезно, поставьте Star на GitHub"
    override val introTitle = "Условия использования"
    override val introPurpose = "Приложение записывает рабочие и сверхурочные часы и оценивает оплату по вашей ставке и множителям."
    override val introLicense = "Проект открыт по лицензии GPL-3.0; код и интерфейс созданы ИИ."
    override val introLocal = "Все записи и настройки хранятся только на устройстве и не отправляются на серверы."
    override val introDisclaimer = "Автор не несёт ответственности за любую потерю данных. Регулярно делайте резервные копии."
    override val introAccept = "Понятно, начать"
}

/** 解析实际生效的文案：SYSTEM 时按系统语言判断 */
fun stringsFor(lang: AppLang): Strings = when (lang) {
    AppLang.ZH -> ZhStrings
    AppLang.EN -> EnStrings
    AppLang.RU -> RuStrings
    AppLang.SYSTEM ->
        when (Locale.getDefault().language) {
            "zh" -> ZhStrings
            "ru" -> RuStrings
            else -> EnStrings
        }
}

val LocalStrings = staticCompositionLocalOf<Strings> { ZhStrings }
