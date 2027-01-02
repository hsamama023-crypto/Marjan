package com.marjan.assistant

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

/** Notes, kharcha, shopping ke awaaz wale commands aur subah ki report */
object Kaam {
    private fun String.after(vararg starts: String): String? =
        starts.firstOrNull { startsWith("$it ") }?.let { removePrefix("$it ").trim() }

    fun command(c: Context, said: String, t: String): Boolean {
        t.after("note likho", "note likh do", "نوٹ لکھو", "نوٹ لکھ دو")?.let {
            Persona.add(c, "notes", JSONObject().put("text", it))
            Marjan.answer(said, "نوٹ لکھ لیا۔ ہو گیا")
            return true
        }
        t.after("kharcha likho", "kharcha", "خرچہ لکھو", "خرچہ")?.let { rest ->
            val amount = Regex("[0-9]+").find(rest)?.value?.toLongOrNull() ?: return false
            Persona.add(c, "money", JSONObject().put("text", rest.replace("$amount", "").trim().ifEmpty { "خرچہ" }).put("amount", -amount))
            Marjan.answer(said, "$amount روپے خرچہ لکھ دیا۔")
            return true
        }
        Regex("^(?:shopping|شاپنگ)(?: list| لسٹ)? (?:me|mein|میں) (.+?) (?:daalo|dalo|add karo|likho|ڈالو|لکھو|ایڈ کرو)$").find(t)?.let {
            Persona.add(c, "shop", JSONObject().put("text", it.groupValues[1]))
            Marjan.answer(said, "${it.groupValues[1]} شاپنگ لسٹ میں ڈال دیا۔")
            return true
        }
        return false
    }

    private fun get(url: String): JSONObject {
        val h = URL(url).openConnection() as HttpURLConnection
        h.connectTimeout = 2500
        h.readTimeout = 2500
        try { return JSONObject(h.inputStream.bufferedReader().readText()) } finally { h.disconnect() }
    }

    /** background thread par. Net na ho to pichla mausam/waqt rehta hai */
    fun refresh(c: Context) {
        runCatching {
            val p = get("https://geocoding-api.open-meteo.com/v1/search?count=1&countryCode=PK&name=" +
                URLEncoder.encode(Marjan.city, "UTF-8")).getJSONArray("results").getJSONObject(0)
            val at = "latitude=${p.getDouble("latitude")}&longitude=${p.getDouble("longitude")}"
            val now = get("https://api.open-meteo.com/v1/forecast?current=temperature_2m&timezone=auto&$at")
                .getJSONObject("current").getDouble("temperature_2m").roundToInt()
            val edit = Persona.prefs(c).edit().putString("weather", "${p.getString("name")} میں درجہ حرارت $now ڈگری ہے۔")
            edit.apply()
            val t = get("https://api.aladhan.com/v1/timings?method=1&school=1&$at").getJSONObject("data").getJSONObject("timings")
            edit.putString("namaz", "نماز: فجر ${t.getString("Fajr")}، ظہر ${t.getString("Dhuhr")}، عصر ${t.getString("Asr")}، مغرب ${t.getString("Maghrib")}، عشاء ${t.getString("Isha")}۔").apply()
        }
    }

    /** Settings me apne waqt diye hon to wahi, warna internet wale */
    fun namaz(c: Context): String {
        val p = Persona.prefs(c)
        val mine = org.json.JSONArray(p.getString("namazfix", "[]"))
        val names = listOf("فجر", "ظہر", "عصر", "مغرب", "عشاء")
        val list = names.indices.filter { mine.optString(it).isNotEmpty() }.joinToString("، ") { "${names[it]} ${mine.optString(it)}" }
        return if (list.isEmpty()) p.getString("namaz", "").orEmpty() else "نماز: $list۔"
    }

    fun report(c: Context): String {
        val p = Persona.prefs(c)
        val tasks = Marjan.items("tasks")
        val notes = Persona.list(c, "notes").size
        return "صبح بخیر ${Marjan.userName} Sir! " + p.getString("weather", "") + " " + namaz(c) +
            " آپ کی ${Reminders.count(c)} یاد دہانیاں، ${tasks.size} کام اور $notes نوٹس ہیں۔" +
            (if (tasks.isEmpty()) "" else " آخری کام: ${tasks.last()}")
    }
}
