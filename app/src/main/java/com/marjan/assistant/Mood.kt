package com.marjan.assistant

import android.content.Context

/** Mood ka andaza: alfaz aur awaaz ki onchai se. Ye pakka pata nahi, sirf andaza hai. */
object Mood {
    var label = "Normal"
        private set
    var percent = 50
        private set
    var onChange: (() -> Unit)? = null
    private var loud = 0f
    private var samples = 0

    fun hear(rms: Float) { loud += rms; samples++ }

    private val words = listOf(
        "Udaas" to listOf("udaas", "udas", "اداس", "pareshan", "پریشان", "dukhi", "دکھی", "rona", "رونا", "bura lag", "برا لگ", "tension", "ٹینشن", "dil nahi lag", "دل نہیں لگ"),
        "Thake hue" to listOf("thak", "تھک", "neend", "نیند", "bore", "بور", "sar dard", "سر درد"),
        "Khush" to listOf("khush", "خوش", "maza aa", "مزا آ", "مزہ آ", "zabardast", "زبردست", "alhamdulillah", "الحمدللہ", "mubarak", "مبارک"))

    fun feel(text: String) {
        val t = Parser.clean(text)
        val level = if (samples > 0) loud / samples else 4f
        loud = 0f; samples = 0
        val best = words.map { (name, list) -> name to list.count { t.contains(it) } }.maxByOrNull { it.second }!!
        if (best.second > 0) {
            label = best.first
            // dheemi awaaz udaasi/thakan ko, onchi awaaz khushi ko thora barhati hai
            val voice = if ((label == "Khush" && level > 5f) || (label != "Khush" && level < 3f)) 12 else 0
            percent = minOf(95, 60 + best.second * 10 + voice)
        } else { label = "Normal"; percent = 50 }
        onChange?.invoke()
    }

    /** udaas hon to pehle haal poochho */
    fun command(c: Context, said: String, t: String): Boolean {
        if (label != "Udaas" || t.split(" ").size > 7) return false
        Marjan.answer(said, "Kya hua ${Marjan.userName} Sir? Udaas lag rahe hain Sir.")
        return true
    }
}
