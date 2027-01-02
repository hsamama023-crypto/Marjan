package com.marjan.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.Executors

/**
 * "Laptop me move karo": phone usi Wi-Fi par chhota sa web server chalata hai.
 * Laptop browser me OTP daal kar judta hai. Keys aur AI phone par hi rehte hain.
 */
object Laptop {
    private const val PORT = 8765
    private const val OTP_LIFE = 5 * 60_000L
    private const val IDLE = 30 * 60_000L
    private val random = SecureRandom()
    private val main = Handler(Looper.getMainLooper())
    private val workers = Executors.newFixedThreadPool(4)
    private var server: ServerSocket? = null
    private var otp = ""
    private var otpUntil = 0L
    private var tries = 0
    private var token = ""
    private var seen = 0L
    private val log = ArrayList<JSONObject>()
    private var next = 1

    /** true = jawab laptop par ja rahe hain, phone chup rahe */
    @Volatile var remote = false

    fun connected() = token.isNotEmpty() && System.currentTimeMillis() - seen < 20_000

    fun command(c: Context, said: String, t: String): Boolean {
        if (!listOf("laptop", "لیپ ٹاپ", "لیپٹاپ").any { t.contains(it) }) return false
        val words = t.split(" ")
        if (words.any { it in listOf("band", "bnd", "hatao", "wapas", "بند", "واپس", "ہٹاؤ") }) {
            stop()
            Marjan.answer(said, "ٹھیک ہے، اب میں صرف فون پر ہوں۔")
            return true
        }
        if (words.any { it in listOf("move", "shift", "connect", "transfer", "jao", "chalo", "bhejo", "موو", "مووو", "شفٹ", "کنیکٹ", "ٹرانسفر", "جاؤ", "چلو", "چلی", "لے") }) {
            start(c)
            return true
        }
        return false
    }

    /** server chalata hai aur naya OTP batata hai */
    fun start(c: Context) {
        val app = c.applicationContext
        val ip = address()
        if (ip == null) { Marjan.answer(null, "پہلے فون کو اسی Wi-Fi سے جوڑیں جس پر لیپ ٹاپ ہے۔"); return }
        synchronized(this) {
            if (server == null && !open(app)) {
                Marjan.answer(null, "لیپ ٹاپ والا کنکشن شروع نہیں ہو سکا۔")
                return
            }
            otp = (100000 + random.nextInt(900000)).toString()
            otpUntil = System.currentTimeMillis() + OTP_LIFE
            tries = 0
            token = ""
            seen = System.currentTimeMillis()
            log.clear()
        }
        val where = "http://$ip:$PORT"
        notify(app, "Laptop OTP: $otp", "Laptop browser me kholein: $where")
        // OTP sirf phone par; AI ko nahi jata
        Marjan.speak("لیپ ٹاپ کے براؤزر میں کھولیں $where اور یہ کوڈ ڈالیں: ${otp.toList().joinToString(" ")}", "note")
    }

    fun stop() {
        synchronized(this) {
            token = ""
            otp = ""
            log.clear()
            runCatching { server?.close() }
            server = null
        }
        remote = false
    }

    /** phone ki har baat yahan aati hai taake laptop par bhi dikhe */
    @Synchronized
    fun push(c: Context, who: String, text: String) {
        if (token.isEmpty() || who == "note" || Chats.current(c).optBoolean("secret")) return
        log.add(JSONObject().put("n", next++).put("w", who).put("t", text))
        while (log.size > 60) log.removeAt(0)
    }

