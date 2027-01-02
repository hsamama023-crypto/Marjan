package com.marjan.assistant

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Chats phone par save hoti hain. Secret chat sirf RAM me rehti hai. */
object Chats {
    private val secret = HashMap<String, MutableList<JSONObject>>()

    private fun prefs(c: Context) = c.getSharedPreferences("marjan_chats", Context.MODE_PRIVATE)
    private fun file(c: Context, id: String) = File(c.filesDir, "chat_$id.json")

    fun index(c: Context): MutableList<JSONObject> {
        val a = JSONArray(prefs(c).getString("index", "[]"))
        val list = MutableList(a.length()) { a.getJSONObject(it) }
        if (list.isEmpty()) {
            list.add(JSONObject().put("id", "main").put("name", "Meri chat"))
            saveIndex(c, list)
        }
        return list
    }

    private fun saveIndex(c: Context, list: List<JSONObject>) =
        prefs(c).edit().putString("index", JSONArray(list).toString()).apply()

    fun current(c: Context): JSONObject {
        val list = index(c)
        val id = prefs(c).getString("current", "main")
        return list.firstOrNull { it.getString("id") == id } ?: list[0]
    }

    fun messages(c: Context, id: String): MutableList<JSONObject> {
        secret[id]?.let { return it }
        val f = file(c, id)
        if (!f.exists()) return mutableListOf()
        return runCatching {
            val a = JSONArray(f.readText())
            MutableList(a.length()) { a.getJSONObject(it) }
        }.getOrDefault(mutableListOf())
    }

    private fun write(c: Context, id: String, list: List<JSONObject>) {
        if (secret.containsKey(id)) secret[id] = list.toMutableList()
        else file(c, id).writeText(JSONArray(list.takeLast(500)).toString())
    }

    fun add(c: Context, who: String, text: String) {
        val chat = current(c)
        val id = chat.getString("id")
        if (chat.optBoolean("secret") && id !in secret) secret[id] = mutableListOf()
        write(c, id, messages(c, id) + JSONObject().put("w", who).put("t", text).put("at", System.currentTimeMillis()))
    }

    fun load(c: Context): List<Pair<String, String>> =
        messages(c, current(c).getString("id")).takeLast(60).map { it.getString("w") to it.getString("t") }

    /** Dream mode: fazool "you" line aur us ke foran baad wala jawab */
    fun tidy(c: Context, useless: (String, String, Long) -> Boolean) {
        val id = current(c).getString("id")
        var drop = false
        val kept = messages(c, id).filter {
            val who = it.optString("w")
            val mine = useless(who, it.optString("t"), it.optLong("at"))
            val answer = drop && who == "marjan"
            drop = mine
            !mine && !answer
        }
        write(c, id, kept)
    }

    fun clear(c: Context) = write(c, current(c).getString("id"), emptyList())

    fun create(c: Context, name: String, isSecret: Boolean, group: Boolean) {
        val id = System.currentTimeMillis().toString()
        val title = name.ifBlank { if (isSecret) "Secret chat" else if (group) "Group chat" else "Nayi chat" }
        saveIndex(c, index(c) + JSONObject().put("id", id).put("name", title).put("secret", isSecret).put("group", group))
        if (isSecret) secret[id] = mutableListOf()
        open(c, id)
    }

    fun open(c: Context, id: String) {
        val old = current(c)
        prefs(c).edit().putString("current", id).apply()
        if (old.optBoolean("secret") && old.getString("id") != id) delete(c, old.getString("id"))
    }

    fun delete(c: Context, id: String) {
        secret.remove(id)
        file(c, id).delete()
        saveIndex(c, index(c).filter { it.getString("id") != id })
    }

    fun rename(c: Context, id: String, name: String) {
        if (name.isBlank()) return
        saveIndex(c, index(c).map { if (it.getString("id") == id) it.put("name", name) else it })
    }

    /** Secret chats mita deta hai (awaaz ki cache samet). true = kuch mitaya */
    fun dropSecret(c: Context): Boolean {
        val ids = index(c).filter { it.optBoolean("secret") }.map { it.getString("id") }
        if (ids.isEmpty()) return false
        ids.forEach { delete(c, it) }
        c.cacheDir.listFiles()?.filter { it.name.startsWith("tts_") }?.forEach { it.delete() }
        return true
    }

    /** Aakhri milte julte message par pin lagata/hatata hai */
    fun pin(c: Context, who: String, text: String) {
        val id = current(c).getString("id")
        val list = messages(c, id)
        list.lastOrNull { it.getString("w") == who && it.getString("t") == text }?.let { it.put("pin", !it.optBoolean("pin")) }
        write(c, id, list)
    }

    private fun find(c: Context, keep: (JSONObject) -> Boolean): JSONArray {
        val out = JSONArray()
        val day = SimpleDateFormat("d MMM h:mm a", Locale.ENGLISH)
        for (chat in index(c).filterNot { it.optBoolean("secret") }) {
            for (m in messages(c, chat.getString("id")).filter(keep)) {
                out.put(JSONObject().put("chat", chat.getString("name")).put("id", chat.getString("id"))
                    .put("who", m.getString("w")).put("text", m.getString("t")).put("at", day.format(Date(m.optLong("at")))))
            }
        }
        return out
    }

    fun search(c: Context, q: String) = find(c) { q.isNotBlank() && it.getString("t").contains(q.trim(), ignoreCase = true) }
    fun pinned(c: Context) = find(c) { it.optBoolean("pin") }

    // ---------- backup (secret chats shamil nahi) ----------
    fun export(c: Context): JSONObject {
        val chats = JSONArray()
        index(c).filterNot { it.optBoolean("secret") }.forEach {
            chats.put(JSONObject().put("info", it).put("messages", JSONArray(messages(c, it.getString("id")))))
        }
        return JSONObject().put("chats", chats)
    }

    fun import(c: Context, data: JSONObject) {
        val chats = data.optJSONArray("chats") ?: return
        val list = index(c)
        for (i in 0 until chats.length()) {
            val info = chats.getJSONObject(i).getJSONObject("info")
            val id = info.getString("id")
            if (!id.matches(Regex("[a-z0-9]{1,20}"))) continue
            list.removeAll { it.getString("id") == id }
            list.add(info.put("secret", false))
            val m = chats.getJSONObject(i).getJSONArray("messages")
            file(c, id).writeText(m.toString())
        }
        saveIndex(c, list)
    }
}
