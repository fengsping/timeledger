package io.github.fengsping.timeledger

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.Locale

/** 每日记录提醒：默认 20:00 开启，可关闭 */
data class ReminderConfig(
    val enabled: Boolean = true,
    val hour: Int = 20,
    val minute: Int = 0,
) {
    fun timeText(): String = String.format(Locale.US, "%02d:%02d", hour, minute)
}

object Reminder {
    const val CHANNEL_ID = "daily_reminder"
    private const val REQ_ALARM = 1001
    private const val REQ_NOTIFY = 1002

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            setShowBadge(true)
        }
        nm.createNotificationChannel(ch)
    }

    fun hasPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

    private fun alarmIntent(context: Context, cfg: ReminderConfig, code: Int): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("hour", cfg.hour)
            putExtra("minute", cfg.minute)
        }
        return PendingIntent.getBroadcast(
            context, code, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** 下一次提醒时间：今天还没到点就今天，否则明天 */
    fun nextTrigger(cfg: ReminderConfig): Long {
        val now = Calendar.getInstance()
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, cfg.hour)
            set(Calendar.MINUTE, cfg.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!c.after(now)) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    private fun exactAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
    }

    /** 只排下一次提醒；触发后由 receiver 再排下一天 */
    fun schedule(context: Context, cfg: ReminderConfig) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        ensureChannel(context)
        val pi = alarmIntent(context, cfg, REQ_ALARM)
        am.cancel(pi)
        if (!cfg.enabled) {
            runCatching { runBlocking { OvertimeStore(context).saveReminderNext(0L) } }
            return
        }
        val trigger = nextTrigger(cfg)
        // 优先用「闹钟」类型：各厂商都把它当系统闹钟放行，Doze/后台限制下也能准时唤醒
        val ok = runCatching {
            am.setAlarmClock(
                AlarmManager.AlarmClockInfo(trigger, alarmShowIntent(context)),
                pi,
            )
        }.isSuccess
        if (!ok && exactAllowed(context)) {
            runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
            }.onFailure {
                runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi) }
            }
        } else if (!ok) {
            runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi) }
        }
        runCatching { runBlocking { OvertimeStore(context).saveReminderNext(trigger) } }
    }

    private fun alarmShowIntent(context: Context): PendingIntent {
        val i = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, REQ_NOTIFY, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun canExactAlarm(context: Context): Boolean = exactAllowed(context)

    fun isBatteryExempt(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
    }

    /** 打开「闹钟和提醒」特殊权限页（去允许精确闹钟） */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val i = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + context.packageName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(i) }
    }

    /** 申请忽略电池优化，否则系统在后台会推迟唤醒 */
    fun requestBatteryExempt(context: Context) {
        val pm = context.getSystemService(PowerManager::class.java) ?: return
        if (runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)) return
        val i = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:" + context.packageName),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(i) }
    }

    @Volatile private var lastNotifyAt = 0L

    fun notifyNow(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastNotifyAt < 60_000) return
        lastNotifyAt = now
        ensureChannel(context)
        if (!hasPermission(context)) return
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, REQ_NOTIFY, open,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_title))
            .setContentText(context.getString(R.string.notif_text))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(context.getString(R.string.notif_text))
            )
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(REQ_NOTIFY, notification) }
    }
}

/** 到点发提醒（当天已记录则跳过），并把下一次排到明天 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = OvertimeStore(app)
                runCatching { store.saveReminderLastFire(System.currentTimeMillis()) }
                val today = DateUtil.isoOf(DateUtil.today())
                // 当天已记录就不再打扰
                val loggedToday = runCatching {
                    store.loadRecords().any { it.date == today }
                }.getOrDefault(false)
                if (!loggedToday) Reminder.notifyNow(app)

                val cfg = runCatching { store.loadReminder() }.getOrNull() ?: ReminderConfig(
                    hour = intent.getIntExtra("hour", 20),
                    minute = intent.getIntExtra("minute", 0),
                )
                if (cfg.enabled) Reminder.schedule(app, cfg)
            } finally {
                runCatching { pending.finish() }
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val cfg = runCatching { runBlocking { OvertimeStore(context).loadReminder() } }
                    .getOrNull() ?: return
                Reminder.schedule(context, cfg)
                if (cfg.enabled) ReminderService.start(context)
            }
        }
    }
}
