package com.marjan.assistant

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONObject

/** Playlist: phone ki gaane wali files app ke andar bajti hain; YouTube wale naam search khulte hain */
object Music {
    private const val KEY = "songs"
    private var player: MediaPlayer? = null
    private var current = -1

    fun songs(c: Context) = Persona.list(c, KEY)

    fun addFile(c: Context, uri: Uri) {
        c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val name = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Gaana"
        Persona.add(c, KEY, JSONObject().put("name", name.substringBeforeLast('.')).put("uri", uri.toString()))
    }

    fun find(c: Context, spoken: String): Int {
        fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        val q = norm(spoken)
        if (q.length < 3) return -1
        return songs(c).indexOfFirst {
            val n = norm(it.getString("name"))
            n.length >= 3 && (n.contains(q) || q.contains(n))
        }
    }

    /** pehla local gaana, `from` se aage (gol chakkar) */
    fun nextLocal(c: Context, from: Int): Int {
        val list = songs(c)
        return list.indices.map { (from + it).mod(list.size) }.firstOrNull { list[it].has("uri") } ?: -1
    }

    fun play(c: Context, index: Int): Boolean {
        val uri = songs(c).getOrNull(index)?.optString("uri").orEmpty()
        if (uri.isEmpty()) return false
        stop()
        return try {
            val app = c.applicationContext
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                setDataSource(app, Uri.parse(uri))
                setOnCompletionListener {
                    val next = nextLocal(app, index + 1)
                    if (next >= 0) play(app, next)
                }
                prepare()
                start()
            }
            current = index
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun next(c: Context) = nextLocal(c, current + 1).let { it >= 0 && play(c, it) }
    fun pause() { runCatching { player?.takeIf { it.isPlaying }?.pause() } }
    fun resume() = player?.let { runCatching { it.start() }.isSuccess } ?: false
    fun stop() {
        runCatching { player?.release() }
        player = null
    }

    fun playing(c: Context): String =
        if (runCatching { player?.isPlaying == true }.getOrDefault(false)) songs(c).getOrNull(current)?.optString("name").orEmpty() else ""
}
