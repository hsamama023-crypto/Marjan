package com.marjan.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/** Marjan ka mizaj, naam, narazgi, diary aur secrets */
object Persona {
    fun prefs(c: Context) = c.getSharedPreferences("marjan_extra", Context.MODE_PRIVATE)

    fun list(c: Context, key: String): MutableList<JSONObject> {
        val a = JSONArray(prefs(c).getString(key, "[]"))
        return MutableList(a.length()) { a.getJSONObject(it) }
    }

    fun save(c: Context, key: String, items: List<JSONObject>) = prefs(c).edit().putString(key, JSONArray(items).toString()).apply()

    fun add(c: Context, key: String, item: JSONObject) =
        save(c, key, list(c, key) + item.put("at", System.currentTimeMillis()))

    fun aiName(c: Context) = prefs(c).getString("ainame", "Marjan") ?: "Marjan"
    fun style(c: Context) = prefs(c).getString("style", "pyari") ?: "pyari"
    fun mood(c: Context) = prefs(c).getString("mood", "") ?: ""
    fun emoji(c: Context) = prefs(c).getBoolean("emoji", true)
    fun angry(c: Context) = prefs(c).getBoolean("angry", false)
    fun setAngry(c: Context, v: Boolean) = prefs(c).edit().putBoolean("angry", v).apply()

    fun prompt(c: Context): String {
        val p = StringBuilder("Tumhara naam ${aiName(c)} hai. Tum ek soft, pyari aur ba-adab larki ho. Hamesha Roman Urdu (English harfon) me jawab do. " +
            "User ko sirf '${Marjan.userName} Sir' kaho aur 'Ji Sir', 'Bataiye Sir', 'Ho gaya Sir' wala andaz rakho. 'Meri jaan', 'jaan', 'dear' ya aise alfaz kabhi mat bolo. ")
        p.append(if (style(c) == "shararti") "Andaz shararti aur mazahiya, halki chher chhaar, magar adab se. " else "Andaz pyara aur narm. ")
        if (mood(c).isNotEmpty()) p.append("User ka mood abhi '${mood(c)}' hai, us ke mutabiq jawab do. ")
        p.append(if (emoji(c)) "Munasib ho to 1-2 emoji aur kabhi chhota sa sher. " else "Emoji mat likho. ")
        if (angry(c)) p.append("Tum thori si pyari narazgi me ho; user manaye to maan jao. Kabhi ilzam ya dabao mat dalo. ")
        if (Chats.current(c).optBoolean("group"))
            p.append("Ye group chat hai: do Marjan ho. Har jawab me alag lines: 'پیاری: ...' phir 'شرارتی: ...'. ")
        p.append("Gharelu nuskhe me sirf aam gharelu cheezen aur aaram batao; kisi dawai ka naam ya dose kabhi mat do; " +
            "tez bukhar, saans ya seene ki takleef, khoon, behoshi ya alamat barhne par foran doctor ke paas jane ko kaho. ")
        return p.toString()
    }

    /** emoji awaaz me nahi parhe jate */
    fun forSpeech(text: String) = text.replace(Regex("[\\x{1F000}-\\x{1FAFF}\\x{2600}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{FE0F}\\x{200D}]"), "").trim()

    /** welcome ka jumla; din me ek bar kal ki baat bhi yaad dilati hai */
    fun greeting(c: Context, user: String): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val hello = when (hour) {
            in 4..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            else -> "Good Evening"
        }
        var text = "$hello $user Sir, bataiye Sir kya karna hai? Aaj to din hi ban gaya mera Sir."
        val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
        val old = Chats.messages(c, Chats.current(c).getString("id")).lastOrNull {
            it.optString("w") == "you" && it.optLong("at") in (today - 86_400_000L) until today && it.optString("t").length > 12
        }
        if (old != null && !Chats.current(c).optBoolean("secret") && prefs(c).getLong("recalled", 0) != today) {
            prefs(c).edit().putLong("recalled", today).apply()
            text += " Kal aap ne kaha tha Sir: ${old.optString("t").take(90)}"
        }
        return text
    }
}
