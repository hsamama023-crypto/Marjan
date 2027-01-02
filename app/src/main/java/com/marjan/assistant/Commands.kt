package com.marjan.assistant

import android.content.Context
import org.json.JSONObject

/** Naye awaaz wale commands. true = yahin sambhal liya. */
object Commands {
    private fun link(c: Context, t: String): Boolean {
        val go = listOf("jao", "jaao", "aa", "chali", "chalo", "move", "shift", "جاؤ", "آ", "آؤ", "چلی", "چلو", "موو", "شفٹ").any { " $t ".contains(" $it ") }
        if (!go) return false
        if (listOf("pc", "computer", "پی سی", "کمپیوٹر").any { " $t ".contains(" $it ") }) { Handoff.toPc(c); return true }
        if (listOf("mobile", "موبائل").any { " $t ".contains(" $it ") }) { Marjan.answer(null, "Ji Sir, main mobile par hi hoon."); return true }
        return false
    }

    fun run(c: Context, said: String): Boolean {
        val t = Parser.clean(said)
        fun after(vararg starts: String): String? = starts.firstOrNull { t.startsWith("$it ") }?.let { t.removePrefix("$it ").trim() }
        fun any(vararg phrases: String) = phrases.any { t == it || t.startsWith("$it ") }

        // secret aur diary AI ko nahi jate, chat me bhi nahi likhe jate
        after("secret rakho", "raaz rakho", "راز رکھو", "سیکرٹ رکھو")?.let {
            Persona.add(c, "secrets", JSONObject().put("text", it))
            Marjan.answer("🔒 (secret)", "ٹھیک ہے، یہ راز میرے پاس رہے گا۔", "note")
            return true
        }
        after("diary likho", "diary mein likho", "ڈائری لکھو", "ڈائری میں لکھو")?.let {
            Persona.add(c, "diary", JSONObject().put("text", it))
            Marjan.answer("📔 (diary)", "ڈائری میں لکھ دیا۔", "note")
            return true
        }
        if (Persona.angry(c) && listOf("sorry", "maaf", "معاف", "سوری", "maan jao", "مان جاؤ").any { t.contains(it) }) {
            Persona.setAngry(c, false)
            Marjan.answer(said, "چلیں، معاف کیا۔ اب میں بالکل ٹھیک ہوں۔ 😊")
            return true
        }
        if (listOf("bakwas", "stupid", "pagal ho", "بکواس", "پاگل ہو", "بےوقوف", "bewaqoof").any { t.contains(it) }) {
            Persona.setAngry(c, true)
            Marjan.answer(said, "ہوں! میں تھوڑی سی ناراض ہوں۔ پیار سے منائیں تو مان جاؤں گی۔")
            return true
        }
        if (any("good morning", "گڈ مارننگ", "صبح بخیر", "subah bakhair")) {
            Marjan.answer(said, "صبح بخیر ${Marjan.userName} Sir! اللہ آپ کا دن اچھا کرے۔ ☀️"); return true
        }
        if (any("good night", "گڈ نائٹ", "شب بخیر", "shab bakhair")) {
            Marjan.answer(said, "شب بخیر ${Marjan.userName} Sir! موبائل رکھ کر آرام سے سو جاؤ۔ 🌙"); return true
        }
        return link(c, t) || Laptop.command(c, said, t) || Routines.command(c, said, t) || Kaam.command(c, said, t) || Extra.command(c, said, t) || Mood.command(c, said, t)
    }
}
