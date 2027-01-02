package com.marjan.assistant

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Marjan Link: Supabase Realtime se mobile aur PC ke darmiyan Marjan ko bhejna */
@SuppressLint("StaticFieldLeak")
object Handoff {
    private val main = Handler(Looper.getMainLooper())
    private val http by lazy { OkHttpClient.Builder().pingInterval(20, TimeUnit.SECONDS).build() }
    private lateinit var app: Context
    private var socket: WebSocket? = null
    private var joined = false
    private var ref = 0
    private var card: View? = null
    private var waiting = false
    private var outbox: JSONObject? = null

    private val topic get() = "realtime:" + Sync.channel(app)

    fun start(c: Context) {
        app = c.applicationContext
        if (socket != null || !Sync.linked(app)) return
        val url = "wss://${Sync.HOST}/realtime/v1/websocket?apikey=${Sync.KEY}&vsn=1.0.0"
        socket = http.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                main.post {
                    if (webSocket !== socket) return@post
                    send(topic, "phx_join", JSONObject().put("config", JSONObject().put("broadcast", JSONObject().put("self", false))))
                }
            }
            override fun onMessage(webSocket: WebSocket, text: String) { main.post { if (webSocket === socket) receive(text) } }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { main.post { lost(webSocket) } }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) { main.post { lost(webSocket) } }
        })
        main.removeCallbacks(beat)
        main.postDelayed(beat, 25000)
    }

    fun stop() {
        main.removeCallbacks(beat)
        socket?.cancel()
        socket = null
        joined = false
        hide()
    }

    private fun lost(old: WebSocket) {
        if (old !== socket) return
        socket = null
        joined = false
        main.postDelayed({ start(app) }, 5000)
    }

    private val beat = object : Runnable {
        override fun run() {
            send("phoenix", "heartbeat", JSONObject())
            main.postDelayed(this, 25000)
        }
    }

    private fun send(to: String, event: String, payload: JSONObject) {
        socket?.send(JSONObject().put("topic", to).put("event", event).put("payload", payload).put("ref", "${++ref}").toString())
    }

    private fun broadcast(data: JSONObject) {
        if (!joined) { outbox = data; start(app); return }
        send(topic, "broadcast", JSONObject().put("type", "broadcast").put("event", "handoff").put("payload", data))
    }

    private fun receive(text: String) {
        val o = runCatching { JSONObject(text) }.getOrNull() ?: return
        if (o.optString("topic") != topic) return
        when (o.optString("event")) {
            "phx_reply" -> if (!joined && o.optJSONObject("payload")?.optString("status") == "ok") {
                joined = true
                outbox?.let { outbox = null; broadcast(it) }
            }
            "broadcast" -> {
                val data = o.optJSONObject("payload")?.optJSONObject("payload") ?: return
                if (data.optString("to") != "mobile") return
                when (data.optString("t")) {
                    "request" -> ask()
                    "accept" -> if (waiting) { waiting = false; hide(); Marjan.leaveForPc() }
                    "decline" -> if (waiting) { waiting = false; hide(); Marjan.say("Theek hai Sir, main yahin hoon.") }
                }
            }
        }
    }

    /** "PC pe chali jao" */
    fun toPc(c: Context) {
        app = c.applicationContext
        if (!Sync.linked(app)) { Marjan.answer(null, "Sir, pehle Pari G wale hisse me \"PC se jodein\" karein."); return }
        start(app)
        waiting = true
        broadcast(JSONObject().put("t", "request").put("to", "pc"))
        Marjan.answer(null, "Holding steady, waiting for you Sir.")
        show("Holding steady, waiting for you", "PC par Accept dabayein Sir.", null)
        main.postDelayed({ if (waiting) { waiting = false; hide(); Marjan.say("Sir, PC se jawab nahi aaya. PC wala page khula hai?") } }, 30000)
    }

    private fun ask() {
        Marjan.say("${Marjan.userName} Sir, PC wali call yahan jaari rakhun?")
        show("Continue your PC call?", "Marjan will switch") { accepted ->
            hide()
            broadcast(JSONObject().put("t", if (accepted) "accept" else "decline").put("to", "pc"))
            if (accepted) resumeHere() else Marjan.cancelSession()
        }
        main.postDelayed({ if (!waiting) hide() }, 30000)
    }

    /** PC wali baat cheet aur kaam yahan le aao */
    private fun resumeHere() {
        Sync.pull(app) { data ->
            if (data != null) {
                val messages = data.getJSONArray("messages")
                for (i in maxOf(0, messages.length() - 10) until messages.length()) {
                    val m = messages.getJSONObject(i)
                    if (m.optString("device") == "pc") Marjan.fromPc(m.optString("who"), m.optString("body"))
                }
                val tasks = data.getJSONArray("tasks")
                val parse = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                val seen = app.getSharedPreferences("marjan_cloud", Context.MODE_PRIVATE)
                for (i in 0 until tasks.length()) {
                    val t = tasks.getJSONObject(i)
                    val due = runCatching { parse.parse(t.optString("due").take(19))!!.time }.getOrNull() ?: continue
                    val id = "pc" + t.optLong("id")
                    // sirf PC par bane kaam ka alarm; mobile wale pehle se lage hain
                    if (due > System.currentTimeMillis() && !t.isNull("due") && !seen.contains(id) && !Reminders.has(app, t.optString("body"))) {
                        Reminders.add(app, t.optString("body"), due)
                        seen.edit().putBoolean(id, true).apply()
                    }
                }
            }
            Marjan.continueHere()
        }
    }

    private fun hide() {
        card?.let { runCatching { (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(it) } }
        card = null
    }

    private fun show(title: String, sub: String, answer: ((Boolean) -> Unit)?) {
        hide()
        if (!Settings.canDrawOverlays(app)) return
        val dp = app.resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()
        fun label(text: String, size: Float, color: Int) = TextView(app).apply {
            this.text = text; textSize = size; setTextColor(color); gravity = Gravity.CENTER; setPadding(0, px(4), 0, px(4))
        }
        val box = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(22), px(18), px(22), px(16))
            background = GradientDrawable().apply { setColor(Color.parseColor("#F2041221")); cornerRadius = 22 * dp; setStroke(px(1), Color.parseColor("#3FB6FF")) }
            addView(label(title, 19f, Color.WHITE))
            addView(label(sub, 14f, Color.parseColor("#9FC4DD")))
        }
        if (answer != null) box.addView(LinearLayout(app).apply {
            gravity = Gravity.CENTER
            addView(Button(app).apply { text = "Decline"; setOnClickListener { answer(false) } })
            addView(Button(app).apply { text = "Accept"; setOnClickListener { answer(true) } })
        })
        else box.addView(Button(app).apply { text = "Rehne do"; setOnClickListener { waiting = false; hide() } })
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        runCatching {
            (app.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(box, WindowManager.LayoutParams(
                px(300), WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT))
            card = box
        }
    }
}
