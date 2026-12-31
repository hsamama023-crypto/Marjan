package com.marjan.assistant

import android.content.Context
import org.json.JSONObject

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

    fun report(c: Context): String {
        val p = Persona.prefs(c)
        val tasks = Marjan.items("tasks")
        val notes = Persona.list(c, "notes").size
        return "صبح بخیر ${Marjan.userName}! " + p.getString("weather", "") + " " + p.getString("namaz", "") +
            " آپ کی ${Reminders.count(c)} یاد دہانیاں، ${tasks.size} کام اور $notes نوٹس ہیں۔" +
            (if (tasks.isEmpty()) "" else " آخری کام: ${tasks.last()}")
    }
}
