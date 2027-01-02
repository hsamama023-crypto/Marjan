package com.marjan.assistant

import android.accessibilityservice.AccessibilityService
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import org.json.JSONArray
import org.json.JSONObject

// ---------- Time wali yaad dihani ----------
object Reminders {
    private fun prefs(c: Context) = c.getSharedPreferences("marjan", Context.MODE_PRIVATE)

    private fun load(c: Context): MutableList<JSONObject> {
        val a = JSONArray(prefs(c).getString("reminders", "[]"))
        return MutableList(a.length()) { a.getJSONObject(it) }
    }

    private fun save(c: Context, list: List<JSONObject>) {
        prefs(c).edit().putString("reminders", JSONArray(list).toString()).apply()
    }

    private fun schedule(c: Context, o: JSONObject) {
        val id = o.getInt("id")
        val intent = Intent(c, ReminderReceiver::class.java).putExtra("id", id).putExtra("text", o.getString("text"))
        val pi = PendingIntent.getBroadcast(c, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val alarms = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, o.getLong("at"), pi) }
        catch (_: SecurityException) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, o.getLong("at"), pi) }
    }

    fun add(c: Context, text: String, at: Long): Int {
        val o = JSONObject().put("id", (System.currentTimeMillis() % 1000000000).toInt()).put("text", text).put("at", at)
        save(c, load(c) + o)
        schedule(c, o)
        return o.getInt("id")
    }

    fun cancel(c: Context, id: Int) {
        val pi = PendingIntent.getBroadcast(c, id, Intent(c, ReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE)
        if (pi != null) (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pi)
        done(c, id)
    }

    fun count(c: Context) = load(c).size

    fun has(c: Context, text: String) = load(c).any { it.getString("text") == text }

    fun done(c: Context, id: Int) = save(c, load(c).filter { it.getInt("id") != id })

    /** phone restart ke baad alarms dobara lagata hai */
    fun restore(c: Context) = load(c).forEach { schedule(c, it) }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) { Reminders.restore(context); Daily.restore(context); return }
        val text = intent.getStringExtra("text") ?: return
        val id = intent.getIntExtra("id", 0)
        Reminders.done(context, id)
        Marjan.init(context)
        Handler(Looper.getMainLooper()).postDelayed({ Marjan.remind(text) }, 1500)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("remind", "Yaad dihani", NotificationManager.IMPORTANCE_HIGH))
            Notification.Builder(context, "remind")
        } else @Suppress("DEPRECATION") Notification.Builder(context).setDefaults(Notification.DEFAULT_ALL)
            .setPriority(Notification.PRIORITY_HIGH)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        manager.notify(id, builder.setContentTitle("Marjan: yaad dihani").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentIntent(open).setAutoCancel(true).build())
    }
}

// ---------- WhatsApp / SMS notifications (sirf poochne par sunati hai) ----------
class NoteService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val sms = Telephony.Sms.getDefaultSmsPackage(this)
        if (sbn.packageName !in listOf("com.whatsapp", "com.whatsapp.w4b", sms)) return
        val n = sbn.notification
        if (n.flags and (Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_ONGOING_EVENT) != 0) return
        val who = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return
        val text = n.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return
        val line = "$who: ${text.take(200)}"
        // sirf yaad-dasht (RAM) me, phone par save nahi hota
        synchronized(latest) {
            latest.remove(line)
            latest.add(line)
            while (latest.size > 10) latest.removeAt(0)
        }
    }

    companion object {
        private val latest = ArrayList<String>()
        fun take(): List<String> = synchronized(latest) { latest.takeLast(5).also { latest.clear() } }
    }
}

// ---------- WhatsApp ka Send button khud dabana (ikhtiyari) ----------
class SendService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val body = expected ?: return
        if (System.currentTimeMillis() > until) { expected = null; return }
        val root = rootInActiveWindow ?: return
        val app = root.packageName?.toString() ?: return
        if (app != "com.whatsapp" && app != "com.whatsapp.w4b") return
        fun find(id: String): AccessibilityNodeInfo? = root.findAccessibilityNodeInfosByViewId("$app:id/$id").firstOrNull()
        // sirf tab dabao jab box me bilkul wohi message ho jo Marjan ne likha
        if (find("entry")?.text?.toString()?.trim() != body.trim()) return
        val button = find("send") ?: return
        expected = null
        if (button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            Handler(Looper.getMainLooper()).postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, 900)
        }
    }

    override fun onInterrupt() {}

    override fun onServiceConnected() { live = this }
    override fun onDestroy() { live = null; super.onDestroy() }

    /** screen par jo nazar aa raha hai. Password wale khane nahi parhe jate. */
    fun screenText(): String {
        val lines = LinkedHashSet<String>()
        var left = 1500
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || left <= 0 || depth > 40) return
            if (node.isVisibleToUser && !node.isPassword) {
                val text = (node.text ?: node.contentDescription)?.toString()?.trim().orEmpty()
                if (text.length > 1 && lines.add(text)) left -= text.length
            }
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(rootInActiveWindow, 0)
        return lines.joinToString("۔ ").take(1500)
    }

    companion object {
        var live: SendService? = null
            private set
        private var expected: String? = null
        private var until = 0L
        fun arm(body: String) { expected = body; until = System.currentTimeMillis() + 12000 }
    }
}
