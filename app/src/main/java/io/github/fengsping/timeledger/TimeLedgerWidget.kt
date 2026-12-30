package io.github.fengsping.timeledger

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.util.Calendar
import java.util.Locale

/**
 * 桌面小组件：本月工时 + 今日记录。
 *
 * 更新一律同步读取 [WidgetCache]，不再依赖 DataStore 异步读，
 * 避免部分桌面（如 OriginOS）在异步结果回来前只画出空白占位卡。
 */
class TimeLedgerWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val views = buildViews(context)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }

    override fun onEnabled(context: Context) {
        WidgetUpdater.refresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        appWidgetManager.updateAppWidget(appWidgetId, buildViews(context))
    }

    companion object {
        fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_time_ledger)
            WidgetCache.apply(context, views)
            val launch = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, launch)
            return views
        }
    }
}

/** 应用侧把要显示的文字算好写进 SharedPreferences，组件只负责同步读取 */
object WidgetCache {
    private const val PREF = "widget_cache"

    fun write(context: Context, records: List<OvertimeRecord>, cfg: RateConfig, str: Strings) {
        val cal = DateUtil.today()
        val todayIso = DateUtil.isoOf(cal)
        val prefix = String.format(
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
        )
        val monthRecords = records.filter { it.date.startsWith(prefix) }
        val monthHours = monthRecords.sumOf { it.hours() }
        val monthPay = monthRecords.sumOf { it.pay(cfg) }
        val todayRecord = records.firstOrNull { it.date == todayIso }

        val todayHoursText = buildString {
            append(str.widgetToday)
            append(" ")
            append(if (todayRecord != null) str.hours(todayRecord.hours()) else "—")
        }
        val todayPayText =
            if (cfg.enablePayCalc && todayRecord != null) str.money(todayRecord.pay(cfg)) else ""
        val monthPayText =
            if (cfg.enablePayCalc && monthPay > 0) str.estWage + " " + str.money(monthPay) else ""

        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString("m_label", str.monthWorked)
            .putString("m_value", String.format(Locale.getDefault(), "%.1f", monthHours))
            .putString("m_unit", str.unitHours)
            .putString("t_text", todayHoursText)
            .putString("p_text", todayPayText)
            .putString("s_text", monthPayText)
            .apply()
    }

    fun apply(context: Context, views: RemoteViews) {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        views.setTextViewText(R.id.widget_month_label, p.getString("m_label", "本月工作"))
        views.setTextViewText(R.id.widget_month_value, p.getString("m_value", "0.0"))
        views.setTextViewText(R.id.widget_month_unit, p.getString("m_unit", "小时"))
        views.setTextViewText(R.id.widget_today, p.getString("t_text", "今日 —"))
        views.setTextViewText(R.id.widget_today_pay, p.getString("p_text", ""))
        val monthPay = p.getString("s_text", "").orEmpty()
        views.setTextViewText(R.id.widget_month_pay, monthPay)
        views.setViewVisibility(
            R.id.widget_month_pay,
            if (monthPay.isBlank()) android.view.View.GONE else android.view.View.VISIBLE,
        )
    }
}

/** 记录/设置/语言变化后刷新桌面上的组件 */
object WidgetUpdater {
    fun refresh(context: Context) {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, TimeLedgerWidget::class.java))
        if (ids.isEmpty()) return
        val views = TimeLedgerWidget.buildViews(app)
        runCatching { ids.forEach { mgr.updateAppWidget(it, views) } }
    }
}
