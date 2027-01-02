package com.marjan.assistant

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar

/**
 * Dream Mode: raat 3 baje (ya agli subah app khulne par) kal tak ki baatein AI se parhwa kar
 * ahem baatein memory me rakhti hai aur salam/theek hai jaisi fazool lines mitati hai.
 */
object Dream {
    @Volatile private var running = false

    private fun midnight() = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun schedule(c: Context) {
        val at = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 3); set(Calendar.MINUTE, 0) }.timeInMillis
        val intent = PendingIntent.getBroadcast(c, 3300, Intent(c, DreamReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching { (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent) }
    }

    /** subah ka jumla, ek hi bar */
    fun news(c: Context): String {
        val p = Persona.prefs(c)
        val top = p.getString("dreamnews", "").orEmpty()
        if (top.isEmpty()) return ""
        p.edit().remove("dreamnews").apply()
        return " Sir, raat ko maine aap ki baaton ko yaad kiya. Aap ne ye ahem baat kahi thi: $top"
    }

    private val filler = Regex("^(salam|assalam o alaikum|hello|hi|hey|ok|okay|ji|haan|han|hmm|acha|achha|theek hai|thik hai|shukriya|bas|band karo|marjan|" +
        "سلام|السلام علیکم|ہیلو|اوکے|جی|ہاں|ہمم|اچھا|ٹھیک ہے|شکریہ|بس|بند کرو|مرجان)$")

    /** background me chalta hai; then hamesha main thread par */
    fun run(c: Context, then: () -> Unit) {
        val app = c.applicationContext
        val main = Handler(Looper.getMainLooper())
        val key = Marjan.geminiKey
        val today = midnight()
        val since = Persona.prefs(app).getLong("dreamed", today - 86_400_000L)
        if (running || key.isEmpty() || since >= today) { main.post(then); return }
        val chat = Chats.current(app)
        if (chat.optBoolean("secret")) { main.post(then); return } // secret chat kabhi nahi
        val old = Chats.messages(app, chat.getString("id")).filter { it.optLong("at") in since until today && it.optString("w") == "you" }
        if (old.size < 2) { Persona.prefs(app).edit().putLong("dreamed", today).apply(); main.post(then); return }
        running = true
        val prompt = "Ye user ki pichli baatein hain. Sirf woh nikalo jo user ne khud kahi. Sehat, paise ya password jaisi nazuk baat mat rakho. " +
            "Sirf JSON do: {\"important\":[\"ahem yaad rakhne wali baat, max 5\"],\"top\":\"sab se ahem ek jumla\",\"likes\":[],\"dislikes\":[],\"routine\":[]}\n" +
            old.takeLast(80).joinToString("\n") { "- " + it.optString("t").take(200) }
        Thread {
            val result = runCatching { think(key, prompt) }.getOrNull()
            main.post {
                running = false
                if (result != null) {
                    val important = result.optJSONArray("important") ?: JSONArray()
                    for (i in 0 until important.length()) Marjan.keep(important.getString(i))
                    Kirdar.learn(app, result)
                    Persona.prefs(app).edit().putString("dreamnews", result.optString("top")).putLong("dreamed", today).apply()
                    Marjan.tidy { who, text, at -> at < today && who == "you" && filler.matches(Parser.clean(text)) }
                }
                then()
            }
        }.start()
    }

    private fun think(key: String, prompt: String): JSONObject? {
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user")
            .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json")).toString()
        for (model in listOf("gemini-3.5-flash-lite", "gemini-2.5-flash-lite")) {
            val h = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
            try {
                h.connectTimeout = 8000
                h.readTimeout = 20000
                h.requestMethod = "POST"
                h.doOutput = true
                h.setRequestProperty("Content-Type", "application/json")
                h.setRequestProperty("x-goog-api-key", key)
                h.outputStream.use { it.write(body.toByteArray()) }
                if (h.responseCode != 200) continue
                val text = JSONObject(h.inputStream.bufferedReader().readText()).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                return JSONObject(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1))
            } catch (_: Exception) {
            } finally { h.disconnect() }
        }
        return null
    }
}

class DreamReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Marjan.init(context)
        Dream.schedule(context)
        val pending = goAsync()
        var done = false
        val finish = { if (!done) { done = true; pending.finish() } }
        Handler(Looper.getMainLooper()).postDelayed(finish, 9000) // Android zyada der nahi deta; baqi subah ho jata hai
        Dream.run(context, finish)
    }
}
