package com.marjan.assistant

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.util.Calendar

/** Roz (ya saal me ek baar) chalne wali cheezen: dua, report, paani, dawai, alarm, birthday */
object Daily {
    private const val KEY = "daily"

    fun all(c: Context) = Persona.list(c, KEY)

    private fun pending(c: Context, o: JSONObject) = PendingIntent.getBroadcast(c, o.getInt("id"),
        Intent(c, DailyReceiver::class.java).putExtra("id", o.getInt("id")),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    fun next(o: JSONObject, now: Long = System.currentTimeMillis()): Long {
        val t = Calendar.getInstance().apply {
            timeInMillis = now
            if (o.has("month")) {
                set(Calendar.MONTH, o.getInt("month") - 1)
                set(Calendar.DAY_OF_MONTH, o.getInt("day"))
            }
            set(Calendar.HOUR_OF_DAY, o.getInt("h"))
            set(Calendar.MINUTE, o.getInt("m"))
            set(Calendar.SECOND, 0)
        }
        if (t.timeInMillis <= now) t.add(if (o.has("month")) Calendar.YEAR else Calendar.DAY_OF_MONTH, 1)
        return t.timeInMillis
    }

    private fun schedule(c: Context, o: JSONObject) {
        val alarms = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(o), pending(c, o)) }
        catch (_: SecurityException) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next(o), pending(c, o)) }
    }

    fun add(c: Context, type: String, text: String, hour: Int, minute: Int, month: Int = 0, day: Int = 0) {
        val o = JSONObject().put("id", (System.currentTimeMillis() % 900000000).toInt()).put("type", type)
            .put("text", text).put("h", hour).put("m", minute)
        if (month in 1..12) o.put("month", month).put("day", day)
        Persona.add(c, KEY, o)
        schedule(c, o)
    }

    fun remove(c: Context, id: Int) {
        all(c).firstOrNull { it.getInt("id") == id }?.let {
            (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(c, it))
        }
        Persona.save(c, KEY, all(c).filter { it.getInt("id") != id })
    }

    fun restore(c: Context) = all(c).forEach { schedule(c, it) }

    fun fire(c: Context, id: Int) {
        val o = all(c).firstOrNull { it.getInt("id") == id } ?: return
        schedule(c, o)
        val type = o.getString("type")
        var text = o.getString("text")
        if (type == "report") text = Kaam.report(c)
        val manager = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("daily", "Marjan", NotificationManager.IMPORTANCE_HIGH))
            Notification.Builder(c, "daily")
        } else @Suppress("DEPRECATION") Notification.Builder(c).setDefaults(Notification.DEFAULT_ALL).setPriority(Notification.PRIORITY_HIGH)
        val open = Intent(c, MainActivity::class.java).putExtra("say", text)
        val tap = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(id, builder.setContentTitle(Persona.aiName(c)).setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentIntent(tap).setAutoCancel(true).build())
        // smart alarm: popup ki ijazat ho to app khud khul kar Marjan ki awaaz me jagati hai
        if (type == "alarm" && Settings.canDrawOverlays(c)) {
            runCatching { c.startActivity(open.putExtra("alarm", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}

class DailyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Daily.restore(context)
        else {
            val id = intent.getIntExtra("id", 0)
            if (Daily.all(context).none { it.getInt("id") == id && it.getString("type") == "report" }) Daily.fire(context, id)
            else {
                // report se pehle taaza mausam
                val pending = goAsync()
                Thread {
                    Kaam.refresh(context.applicationContext)
                    Daily.fire(context, id)
                    pending.finish()
                }.start()
            }
        }
    }
}
