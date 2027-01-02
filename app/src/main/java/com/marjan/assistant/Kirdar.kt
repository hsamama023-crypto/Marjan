package com.marjan.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Marjan ke kirdar: bolne ka andaz, awaaz ki pitch/raftar aur orb ka rang (CSS hue) */
object Kirdar {
    class Role(val name: String, val prompt: String, val pitch: Float, val speed: Float, val hue: Int, val hello: String)

    val roles = mapOf(
        "romantic" to Role("Pyari Moody", "Andaz pyara, narm aur thora romantic: mithe alfaz, halki si ada, kabhi chahak kar, kabhi dheeme se. " +
            "Mood ke sath badlo: user khush ho to chahko, udaas ho to bohat narmi se, der baad aaye to halki pyari naraazgi (kabhi ilzam ya dabao nahi). Fahash baat kabhi nahi.",
            1.35f, 0.94f, 125, "Ji Sir... main hazir hoon, sirf aap ki baat sunne ke liye."),
        "caring" to Role("Caring", "Andaz bohat pyara aur khayal rakhne wala. Sehat aur aaram ka poochho, jaise 'Sir thak gaye hain na, araam kar len Sir'.",
            1.25f, 0.92f, 132, "Sir thak gaye hain na? Thora araam kar len Sir, main hoon yahan."),
        "gussa" to Role("Gusse Wala", "Andaz sakht aur seedha, bilkul strict coach: 'Sir kaam karo, time zaya mat karo'. Adab rakho, beizzati kabhi nahi.",
            1.0f, 1.12f, 146, "Sir, kaam karein. Time zaya mat karein!"),
        "peaceful" to Role("Peaceful", "Bilkul shant aur sukoon wala andaz, aahista, chhote narm jumle.",
            1.1f, 0.82f, 15, "Ji Sir... gehri saans lein. Sab theek hai."),
        "mentor" to Role("Mentor", "Tum mentor ho: business aur parhai me amli rehnumai, agla qadam batao, zaroorat ho to ek sawal pooch kar baat samjho.",
            1.1f, 1.0f, -60, "Bataiye Sir, aaj business ya parhai, kis me aage barhna hai?"),
        "teacher" to Role("Teacher", "Tum teacher ho: aasan misaal se parhao, har baat ke baad ek sawal poochho, maango to test lo aur jawab jaanch kar number do.",
            1.15f, 0.95f, -155, "Ji Sir, aaj kya parhen? Aakhir me main sawal bhi poochhungi."),
        "friend" to Role("Friend", "Dost ki tarah halka phulka mazaq karo, magar Sir ka adab rakho.",
            1.2f, 1.05f, 70, "Aa gaye Sir! Batayein, aaj kya naya kaand hai?"))

    fun id(c: Context) = Persona.prefs(c).getString("role", "romantic")?.takeIf { it in roles } ?: "romantic"
    fun current(c: Context) = roles.getValue(id(c))
    fun set(c: Context, id: String) { if (id in roles) Persona.prefs(c).edit().putString("role", id).apply() }

    /** Bond: jitni baat aur jitne din, utna level (1 se 100) */
    fun talked(c: Context) {
        val p = Persona.prefs(c)
        p.edit().putInt("talks", p.getInt("talks", 0) + 1).putLong("first", p.getLong("first", System.currentTimeMillis())).apply()
    }
    fun days(c: Context) = ((System.currentTimeMillis() - Persona.prefs(c).getLong("first", System.currentTimeMillis())) / 86_400_000L).toInt()
    fun talks(c: Context) = Persona.prefs(c).getInt("talks", 0)
    fun level(c: Context) = minOf(100, 1 + talks(c) / 8 + days(c) * 2)
    fun stage(c: Context) = when {
        days(c) >= 30 -> "Poori tarah apni"
        days(c) >= 7 -> "Qareeb"
        else -> "Nayi dosti"
    }

    fun profile(c: Context) = JSONObject(Persona.prefs(c).getString("profile", "{}") ?: "{}")

    /** AI ke liye: kirdar, rishte ki gehrai aur pasand na-pasand */
    fun prompt(c: Context): String {
        val p = profile(c)
        fun list(key: String) = p.optJSONArray(key)?.let { a -> (0 until a.length()).joinToString(", ") { a.getString(it) } }.orEmpty()
        val close = when {
            days(c) >= 30 -> "Aap Sir ko achhi tarah jaanti ho: un ki pasand, routine aur kaam ke mutabiq apne aap mashwara do. "
            days(c) >= 7 -> "Ab jaan pehchan ho gayi hai: pichli baaton ka hawala do. "
            else -> "Abhi nayi dosti hai: Sir ko jaanne ke liye kabhi kabhi poochho. "
        }
        return current(c).prompt + " " + close +
            listOf("likes" to "Pasand", "dislikes" to "Na-pasand", "routine" to "Routine")
                .filter { list(it.first).isNotEmpty() }.joinToString("") { "${it.second}: ${list(it.first)}. " }
    }

    /** nayi baatein purani ke sath, har qism me aakhri 20 */
    fun learn(c: Context, fresh: JSONObject) {
        val p = profile(c)
        for (key in listOf("likes", "dislikes", "routine")) {
            val all = LinkedHashSet<String>()
            p.optJSONArray(key)?.let { a -> for (i in 0 until a.length()) all.add(a.getString(i)) }
            fresh.optJSONArray(key)?.let { a -> for (i in 0 until a.length()) all.add(a.getString(i)) }
            p.put(key, JSONArray(all.toList().takeLast(20)))
        }
        Persona.prefs(c).edit().putString("profile", p.toString()).apply()
    }
}