    private fun address(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && (it.name.startsWith("wlan") || it.name.startsWith("ap") || it.name.startsWith("swlan") || it.name.startsWith("eth")) }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
    }.getOrNull()

    private fun open(c: Context): Boolean {
        val socket = runCatching { ServerSocket(PORT) }.getOrNull() ?: return false
        server = socket
        Thread {
            socket.soTimeout = 60_000
            while (!socket.isClosed) {
                val client = try { socket.accept() }
                catch (_: java.net.SocketTimeoutException) {
                    if (System.currentTimeMillis() - seen > IDLE) stop()
                    continue
                } catch (_: Exception) { break }
                workers.execute { runCatching { serve(c, client) }; runCatching { client.close() } }
            }
        }.start()
        return true
    }

    private fun line(input: InputStream): String {
        val out = StringBuilder()
        while (out.length < 2000) {
            val b = input.read()
            if (b < 0 || b == '\n'.code) break
            if (b != '\r'.code) out.append(b.toChar())
        }
        return out.toString()
    }

    private fun serve(c: Context, client: Socket) {
        // sirf ghar / hotspot ke andar wale pate
        if (!client.inetAddress.isSiteLocalAddress) return
        client.soTimeout = 5000
        val input = client.getInputStream().buffered()
        val first = line(input).split(" ")
        if (first.size < 2) return
        val method = first[0]
        val path = first[1]
        var length = 0
        var key = ""
        var host = ""
        for (i in 0 until 50) {
            val header = line(input)
            if (header.isEmpty()) break
            val value = header.substringAfter(':').trim()
            when (header.substringBefore(':').lowercase()) {
                "content-length" -> length = value.toIntOrNull() ?: 0
                "x-token" -> key = value
                "host" -> host = value
            }
        }
        // doosri website ka naam badal kar andar aana (DNS rebinding) band
        if (host.isNotEmpty() && !Regex("^[0-9.]+(:[0-9]+)?$").matches(host)) return reply(client, 403, "{}")
        if (length !in 0..4000) return reply(client, 413, "{}")
        val bytes = ByteArray(length)
        var read = 0
        while (read < length) {
            val n = input.read(bytes, read, length - read)
            if (n < 0) break
            read += n
        }
        val body = runCatching { JSONObject(String(bytes, 0, read, Charsets.UTF_8)) }.getOrDefault(JSONObject())

        if (method == "GET" && (path == "/" || path == "/fx.js")) {
            val page = path == "/"
            val asset = c.assets.open(if (page) "laptop.html" else "js/fx.js").use { it.readBytes() }
            return send(client, 200, if (page) "text/html; charset=utf-8" else "text/javascript; charset=utf-8", asset)
        }
        if (method == "POST" && path == "/pair") return pair(c, client, body.optString("otp"))
        val ok = synchronized(this) { token.isNotEmpty() && key == token }
        if (!ok) return reply(client, 401, "{}")
        seen = System.currentTimeMillis()
        when {
            method == "GET" && path.startsWith("/chat") -> {
                val since = path.substringAfter("since=", "0").toIntOrNull() ?: 0
                val list = synchronized(this) { log.filter { it.getInt("n") > since } }
                reply(client, 200, JSONObject().put("messages", JSONArray(list)).put("state", Marjan.state).toString())
            }
            method == "POST" && path == "/send" -> {
                val text = body.optString("text").trim().take(1000)
                if (text.isNotEmpty()) main.post { remote = true; Marjan.handle(text) }
                reply(client, 200, "{}")
            }
            method == "POST" && path == "/bye" -> {
                reply(client, 200, "{}")
                stop()
            }
            else -> reply(client, 404, "{}")
        }
    }

    private fun pair(c: Context, client: Socket, given: String) {
        val answer = synchronized(this) {
            if (otp.isEmpty() || System.currentTimeMillis() > otpUntil) null
            else if (given != otp) {
                if (++tries >= 5) otp = "" // 5 ghalat koshish par OTP khatam
                null
            } else {
                otp = "" // ek hi bar chalta hai
                token = ByteArray(24).also { random.nextBytes(it) }.joinToString("") { "%02x".format(it) }
                seen = System.currentTimeMillis()
                token
            }
        }
        if (answer == null) return reply(client, 401, "{}")
        main.post {
            Marjan.cancelSession()
            remote = true
            // pichli thori baat cheet laptop par le jao ("note" aur secret chat nahi)
            Marjan.history.takeLast(20).forEach { push(c, it.first, it.second) }
            notify(c, "Marjan laptop par hai", "Wapas lane ke liye \"laptop band karo\" kahein")
        }
        reply(client, 200, JSONObject().put("token", answer).toString())
    }

    private fun reply(client: Socket, code: Int, json: String) = send(client, code, "application/json; charset=utf-8", json.toByteArray())

    private fun send(client: Socket, code: Int, type: String, data: ByteArray) {
        val head = "HTTP/1.1 $code OK\r\nContent-Type: $type\r\nContent-Length: ${data.size}\r\n" +
            "Cache-Control: no-store\r\nX-Frame-Options: DENY\r\nConnection: close\r\n\r\n"
        client.getOutputStream().apply { write(head.toByteArray()); write(data); flush() }
    }

    private fun notify(c: Context, title: String, text: String) {
        val manager = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("laptop", "Laptop", NotificationManager.IMPORTANCE_HIGH))
            Notification.Builder(c, "laptop")
        } else @Suppress("DEPRECATION") Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH)
        runCatching {
            manager.notify(8765, builder.setContentTitle(title).setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setSmallIcon(android.R.drawable.ic_popup_sync).setAutoCancel(true).build())
        }
    }
}
