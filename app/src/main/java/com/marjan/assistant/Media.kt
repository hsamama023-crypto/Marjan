package com.marjan.assistant

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Awaaz ki raftar, aur Gemini se tasveer / voice note samajhna */
object Media {
    fun speed(c: Context) = c.getSharedPreferences("marjan", Context.MODE_PRIVATE).getFloat("speed", 1f)

    fun setSpeed(c: Context, v: Float) =
        c.getSharedPreferences("marjan", Context.MODE_PRIVATE).edit().putFloat("speed", v.coerceIn(0.7f, 1.5f)).apply()

    fun applySpeed(c: Context, player: MediaPlayer) {
        if (Build.VERSION.SDK_INT >= 23) runCatching { player.playbackParams = PlaybackParams().setSpeed(speed(c)) }
    }

    /** background thread par chalayein */
    fun ask(key: String, bytes: ByteArray, mime: String, prompt: String): String? {
        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(JSONObject().put("inline_data", JSONObject().put("mime_type", mime)
                .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))))
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts))).toString()
        for (model in listOf("gemini-3.5-flash-lite", "gemini-2.5-flash-lite")) {
            val c = URL("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent").openConnection() as HttpURLConnection
            try {
                c.connectTimeout = 10000
                c.readTimeout = 60000
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("x-goog-api-key", key)
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(body.toByteArray()) }
                if (c.responseCode != 200) continue
                val answer = JSONObject(c.inputStream.bufferedReader().readText()).optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts") ?: continue
                val out = StringBuilder()
                for (i in 0 until answer.length()) out.append(answer.getJSONObject(i).optString("text"))
                if (out.isNotBlank()) return out.toString().trim()
            } catch (_: Exception) {
            } finally {
                c.disconnect()
            }
        }
        return null
    }
}
