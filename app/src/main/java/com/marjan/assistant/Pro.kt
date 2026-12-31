package com.marjan.assistant

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.WindowManager
import android.webkit.JavascriptInterface
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.FutureTask

/** Naye features ka ek hi darwaza: JS -> Pro.call("chat.list", "{}") */
class Pro(private val act: MainActivity) {

    @JavascriptInterface
    fun call(name: String, json: String): String {
        val task = FutureTask {
            val args = JSONObject(json)
            val group = name.substringBefore('.')
            val action = name.substringAfter('.')
            when (group) {
                "chat" -> chat(action, args)
                "look" -> look(action)
                "voice" -> voice(action, args)
                "persona" -> persona(action, args)
                else -> null
            }
        }
        act.runOnUiThread(task)
        val result = runCatching { task.get() }.getOrNull()
        return when (result) {
            null, Unit -> "null"
            is JSONObject, is JSONArray, is Boolean, is Number -> result.toString()
            else -> JSONObject.quote(result.toString())
        }
    }

    private fun reload() {
        Marjan.reload()
        act.js("Chat.reload()")
    }

    private fun chat(action: String, a: JSONObject): Any? {
        val c = act
        return when (action) {
            "list" -> JSONObject().put("current", Chats.current(c).getString("id")).put("chats", JSONArray(Chats.index(c)))
            "messages" -> JSONArray(Chats.messages(c, Chats.current(c).getString("id")).takeLast(60))
            "new" -> { Chats.create(c, a.optString("name"), a.optBoolean("secret"), a.optBoolean("group")); reload() }
            "open" -> { Chats.open(c, a.getString("id")); reload() }
            "delete" -> { Chats.delete(c, a.getString("id")); reload() }
            "rename" -> Chats.rename(c, a.getString("id"), a.getString("name"))
            "pin" -> Chats.pin(c, a.getString("who"), a.getString("text"))
            "pinned" -> Chats.pinned(c)
            "search" -> Chats.search(c, a.optString("q"))
            "share" -> {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, a.getString("text"))
                val wa = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { act.packageManager.getLaunchIntentForPackage(it) != null }
                act.startActivity(if (wa != null) send.setPackage(wa) else Intent.createChooser(send, "Share"))
            }
            else -> null
        }
    }

    private fun voice(action: String, a: JSONObject): Any? = when (action) {
        "speed" -> Media.speed(act).toDouble()
        "setSpeed" -> Media.setSpeed(act, a.getDouble("v").toFloat())
        "call" -> {
            val on = a.getBoolean("on")
            if (on) act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            Marjan.call(on)
        }
        "note" -> act.pick(arrayOf("audio/*")) { act.voiceNote(it) }
        else -> null
    }

    private fun persona(action: String, a: JSONObject): Any? {
        val c = act
        val key = a.optString("key")
        return when (action) {
            "info" -> JSONObject().put("name", Persona.aiName(c)).put("style", Persona.style(c)).put("mood", Persona.mood(c))
                .put("emoji", Persona.emoji(c)).put("angry", Persona.angry(c)).put("wall", Persona.prefs(c).getString("wall", "#3a2366"))
            "set" -> {
                if (key == "emoji") Persona.prefs(c).edit().putBoolean(key, a.getBoolean("value")).apply()
                else if (key in listOf("mood", "style", "ainame", "wall")) Persona.prefs(c).edit().putString(key, a.getString("value")).apply()
                null
            }
            "list" -> JSONArray(Persona.list(c, key))
            "add" -> Persona.add(c, key, JSONObject().put("text", a.getString("text")))
            "del" -> Persona.save(c, key, Persona.list(c, key).filter { it.optLong("at") != a.getLong("at") })
            "midnight" -> {
                val old = Daily.all(c).filter { it.getString("type") == "dua" }
                if (old.isEmpty()) Daily.add(c, "dua", "رَبِّ زِدْنِي عِلْمًا۔ نئے دن کی دعا: اللہ آج کا دن خیر و برکت والا بنائے۔ آمین", 0, 0)
                else old.forEach { Daily.remove(c, it.getInt("id")) }
                old.isEmpty()
            }
            else -> null
        }
    }

    private val wallpaper get() = File(act.filesDir, "wallpaper.jpg")

    private fun look(action: String): Any? = when (action) {
        "pick" -> act.pick(arrayOf("image/*")) { uri ->
            runCatching { wallpaper.writeBytes(jpeg(act, uri, 1280)) }
            act.js("Look.wallpaper()")
        }
        "wallpaper" -> if (wallpaper.exists()) "data:image/jpeg;base64," + Base64.encodeToString(wallpaper.readBytes(), Base64.NO_WRAP) else ""
        "remove" -> wallpaper.delete()
        else -> null
    }

    companion object {
        /** tasveer chhoti karke JPEG banata hai */
        fun jpeg(c: android.content.Context, uri: Uri, max: Int): ByteArray {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > max) sample *= 2
            val image = c.contentResolver.openInputStream(uri)!!.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }!!
            return ByteArrayOutputStream().also { image.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
        }
    }
}
