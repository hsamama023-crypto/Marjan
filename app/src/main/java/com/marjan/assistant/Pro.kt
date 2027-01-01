package com.marjan.assistant

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.WindowManager
import androidx.core.content.FileProvider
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
                "data" -> data(action, args)
                "daily" -> daily(action, args)
                "kaam" -> kaam(action, args)
                "music" -> music(action, args)
                "maze" -> maze(action, args)
                "extra" -> extra(action, args)
                "pin" -> pin(action, args)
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

    private fun data(action: String, a: JSONObject): Any? {
        val key = a.getString("key")
        if (key !in listOf("notes", "money", "shop", "habits", "songs", "sos")) return null
        return when (action) {
            "list" -> JSONArray(Persona.list(act, key))
            "add" -> Persona.add(act, key, a.getJSONObject("item"))
            "del" -> Persona.save(act, key, Persona.list(act, key).filter { it.optLong("at") != a.getLong("at") })
            "set" -> a.getJSONArray("items").let { items -> Persona.save(act, key, List(items.length()) { items.getJSONObject(it) }) }
            else -> null
        }
    }

    private fun daily(action: String, a: JSONObject): Any? = when (action) {
        "list" -> JSONArray(Daily.all(act))
        "add" -> Daily.add(act, a.getString("type"), a.getString("text"), a.getInt("h"), a.getInt("m"), a.optInt("month"), a.optInt("day"))
        "remove" -> Daily.remove(act, a.getInt("id"))
        else -> null
    }

    private fun kaam(action: String, a: JSONObject): Any? = when (action) {
        "cache" -> Persona.prefs(act).edit().putString("weather", a.getString("weather")).putString("namaz", a.getString("namaz")).apply()
        "lock" -> Persona.prefs(act).getBoolean("lock", false)
        "setLock" -> {
            val on = a.getBoolean("on")
            val secure = (act.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isKeyguardSecure
            if (on && !secure) false
            else {
                act.unlocked = true
                Persona.prefs(act).edit().putBoolean("lock", on).apply()
                true
            }
        }
        else -> null
    }

    private fun music(action: String, a: JSONObject): Any? = when (action) {
        "list" -> JSONObject().put("playing", Music.playing(act)).put("songs", JSONArray(Music.songs(act)))
        "add" -> act.pick(arrayOf("audio/*")) { uri ->
            runCatching { Music.addFile(act, uri) }
            act.js("Maze.playlist()")
        }
        "play" -> a.getInt("i").let { i ->
            val song = Music.songs(act).getOrNull(i)
            when {
                song == null -> false
                song.has("uri") -> Music.play(act, i)
                else -> { Marjan.openSong(song.getString("name") + " chalao", song.getString("name")); true }
            }
        }
        "stop" -> Music.stop()
        else -> null
    }

    private fun picture(uri: Uri) =
        runCatching { "data:image/jpeg;base64," + Base64.encodeToString(jpeg(act, uri, 1280), Base64.NO_WRAP) }.getOrNull()

    private fun maze(action: String, a: JSONObject): Any? = when (action) {
        "gallery" -> act.pick(arrayOf("image/*")) { uri -> picture(uri)?.let { act.js("Maze.selfie('$it')") } }
        "camera" -> act.shoot { uri -> picture(uri)?.let { act.js("Maze.selfie('$it')") } }
        "marjan" -> "data:image/webp;base64," + Base64.encodeToString(act.assets.open("bitmoji/mj.webp").use { it.readBytes() }, Base64.NO_WRAP)
        "shareImage" -> {
            val file = File(File(act.cacheDir, "share").apply { mkdirs() }, "marjan.jpg")
            file.writeBytes(Base64.decode(a.getString("data").substringAfter(','), Base64.DEFAULT))
            val uri = FileProvider.getUriForFile(act, act.packageName + ".files", file)
            val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            act.startActivity(Intent.createChooser(send, "Selfie"))
        }
        else -> null
    }

    private fun extra(action: String, a: JSONObject): Any? = when (action) {
        "backup" -> act.create("marjan-backup.json") { uri ->
            val ok = runCatching {
                act.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(Backup.make(act).toByteArray()) }
            }.isSuccess
            act.toast(if (ok) "Backup save ho gaya" else "Backup save nahi hua")
        }
        "restore" -> act.pick(arrayOf("*/*")) { uri ->
            val ok = runCatching {
                Backup.restore(act, act.contentResolver.openInputStream(uri)!!.use { it.bufferedReader().readText() })
            }.isSuccess
            if (ok) { reload(); act.js("app.lists()") }
            act.toast(if (ok) "Backup wapas aa gaya" else "Ye Marjan ki backup file nahi ya kharab hai")
        }
        "photo" -> {
            val question = a.optString("q").ifBlank { "Is tasveer me kya hai?" }
            val send: (Uri) -> Unit = { uri ->
                val key = Marjan.geminiKey
                if (key.isEmpty()) Marjan.say("پہلے Settings میں Gemini key ڈالیں۔")
                else Marjan.external("📷 $question", "تصویر کا جواب نہیں ملا۔ نیٹ اور key دیکھیں۔") {
                    Media.ask(key, jpeg(act, uri, 1280), "image/jpeg",
                        "Tum Marjan ho. Is tasveer ko dekh kar Urdu me mukhtasar jawab do. Sawal: $question")
                }
            }
            if (a.getString("from") == "camera") act.shoot(send) else act.pick(arrayOf("image/*"), send)
        }
        "report" -> {
            val app = act.applicationContext
            Thread {
                Kaam.refresh(app)
                act.runOnUiThread { Marjan.say(Kaam.report(app)) }
            }.start()
        }
        "sos" -> Sos.send(act) { text -> act.js("Extra.sos(" + JSONObject.quote(text) + ")") }
        "focus" -> a.getInt("min").let { min ->
            Reminders.add(act, "شاباش! $min منٹ کی پڑھائی مکمل ہو گئی 🌟", System.currentTimeMillis() + min * 60000L)
        }
        "unfocus" -> Reminders.cancel(act, a.getInt("id"))
        else -> null
    }

    private fun pin(action: String, a: JSONObject): Any? = when (action) {
        "has" -> Pin.has(act)
        "set" -> Pin.set(act, a.getString("pin"))
        "check" -> Pin.check(act, a.getString("pin"))
        "forgot" -> act.confirmOwner { ok ->
            if (ok) {
                Pin.set(act, "")
                act.js("Lock.reset()")
            } else act.js("Lock.reset(" + JSONObject.quote("Phone ka screen lock confirm nahi hua. Phone me lock laga hona chahiye.") + ")")
        }
        else -> null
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
