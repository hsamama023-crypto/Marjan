package com.marjan.assistant

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors

/** Supabase me yaadein, baatein aur kaam. Publishable key public hoti hai; data aap ki secret key ke baghair nahi khulta. */
object Sync {
    const val HOST = "leneuuwtxyvwijvhinww.supabase.co"
    const val KEY = "sb_publishable_B0ZID1IkbdeUJZseu9p6TA_3Pq8ilSV"
    private val net = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    private fun prefs(c: Context) = c.getSharedPreferences("marjan_cloud", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("on", true)
    fun setEnabled(c: Context, on: Boolean) = prefs(c).edit().putBoolean("on", on).apply()
    /** PC se jorne ke baad hi realtime sunte hain */
    fun linked(c: Context) = prefs(c).getBoolean("linked", false)

    @Synchronized
    fun secret(c: Context): String = prefs(c).getString("secret", null) ?: ByteArray(32)
        .also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        .also { prefs(c).edit().putString("secret", it).apply() }

    fun channel(c: Context) = "mj-" + MessageDigest.getInstance("SHA-256")
        .digest((secret(c) + "rt").toByteArray()).joinToString("") { "%02x".format(it) }

    private fun rpc(name: String, body: JSONObject): String? = runCatching {
        val h = URL("https://$HOST/rest/v1/rpc/$name").openConnection() as HttpURLConnection
        h.requestMethod = "POST"
        h.connectTimeout = 6000
        h.readTimeout = 8000
        h.doOutput = true
        h.setRequestProperty("apikey", KEY)
        h.setRequestProperty("Content-Type", "application/json")
        h.outputStream.use { it.write(body.toString().toByteArray()) }
        try { if (h.responseCode in 200..299) h.inputStream.bufferedReader().readText() else null } finally { h.disconnect() }
    }.getOrNull()

    /** kind: message, memory, task. due = epoch millis */
    fun add(c: Context, kind: String, body: String, who: String = "", due: Long = 0) {
        if (!enabled(c)) return
        val o = JSONObject().put("p_secret", secret(c)).put("p_kind", kind).put("p_body", body).put("p_who", who).put("p_device", "mobile")
        if (due > 0) o.put("p_due", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US).format(java.util.Date(due)))
        net.execute { rpc("mj_add", o) }
    }

    fun pull(c: Context, then: (JSONObject?) -> Unit) {
        val o = JSONObject().put("p_secret", secret(c))
        net.execute {
            val result = rpc("mj_pull", o)?.let { runCatching { JSONObject(it) }.getOrNull() }
            main.post { then(result) }
        }
    }

    /** PC par daalne wala 8 hindson ka code, 5 minute ke liye */
    fun pairCode(c: Context, then: (String?) -> Unit) {
        val o = JSONObject().put("p_secret", secret(c))
        net.execute {
            val code = rpc("mj_pair_create", o)?.trim()?.trim('"')?.takeIf { it.length == 8 }
            if (code != null) prefs(c).edit().putBoolean("linked", true).apply()
            main.post { then(code) }
        }
    }

    fun forget(c: Context) {
        val o = JSONObject().put("p_secret", secret(c))
        net.execute { rpc("mj_forget", o) }
        prefs(c).edit().remove("secret").putBoolean("linked", false).apply()
    }
}
