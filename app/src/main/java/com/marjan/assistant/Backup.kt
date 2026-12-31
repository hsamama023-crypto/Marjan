package com.marjan.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Chats, memory, notes file me. Sirf neeche likhi cheezen jati hain: API keys aur secrets kabhi nahi. */
object Backup {
    private val main = listOf("memory", "tasks", "orders", "reminders")
    private val extra = listOf("notes", "money", "shop", "diary", "songs", "habits", "daily")

    private fun mainPrefs(c: Context) = c.getSharedPreferences("marjan", Context.MODE_PRIVATE)

    fun make(c: Context): String = JSONObject()
        .put("app", "marjan").put("version", 1)
        .put("main", JSONObject().apply { main.forEach { put(it, mainPrefs(c).getString(it, "[]")) } })
        .put("extra", JSONObject().apply { extra.forEach { put(it, Persona.prefs(c).getString(it, "[]")) } })
        .put("chats", Chats.export(c))
        .toString()

    /** purani list ki jagah file wali list; chats milayi jati hain */
    fun restore(c: Context, text: String) {
        val data = JSONObject(text)
        require(data.optString("app") == "marjan")
        fun clean(o: JSONObject, key: String) = o.optString(key).takeIf { it.isNotEmpty() }?.let { JSONArray(it).toString() }
        val m = data.getJSONObject("main")
        val e = data.getJSONObject("extra")
        val mainEdit = mainPrefs(c).edit()
        main.forEach { key -> clean(m, key)?.let { mainEdit.putString(key, it) } }
        Daily.all(c).forEach { Daily.remove(c, it.getInt("id")) }
        val extraEdit = Persona.prefs(c).edit()
        extra.forEach { key -> clean(e, key)?.let { extraEdit.putString(key, it) } }
        mainEdit.commit()
        extraEdit.commit()
        Reminders.restore(c)
        Daily.restore(c)
        data.optJSONObject("chats")?.let { Chats.import(c, it) }
    }
}
