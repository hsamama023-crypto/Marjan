package com.marjan.assistant

import android.content.Context
import android.os.SystemClock
import java.security.MessageDigest
import java.util.UUID

/** Settings ka PIN: sirf salted hash save hota hai, backup me nahi jata */
object Pin {
    private var wrong = 0
    private var waitUntil = 0L

    private fun hash(salt: String, pin: String) = MessageDigest.getInstance("SHA-256")
        .digest((salt + pin).toByteArray()).joinToString("") { "%02x".format(it) }

    fun has(c: Context) = Persona.prefs(c).contains("pin")

    fun set(c: Context, pin: String) {
        wrong = 0
        val edit = Persona.prefs(c).edit()
        if (pin.isEmpty()) edit.remove("pin").remove("pinSalt")
        else UUID.randomUUID().toString().let { edit.putString("pinSalt", it).putString("pin", hash(it, pin)) }
        edit.apply()
    }

    /** "ok" ya dikhane wala paigham */
    fun check(c: Context, pin: String): String {
        val now = SystemClock.elapsedRealtime()
        if (now < waitUntil) return "${(waitUntil - now) / 1000 + 1} second baad koshish karein"
        val p = Persona.prefs(c)
        if (p.getString("pin", "") == hash(p.getString("pinSalt", "") ?: "", pin)) {
            wrong = 0
            return "ok"
        }
        if (++wrong >= 5) {
            wrong = 0
            waitUntil = now + 30000
            return "5 dafa ghalat. 30 second baad koshish karein"
        }
        return "Ghalat PIN"
    }
}
