package com.marjan.assistant

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import androidx.core.app.NotificationManagerCompat
import java.util.Calendar
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telephony.SmsManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.AlphaAnimation
import android.view.animation.Animation
import android.view.animation.ScaleAnimation
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

// ===================== SAMAJHNE WALA HISSA =====================

data class Cmd(val type: String, val name: String = "", val text: String = "", val channel: String = "")

object Parser {
    fun clean(s: String): String = s.lowercase()
        .replace(Regex("[۔؟،!?,\"]|\\.(?=\\s|$)"), " ")
        .replace(Regex("\\s+"), " ").trim()

    private fun has(t: String, vararg words: String) = words.any { " $t ".contains(" $it ") }

    private val wake = listOf("marjan", "marjaan", "mar jaan", "mar jan", "مرجان", "مر جان", "مارجان", "مرجاں")

    /** Wake word mile to us ke baad wali baat, warna null */
    fun afterWake(s: String): String? {
        val t = " ${clean(s)} "
        for (w in wake) {
            val i = t.indexOf(" $w ")
            if (i >= 0) return t.substring(i + w.length + 2).trim()
        }
        return null
    }

    fun isStop(s: String): Boolean = clean(s) in listOf(
        "stop", "bas", "bus", "band karo", "band kro", "chup", "khamosh", "cancel", "rehne do", "band ho jao", "khuda hafiz", "allah hafiz",
        "بس", "بند کرو", "چپ", "خاموش", "کینسل", "رہنے دو", "بند ہو جاؤ", "خدا حافظ", "اللہ حافظ", "رک جاؤ", "ruk jao")

    /** bola ya likha hua phone number: "+92 300 1234567" */
    fun number(s: String): String? {
        val t = s.map { c -> if (c in '۰'..'۹') '0' + (c - '۰') else if (c in '٠'..'٩') '0' + (c - '٠') else c }.joinToString("")
        for (m in Regex("\\+?[0-9][0-9 ()-]{8,}[0-9]").findAll(t)) {
            val n = m.value.filter { it.isDigit() || it == '+' }
            if (n.count { it.isDigit() } in 10..15) return n
        }
        return null
    }

    /** "ye Ali ka number hai ..." se naam */
    fun numberName(s: String): String = Regex("(?:^| )(?:(?:ye|yeh|یہ) )?(.+?) (?:ka|کا) (?:number|nambar|نمبر)(?= |$)")
        .find(clean(s))?.groupValues?.get(1)?.replace(Regex("^(?:ye|yeh|یہ) "), "")?.trim().orEmpty()

    fun isPronoun(name: String) = name.split(" ").last() in listOf("is", "iss", "us", "uss", "isko", "usko", "isay", "usay", "ise", "use",
        "اس", "اسے", "انہیں", "ان", "unko", "inko")

    /** naam ka koi ek hissa bhi milta ho */
    fun partialMatch(query: String, name: String): Boolean {
        val q = clean(query).split(" ").filter { it.length > 1 }
        val words = clean(name).split(" ")
        val keys = words.map { skeleton(it) }
        return q.any { w -> words.any { it.startsWith(w) } || skeleton(w).let { k -> k.length > 1 && k in keys } }
    }

    fun channelOf(s: String): String {
        val t = clean(s)
        return when {
            has(t, "sms", "s m s", "ایس ایم ایس") -> "sms"
            t.contains("whatsapp") || t.contains("whats app") || t.contains("watsapp") || t.contains("واٹس") -> "whatsapp"
            else -> ""
        }
    }

    fun yesNo(s: String): Boolean? {
        val t = clean(s)
        if (has(t, "nahi", "nahin", "no", "mat", "نہیں", "مت", "cancel", "کینسل")) return false
        if (has(t, "haan", "han", "ha", "yes", "ji", "jee", "g", "theek", "bhej", "ok", "ہاں", "جی", "ٹھیک", "بھیج", "بھیجو", "کر دو")) return true
        return null
    }

    fun ordinal(s: String): Int {
        val t = clean(s)
        val all = listOf(
            listOf("1", "one", "ek", "pehla", "pehle", "pehli", "first", "ایک", "پہلا", "پہلے", "پہلی"),
            listOf("2", "two", "do number", "dusra", "doosra", "dosra", "dusre", "second", "دو نمبر", "دوسرا", "دوسرے", "دوسری"),
            listOf("3", "three", "teen", "tisra", "teesra", "third", "تین", "تیسرا", "تیسرے"),
            listOf("4", "four", "char", "chotha", "fourth", "چار", "چوتھا"),
            listOf("5", "five", "panch", "paanch", "fifth", "پانچ", "پانچواں"))
        return all.indexOfFirst { list -> list.any { " $t ".contains(" $it ") } }
    }

    private const val MSG = "message|msg|messege|massage|whatsapp|whats app|watsapp|sms|میسج|میسیج|مسیج|پیغام|واٹس ایپ|واٹس اپ|واٹساپ|ایس ایم ایس"
    private const val VERB = "bhejo|bhej do|bhej dein|karo|kro|kar do|kardo|likho|send karo|send kro|بھیجو|بھیج دو|بھیج دیں|کرو|کر دو|کردو|لکھو"

    private fun digits(s: String): String {
        var t = s.map { c -> if (c in '۰'..'۹') '0' + (c - '۰') else c }.joinToString("")
        val words = mapOf("ek" to 1, "do" to 2, "teen" to 3, "char" to 4, "chaar" to 4, "panch" to 5, "paanch" to 5, "chay" to 6, "che" to 6,
            "saat" to 7, "aath" to 8, "nau" to 9, "das" to 10, "gyarah" to 11, "barah" to 12,
            "ایک" to 1, "دو" to 2, "تین" to 3, "چار" to 4, "پانچ" to 5, "چھ" to 6, "سات" to 7, "آٹھ" to 8, "نو" to 9, "دس" to 10, "گیارہ" to 11, "بارہ" to 12)
        // sirf waqt wale lafz se pehle, taake "kar do" number na bane
        for ((w, n) in words) t = t.replace(Regex("(?<=^| )$w(?= (?:$UNIT)(?: |$))"), "$n")
        return t
    }

    private const val UNIT = "baje|bajay|بجے|minute|minat|min|منٹ|ghante|ghanta|گھنٹے|گھنٹہ|second|seconds|سیکنڈ"
    private const val REL = "(\\d+) (minute|minutes|minat|min|منٹ|ghante|ghanta|گھنٹے|گھنٹہ|second|seconds|سیکنڈ)"
    private const val CLOCK = "(?:(saadhe|sadhay|ساڑھے) )?(\\d{1,2})(?:[: ](\\d{2}))? (?:baje|bajay|بجے)"

    fun duration(s: String): Int? {
        val m = Regex(REL).find(digits(clean(s))) ?: return null
        val n = m.groupValues[1].toIntOrNull() ?: return null
        val u = m.groupValues[2]
        return when {
            u.startsWith("g") || u.startsWith("گ") -> n * 3600
            u.startsWith("s") || u.startsWith("س") -> n
            else -> n * 60
        }
    }

    /** "subah 7 baje", "10 minute baad" -> waqt (millis) */
    fun whenAt(s: String, now: Long = System.currentTimeMillis()): Long? {
        val t = digits(clean(s))
        val m = Regex(CLOCK).find(t) ?: return duration(t)?.let { now + it * 1000L }
        var hour = m.groupValues[2].toInt()
        val minute = if (m.groupValues[1].isNotEmpty()) 30 else m.groupValues[3].toIntOrNull() ?: 0
        if (hour > 23 || minute > 59) return null
        val am = has(t, "subah", "subha", "صبح")
        val pm = has(t, "sham", "shaam", "raat", "dopahar", "شام", "رات", "دوپہر")
        if (pm && hour < 12 && !(has(t, "raat", "رات") && hour < 4)) hour += 12
        if (has(t, "raat", "رات") && hour == 12) hour = 0
        if (am && hour == 12) hour = 0
        val c = java.util.Calendar.getInstance()
        c.timeInMillis = now
        c.set(java.util.Calendar.HOUR_OF_DAY, hour)
        c.set(java.util.Calendar.MINUTE, minute)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        val tomorrow = has(t, "kal", "کل")
        if (tomorrow) c.add(java.util.Calendar.DAY_OF_MONTH, 1)
        // subah/sham na bola ho to agla aane wala waqt
        while (c.timeInMillis <= now) {
            c.add(java.util.Calendar.HOUR_OF_DAY, if (!am && !pm && hour <= 12) 12 else 24)
        }
        return c.timeInMillis
    }

    private fun reminderText(t: String): String = digits(t)
        .replace(Regex("$CLOCK|$REL"), " ")
        .replace(Regex("(?<=^| )(?:mujhe|مجھے|yaad dilana|yaad dila dena|yaad dila do|yaad karana|yaad karwana|یاد دلانا|یاد دلا دینا|یاد دلا دو|یاد کرانا|یاد کروانا|subah|subha|صبح|sham|shaam|شام|raat|رات|dopahar|دوپہر|kal|کل|aaj|آج|ko|کو|baad|بعد|me|mein|میں)(?= |$)"), " ")
        .replace(Regex("\\s+"), " ").trim()

    /** Phone ke kaam: alarm, torch, volume, maps, apps... */
    private fun device(t: String): Cmd? {
        Regex("^(.+?) (?:ko|کو) (?:(?:whatsapp|whats app|واٹس ایپ|واٹس اپ|واٹساپ)(?: (?:pe|par|پر|پہ))? )?(video |ویڈیو )(?:call|کال)(?: |$)").find(t)?.let {
            return Cmd("wacall", it.groupValues[1], channel = "video")
        }
        Regex("^(.+?) (?:ko|کو) (?:whatsapp|whats app|واٹس ایپ|واٹس اپ|واٹساپ)(?: (?:pe|par|پر|پہ))? (?:call|کال)(?: |$)").find(t)?.let {
            return Cmd("wacall", it.groupValues[1], channel = "voice")
        }
        if (Regex("^.+? (?:ko|کو) (?:message|msg|sms|whatsapp|میسج|واٹس ایپ|ایس ایم ایس)").containsMatchIn(t)) return null
        if (has(t, "yaad dilana", "yaad dila dena", "yaad dila do", "yaad karana", "yaad karwana", "یاد دلانا", "یاد دلا دینا", "یاد دلا دو", "یاد کرانا", "یاد کروانا") && whenAt(t) != null)
            return Cmd("reminder", text = reminderText(t), channel = t)
        if (has(t, "timer", "ٹائمر")) return Cmd("timer", channel = t)
        if (has(t, "alarm", "الارم", "jagana", "jaga dena", "jaga do", "جگانا", "جگا دینا", "جگا دو")) return Cmd("alarm", channel = t)
        if (has(t, "torch", "flash", "flashlight", "ٹارچ", "فلیش"))
            return Cmd("torch", text = if (has(t, "band", "off", "bujha", "bujhao", "بند", "آف", "بجھا", "بجھاؤ")) "off" else "on")
        if (has(t, "volume", "awaaz", "awaz", "والیوم", "آواز")) {
            val v = when {
                has(t, "full", "فل", "poori", "پوری") -> "full"
                has(t, "band", "mute", "بند") -> "mute"
                has(t, "barhao", "barha", "tez", "zyada", "oonchi", "up", "بڑھاؤ", "بڑھا", "تیز", "زیادہ", "اونچی") -> "up"
                has(t, "kam", "ahista", "halki", "down", "کم", "آہستہ", "ہلکی") -> "down"
                else -> ""
            }
            if (v.isNotEmpty()) return Cmd("volume", text = v)
        }
        if (has(t, "notification", "notifications", "نوٹیفکیشن", "نوٹیفیکیشن") ||
            (has(t, "messages", "message", "msg", "میسج", "میسجز", "پیغامات") && has(t, "sunao", "parho", "padho", "batao", "سناؤ", "پڑھو", "بتاؤ"))) return Cmd("notes")
        Regex("^(.+?) (?:ka|کا) (?:rasta|raasta|راستہ|راستا)(?: |$)").find(t)?.let {
            return Cmd("maps", text = it.groupValues[1].replace(Regex("^(?:mujhe|مجھے) "), ""))
        }
        if (has(t, "mera ghar", "ghar ka pata", "میرا گھر", "گھر کا پتہ") && has(t, "hai", "ہے") && !has(t, "kahan", "کہاں", "kya", "کیا"))
            return Cmd("home", text = t.replace(Regex("(?<=^| )(?:mera ghar|ghar ka pata|میرا گھر|گھر کا پتہ|yaad rakho|یاد رکھو|hai|ہے|ke|کہ)(?= |$)"), " ").replace(Regex("\\s+"), " ").trim())
        return null
    }

    fun parse(raw: String): Cmd {
        val t = clean(raw)
        device(t)?.let { return it }

        // Message: "Ali ko whatsapp karo main aa raha hu"
        Regex("^(.+?) (?:ko|کو) (?:(?:ek|ایک) )?(?:$MSG)(?=\\s|$)(.*)$").find(t)?.let { m ->
            var body = m.groupValues[2].trim()
            body = body.replace(Regex("^(?:(?:pe|par|پر|پہ) )?(?:(?:$MSG)(?=\\s|$) ?)?(?:(?:$VERB)(?=\\s|$))? ?(?:(?:ke|ki|کہ|کے) )?"), "").trim()
            return Cmd("msg", m.groupValues[1].trim(), body, channelOf(t))
        }

        // Call: "Ammi ko call karo"
        Regex("^(.+?) (?:ko|کو) (?:call|phone|fone|کال|فون)(?=\\s|$)").find(t)?.let {
            return Cmd("call", it.groupValues[1].trim())
        }
        Regex("^(?:call|کال) (?:karo |کرو )?(.+)$").find(t)?.let {
            val n = it.groupValues[1].trim()
            if (n !in listOf("karo", "کرو", "lagao", "لگاؤ")) return Cmd("call", n)
        }

        Regex("^(?:order|آرڈر) (?:likh do|likho|likh lo|add karo|لکھ دو|لکھو|لکھ لو)(?: (?:ke|ki|کہ))? (.+)$").find(t)?.let {
            return Cmd("order", text = it.groupValues[1])
        }
        if (has(t, "mere order", "mere orders", "aaj ke order", "order dikhao", "میرے آرڈر", "آج کے آرڈر", "آرڈر دکھاؤ")) return Cmd("showOrders")
        if (has(t, "kya yaad", "کیا یاد", "yaad dilao", "یاد دلاؤ", "yaad karao", "یاد کراؤ", "memory dikhao", "میموری دکھاؤ")) return Cmd("showMemory")
        if (has(t, "mere kaam", "میرے کام", "aaj ke kaam", "آج کے کام", "kaam dikhao", "کام دکھاؤ", "kaam batao", "کام بتاؤ")) return Cmd("showTasks")

        Regex("^(?:yaad rakho|yaad rakhna|yaad rakh lo|یاد رکھو|یاد رکھنا|یاد رکھیں|یاد رکھ لو)(?: (?:ke|ki|کہ))? (.+)$").find(t)?.let {
            return Cmd("memory", text = it.groupValues[1])
        }
        Regex("^(?:kaam|task|کام|ٹاسک) (?:likh do|likho|likh lo|add karo|لکھ دو|لکھو|لکھ لو|ایڈ کرو)(?: (?:ke|ki|کہ))? ?(.*)$").find(t)?.let {
            return Cmd("task", text = it.groupValues[1].trim())
        }
        Regex("^(?:kaam|کام) (.+)$").find(t)?.let { m ->
            if (!has(m.groupValues[1], "hai", "ہے", "kya", "کیا")) return Cmd("task", text = m.groupValues[1])
        }

        val media = has(t, "youtube", "یوٹیوب", "یو ٹیوب", "gaana", "gana", "ganna", "gaane", "song", "video", "گانا", "گانے", "ویڈیو", "نعت", "naat")
        val play = has(t, "chalao", "chala do", "lagao", "laga do", "dikhao", "sunao", "kholo", "play", "open", "search", "چلاؤ", "چلا دو", "لگاؤ", "لگا دو", "دکھاؤ", "سناؤ", "کھولو", "سرچ")
        if (has(t, "youtube", "یوٹیوب", "یو ٹیوب") || (media && play)) {
            val skip = setOf("youtube", "یوٹیوب", "یو", "ٹیوب", "chalao", "chala", "lagao", "laga", "dikhao", "sunao", "kholo", "play", "open", "search", "karo", "do", "par", "pe", "per", "on", "koi", "ka", "ki",
                "چلاؤ", "چلا", "لگاؤ", "لگا", "دکھاؤ", "سناؤ", "کھولو", "سرچ", "کرو", "دو", "پر", "پہ", "کوئی", "کا", "کی")
            return Cmd("youtube", text = t.split(" ").filter { it !in skip }.joinToString(" "))
        }
        if (t in listOf("whatsapp", "whats app", "واٹس ایپ", "واٹس اپ")) return Cmd("open", text = "whatsapp")
        Regex("^(.+?) (?:kholo|kholen|kholein|khol do|kholdo|open karo|open kro|open|کھولو|کھولیں|کھول دو|اوپن کرو)$").find(t)?.let {
            return Cmd("open", text = it.groupValues[1].replace(Regex("^(?:mera|meri|میرا|میری) "), ""))
        }
        Regex("^open (.+)$").find(t)?.let { return Cmd("open", text = it.groupValues[1]) }
        if (has(t, "time", "waqt", "ٹائم", "وقت") && has(t, "kya", "کیا", "batao", "بتاؤ", "hua", "ہوا")) return Cmd("time")
        return Cmd("chat", text = raw.trim())
    }

    // Urdu aur English naam ko ek jaisa banata hai: "امی" = "Ammi", "زین" = "Zain"
    private val urdu = mapOf('ب' to "b", 'پ' to "p", 'ت' to "t", 'ٹ' to "t", 'ط' to "t", 'ث' to "s", 'س' to "s", 'ص' to "s",
        'ج' to "j", 'چ' to "c", 'ح' to "", 'ہ' to "", 'ھ' to "", 'ۃ' to "", 'خ' to "k", 'د' to "d", 'ڈ' to "d", 'ذ' to "z", 'ز' to "z",
        'ض' to "z", 'ظ' to "z", 'ژ' to "z", 'ر' to "r", 'ڑ' to "r", 'ش' to "s", 'غ' to "g", 'گ' to "g", 'ف' to "f", 'ق' to "k",
        'ک' to "k", 'ل' to "l", 'م' to "m", 'ن' to "n", 'ں' to "n")

    fun skeleton(word: String): String {
        val latin = word.lowercase().replace("ch", "c").replace("sh", "s").replace("kh", "k").replace("ph", "f").replace("q", "k")
        val out = StringBuilder()
        for (c in latin) {
            val x = urdu[c] ?: if (c in 'a'..'z' && c !in "aeiouywh") c.toString() else ""
            if (x.isNotEmpty() && !out.endsWith(x)) out.append(x)
        }
        return out.toString()
    }

    fun skeletonMatch(query: String, name: String): Boolean {
        val q = clean(query).split(" ").map { skeleton(it) }.filter { it.isNotEmpty() }
        val n = clean(name).split(" ").map { skeleton(it) }
        return q.isNotEmpty() && q.all { it in n }
    }
}

// ===================== MARJAN KA DIMAG =====================

interface Ui {
    fun onState(state: String)
    fun onChat(who: String, text: String)
    fun onPartial(text: String)
    fun onOptions(options: List<String>)
    fun onSession(open: Boolean)
}

data class Person(val name: String, val number: String)

private class Pending(
    val step: String, // name, body, channel, pick, confirm, query
    val action: String, // call, msg, youtube
    var name: String = "",
    var body: String = "",
    var channel: String = "",
    var person: Person? = null,
    var list: List<Person> = emptyList()
)

@SuppressLint("StaticFieldLeak") // sirf application context rakhta hai
object Marjan {
    private lateinit var app: Context
    private val main = Handler(Looper.getMainLooper())
    private val net = Executors.newSingleThreadExecutor()

    var appUi: Ui? = null
    var popupUi: Ui? = null
    var appVisible = false
        private set
    var micOn = false
        private set
    private var session = false
    private var serviceAlive = false

    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var token = 0
    private var busy = false
    private var job = 0
    private var silences = 0
    private var muted = false
    private var pending: Pending? = null
    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var ttsDone: (() -> Unit)? = null
    private var voiceWarned = false
    private var lastPerson: Person? = null
    private var inCall = false
    private var callMode = false
    private var torchCamera: String? = null
    var state = "idle"
        private set

    val history = ArrayList<Pair<String, String>>()

    private val retry = Runnable { listening = false; resume() }
    private val unmute = Runnable { setMuted(false) }

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        Chats.dropSecret(app)
        history.addAll(Chats.load(app))
        Handoff.start(app)
        Dream.schedule(app)
        tts = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("ur", "PK")
                tts?.setPitch(Kirdar.current(app).pitch)
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { main.post { ttsDone?.invoke() } }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { main.post { ttsDone?.invoke() } }
        })
    }

    private fun prefs() = app.getSharedPreferences("marjan", Context.MODE_PRIVATE)
    var geminiKey: String
        get() = prefs().getString("gemini", "") ?: ""
        set(v) { prefs().edit().putString("gemini", v).apply() }
    var elevenKey: String
        get() = prefs().getString("eleven", "") ?: ""
        set(v) { prefs().edit().putString("eleven", v).remove("voice").apply(); voiceWarned = false }
    var groqKey: String
        get() = prefs().getString("groq", "") ?: ""
        set(v) { prefs().edit().putString("groq", v).apply() }
    var elevenOn: Boolean
        get() = prefs().getBoolean("elevenon", true)
        set(v) { prefs().edit().putBoolean("elevenon", v).apply(); voiceWarned = false }
    var autoSend: Boolean
        get() = prefs().getBoolean("autosend", false)
        set(v) { prefs().edit().putBoolean("autosend", v).apply() }
    var callNames: Boolean
        get() = prefs().getBoolean("callnames", false)
        set(v) { prefs().edit().putBoolean("callnames", v).apply() }
    /** true = do taaliyon se jaagti hai, false = "Marjan" bolne se */
    var clapWake: Boolean
        get() = prefs().getBoolean("clapwake", true)
        set(v) { prefs().edit().putBoolean("clapwake", v).apply(); stopListening(); resume() }
    var wakeEnabled: Boolean
        get() = prefs().getBoolean("wake", false)
        set(v) { prefs().edit().putBoolean("wake", v).apply() }

    fun items(key: String): MutableList<String> {
        val a = JSONArray(prefs().getString(key, "[]"))
        return MutableList(a.length()) { a.getString(it) }
    }

    private fun saveItems(key: String, list: List<String>) {
        prefs().edit().putString(key, JSONArray(list).toString()).apply()
    }

    fun removeItem(key: String, index: Int) {
        val list = items(key)
        if (index in list.indices) { list.removeAt(index); saveItems(key, list) }
    }

    private fun today() = SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date())

    // ---------- UI ----------
    private fun chat(who: String, text: String) {
        history.add(who to text)
        Chats.add(app, who, text)
        while (history.size > 60) history.removeAt(0)
        appUi?.onChat(who, text)
        popupUi?.onChat(who, text)
        Laptop.push(app, who, text)
        if (who == "you") Kirdar.talked(app)
        if ((who == "you" || who == "marjan") && !Chats.current(app).optBoolean("secret")) Sync.add(app, "message", text, who)
    }

    private fun setState(s: String) {
        state = s
        appUi?.onState(s)
        popupUi?.onState(s)
    }

    private fun options(list: List<String>) {
        appUi?.onOptions(list)
    }

    fun reload() {
        stopSpeaking()
        history.clear()
        history.addAll(Chats.load(app))
        pending = null
        resume()
    }

    fun clearChat() {
        history.clear()
        Chats.clear(app)
        pending = null
        options(emptyList())
    }

    // ---------- App aur service ki halat ----------
    fun setVisible(visible: Boolean) {
        appVisible = visible
        if (!visible) micOn = false
        if (visible && session) endSession()
        stopListening()
        resume()
    }

    fun listen() {
        Laptop.remote = false
        stopSpeaking()
        micOn = true
        silences = 0
        stopListening()
        resume()
    }

    fun toggleMic() {
        Laptop.remote = false
        if (micOn && !busy) {
            micOn = false
            stopListening()
            resume()
        } else {
            stopSpeaking()
            micOn = true
            silences = 0
            stopListening()
            resume()
        }
    }

    fun serviceStarted() { serviceAlive = true; stopListening(); resume() }

    fun serviceStopped() {
        serviceAlive = false
        if (session) endSession()
        stopListening()
        resume()
    }

    private fun mode(): String? = when {
        session -> "session"
        micOn && appVisible -> "chat"
        wakeEnabled && serviceAlive -> "wake"
        else -> null
    }

    private fun startSession(command: String) {
        Laptop.remote = false
        session = true
        silences = 0
        popupUi?.onSession(true)
        if (command.length > 2) handle(command) else speak("Ji Sir, bataiye Sir.")
    }

    fun endSession() {
        session = false
        pending = null
        options(emptyList())
        popupUi?.onSession(false)
        stopListening()
        resume()
    }

    fun cancelSession() { stopSpeaking(); endSession() }

    fun call(on: Boolean) {
        callMode = on
        stopSpeaking()
        stopListening()
        if (on) {
            micOn = false
            silences = 0
            speak("Ji Sir, main sun rahi hoon.") { if (callMode && appVisible) micOn = true }
        } else {
            micOn = false
            resume()
        }
    }

    /** lamba AI kaam (tasveer, voice note): soch kar jawab bolti hai */
    fun external(label: String, fail: String, work: () -> String?) {
        stopSpeaking()
        stopListening()
        micOn = false
        pending = null
        chat("you", label)
        busy = true
        val id = ++job
        setState("thinking")
        net.execute {
            val answer = runCatching(work).getOrNull()
            main.post {
                if (id != job) return@post
                busy = false
                speak(answer ?: fail)
            }
        }
    }

    // ---------- Aane wali call ----------
    fun callState(ringing: Boolean, active: Boolean, name: String?) {
        inCall = ringing || active
        if (inCall) {
            micOn = false
            if (session) endSession()
            stopSpeaking()
            stopListening()
            setState("idle")
            if (ringing && name != null && callNames) {
                tts?.speak("$name کی کال آ رہی ہے", TextToSpeech.QUEUE_FLUSH, null, "ring")
            }
        } else {
            try { tts?.stop() } catch (_: Exception) {}
            resume()
        }
    }

    // ---------- Apna mic (bina Google popup) ----------
    private fun setMuted(on: Boolean) {
        if (on == muted) return
        try {
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
                if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE, 0)
            muted = on
        } catch (_: Exception) {}
    }

    private fun stopListening() {
        token++
        listening = false
        main.removeCallbacks(retry)
        Clap.stop()
        try { recognizer?.cancel() } catch (_: Exception) {}
        setMuted(false)
    }

    private fun dropRecognizer() {
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }

    private fun again(ms: Long) {
        listening = false
        main.removeCallbacks(retry)
        main.postDelayed(retry, ms)
    }

    fun resume() {
        if (busy || listening) return
        main.removeCallbacks(retry)
        if (inCall) { setState("idle"); return }
        val mode = mode()
        if (mode == null) { setState("idle"); return }
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micOn = false; setState("idle"); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(app)) {
            micOn = false; setState("idle")
            chat("marjan", "Phone me speech service nahi hai. Play Store se Google app update karein.")
            return
        }
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (mode == "wake" && audio.isMusicActive) { setState("idle"); again(4000); return }

        if (mode == "wake" && clapWake) {
            setState("idle")
            listening = Clap.start({ n -> main.post { clapped(n) } }, { main.post { listening = false; again(2000) } })
            if (listening) return
        }

        if (mode != "wake") Music.pause()
        val mine = ++token
        val r = recognizer ?: SpeechRecognizer.createSpeechRecognizer(app).also { recognizer = it }
        r.setRecognitionListener(Listener(mine, mode))
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK")
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ur-PK")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, app.packageName)
        listening = true
        if (mode == "wake") {
            // background me har baar ki "beep" dabane ke liye
            setMuted(true)
            main.removeCallbacks(unmute)
            main.postDelayed(unmute, 800)
        }
        setState(if (mode == "wake") "idle" else "listening")
        try { r.startListening(intent) } catch (_: Exception) { dropRecognizer(); again(2000) }
    }

    private class Listener(val mine: Int, val mode: String) : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) { if (mine == token && mode != "wake") Mood.hear(rmsdB) }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
        override fun onPartialResults(partial: Bundle?) {
            if (mine != token || mode == "wake") return
            val text = partial?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
            appUi?.onPartial(text)
            popupUi?.onPartial(text)
        }
        override fun onError(error: Int) { if (mine == token) failed(mode, error) }
        override fun onResults(results: Bundle?) {
            if (mine != token) return
            heard(mode, results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf())
        }
    }

    /** 2 taali: jaago. 3 ya zyada: phone dhoondo */
    private fun clapped(count: Int) {
        if (!listening || busy || mode() != "wake") return
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.isMusicActive) return
        stopListening()
        if (count >= 3) findPhone() else startSession("")
    }

    /** zor se bolna, vibrate aur torch jhapakna, phir awaaz wapas pehle jaisi */
    fun findPhone() {
        stopSpeaking()
        stopListening()
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val before = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0) }
        @Suppress("DEPRECATION")
        runCatching { (app.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator).vibrate(longArrayOf(0, 600, 300, 600, 300, 600), -1) }
        for (i in 0..11) main.postDelayed({ torchSet(i % 2 == 0) }, i * 400L)
        main.postDelayed({ runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, before, 0) }; torchSet(false) }, 9000)
        busy = true
        phoneVoice(job, "میں یہاں ہوں! ".repeat(6)) {}
    }

    /** screen ka matan sirf phone ki awaaz me: na chat me save, na kisi server par */
    fun readAloud(text: String) {
        stopSpeaking()
        stopListening()
        busy = true
        phoneVoice(job, text) {}
    }

    fun torchOff() { torchSet(false) }

    private fun torchSet(on: Boolean) {
        runCatching {
            val cameras = app.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = torchCamera ?: cameras.cameraIdList.first {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            torchCamera = id
            cameras.setTorchMode(id, on)
        }
    }

    private fun heard(mode: String, results: List<String>) {
        listening = false
        val best = results.firstOrNull()?.trim().orEmpty()
        if (mode == "wake") {
            val command = results.firstNotNullOfOrNull { Parser.afterWake(it) }
            if (command != null) startSession(command) else again(250)
            return
        }
        if (best.isEmpty()) { again(300); return }
        silences = 0
        Mood.feel(best)
        handle(Parser.afterWake(best)?.takeIf { it.isNotEmpty() } ?: best)
    }

    private fun failed(mode: String, error: Int) {
        listening = false
        when (error) {
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                silences++
                if (mode == "session" && silences >= 3) chatter()
                else again(if (mode == "wake") 250 else 400)
            }
            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> {
                if (mode == "wake") again(10000)
                else { micOn = false; speak("Net nahi hai, phir try karo") { if (session) endSession() } }
            }
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                micOn = false
                chat("marjan", "Mic ki permission dein (Google app ko bhi).")
                if (session) endSession() else setState("idle")
            }
            12, 13 -> { // zuban maujood nahi
                micOn = false
                chat("marjan", "Phone me Urdu (Pakistan) voice typing nahi mili. Google app > Settings > Voice > Languages me اردو add karein.")
                if (session) endSession() else setState("idle")
            }
            else -> { dropRecognizer(); again(1500) }
        }
    }

    // ---------- Bolna ----------
    private fun stopSpeaking() {
        Music.pause()
        job++
        busy = false
        ttsDone = null
        try { tts?.stop() } catch (_: Exception) {}
        try { player?.release() } catch (_: Exception) {}
        player = null
    }

    private fun finish(id: Int, then: () -> Unit) {
        if (id != job) return
        busy = false
        ttsDone = null
        then()
        resume()
    }

    fun speak(text: String, who: String = "marjan", then: () -> Unit = {}) {
        stopSpeaking()
        stopListening()
        busy = true
        val id = job
        chat(who, text)
        // baat laptop se ho rahi hai: phone chup, jawab wahan
        if (Laptop.remote && Laptop.connected() && who != "note") { main.post { finish(id, then) }; return }
        val key = elevenKey
        if (!elevenOn || key.isEmpty() || !online()) { phoneVoice(id, text, then); return }
        setState("thinking")
        net.execute {
            val result = runCatching { Cloud.voice(app.cacheDir, prefs(), key, Persona.forSpeech(text)) }
            main.post {
                if (id != job) return@post
                val file = result.getOrNull()
                if (file != null) playFile(id, file, text, then)
                else {
                    if (!voiceWarned) {
                        voiceWarned = true
                        chat("marjan", "ElevenLabs awaaz nahi chali (${result.exceptionOrNull()?.message}). Phone ki awaaz use kar rahi hun.")
                    }
                    phoneVoice(id, text, then)
                }
            }
        }
    }

    private fun start(id: Int, mp: MediaPlayer, then: () -> Unit) {
        player = mp
        mp.setOnCompletionListener { finish(id, then) }
        setState("speaking")
        Media.applySpeed(app, mp)
        mp.start()
    }

    private fun playFile(id: Int, file: File, text: String, then: () -> Unit) {
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            mp.setDataSource(file.path)
            mp.prepare()
            start(id, mp, then)
        } catch (_: Exception) {
            file.delete()
            phoneVoice(id, text, then)
        }
    }

    private fun phoneVoice(id: Int, text: String, then: () -> Unit) {
        setState("speaking")
        ttsDone = { finish(id, then) }
        tts?.setPitch(Kirdar.current(app).pitch)
        tts?.setSpeechRate(Media.speed(app) * Kirdar.current(app).speed)
        val ok = tts?.speak(Persona.forSpeech(text), TextToSpeech.QUEUE_FLUSH, null, "m$id") == TextToSpeech.SUCCESS
        // awaaz na ho ya callback na aaye to bhi atke nahi
        main.postDelayed({ finish(id, then) }, if (ok) 4000L + text.length * 130L else 1200L)
    }

    /** res/raw ki MP3; na ho to false */
    fun playRaw(name: String, caption: String, then: () -> Unit = {}): Boolean {
        val res = app.resources.getIdentifier(name, "raw", app.packageName)
        if (res == 0) return false
        stopSpeaking()
        stopListening()
        val mp = MediaPlayer.create(app, res) ?: return false
        busy = true
        if (caption.isNotEmpty()) chat("marjan", caption)
        start(job, mp, then)
        return true
    }

    var userName: String
        get() = prefs().getString("name", "Samama") ?: "Samama"
        set(v) { prefs().edit().putString("name", v).apply() }
    var city: String
        get() = prefs().getString("city", "Lahore") ?: "Lahore"
        set(v) { prefs().edit().putString("city", v).apply() }

    /** Welcome, phir mic khud on taake baat cheet shuru ho */
    fun greet() {
        val listen = { if (appVisible) { micOn = true; silences = 0 } }
        speak(Persona.greeting(app, userName) + Dream.news(app)) {
            listen()
            // raat ko dream na ho saka ho to ab
            Dream.run(app) { val news = Dream.news(app); if (news.isNotEmpty()) speak(news) { listen() } }
        }
    }

    fun report(extra: String) {
        stopSpeaking()
        stopListening()
        val tasks = items("tasks")
        val date = SimpleDateFormat("d MMMM", Locale("ur")).format(Date())
        speak("$userName Sir، آج $date ہے۔ $extra آپ کے ${tasks.size} کام، ${Reminders.count(app)} یاد دہانیاں اور ${items("orders").size} آرڈر لکھے ہوئے ہیں۔" +
            if (tasks.isEmpty()) "" else " آخری کام: ${tasks.last()}")
    }

    fun say(text: String) = speak(text)

    /** app ke neeche wale agent chips ko chamkane ke liye */
    var agent: ((String) -> Unit)? = null

    /** Dream mode ki chuni hui baat memory me */
    fun keep(text: String) {
        if (text.isBlank() || items("memory").any { it.startsWith(text) }) return
        saveItems("memory", items("memory") + "$text (${today()})")
        Sync.add(app, "memory", text)
        agent?.invoke("memory")
    }

    /** fazool lines aur un ke jawab chat se nikalna */
    fun tidy(useless: (String, String, Long) -> Boolean) {
        Chats.tidy(app, useless)
        history.clear()
        history.addAll(Chats.load(app))
    }

    fun remind(text: String) {
        if (!inCall) speak("$userName Sir, aap ka kaam yaad hai na Sir. $text")
    }

    /** PC wali line history me, taake baat wahin se chale */
    fun fromPc(who: String, text: String) {
        if (history.takeLast(20).any { it.second == text }) return
        history.add(who to text)
        Chats.add(app, who, text)
        appUi?.onChat(who, text)
    }

    fun continueHere() {
        Laptop.remote = false
        val last = history.lastOrNull { it.first == "you" }?.second
        session = true
        silences = 0
        popupUi?.onSession(true)
        if (appVisible) micOn = true
        speak("Ji Sir, main mobile par aa gayi." + if (last != null) " Hum is par baat kar rahe thay: $last" else " Bataiye Sir.")
    }

    fun leaveForPc() {
        micOn = false
        speak("Ji Sir, main PC par aa gayi.") { endSession() }
    }

    fun addOrder(text: String) {
        stopSpeaking()
        stopListening()
        remember("orders", text)
    }

    /** Caption, script, tarjuma: seedha AI se, jawab sirf likha hua */
    fun askAI(label: String, prompt: String) {
        stopSpeaking()
        stopListening()
        micOn = false
        pending = null
        chat("you", label)
        gemini(prompt, quiet = true)
    }

    // ---------- Kaam ----------
    private fun online(): Boolean {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val c = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** lambi khamoshi: koi sawal. Video ya gaana chal raha ho to band, warna uski awaaz sunti rahegi */
    private fun chatter() {
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (audio.isMusicActive || audio.mode != AudioManager.MODE_NORMAL) return endSession()
        silences = 0
        pending = null
        options(emptyList())
        speak(Baatein.next())
    }

    /** Kaam poora: bol kar batana; popup aap ke band karne tak khula */
    private fun done(text: String, then: () -> Unit = {}) {
        pending = null
        options(emptyList())
        speak(text) { then() }
    }

    private fun ask(p: Pending, question: String, choices: List<String> = emptyList()) {
        pending = p
        silences = 0
        options(choices)
        speak(question)
    }

    /** naye commands ka jawab: user ki line, phir bol kar */
    fun answer(said: String?, reply: String, who: String = "you") {
        stopSpeaking()
        stopListening()
        pending = null
        options(emptyList())
        if (said != null) chat(who, said)
        speak(reply)
    }

    /** jawab de kar gaana shuru: mic band taake gaana na ruke */
    fun play(said: String?, reply: String, start: () -> Unit) {
        stopSpeaking()
        stopListening()
        pending = null
        options(emptyList())
        if (said != null) chat("you", said)
        speak(reply) {
            micOn = false
            if (session) endSession()
            start()
        }
    }

    fun openSong(said: String, name: String) {
        chat("you", said)
        youtube(name)
    }

    fun handle(text: String) {
        stopSpeaking()
        stopListening()
        if (pending == null && Commands.run(app, text)) return
        chat("you", text)
        if (Parser.isStop(text)) {
            pending = null
            options(emptyList())
            micOn = false
            done("ٹھیک ہے") { if (session) endSession() }
            return
        }
        val number = Parser.number(text)
        if (number != null) { useNumber(number, text); return }
        pending?.let { if (reply(it, text)) return }
        val c = Parser.parse(text)
        when (c.type) {
            "call" -> call(c.name)
            "msg" -> message(Pending("name", "msg", c.name, c.text, c.channel))
            "youtube" -> youtube(c.text)
            "memory" -> remember("memory", c.text)
            "order" -> remember("orders", c.text)
            "showOrders" -> readOut("orders", "آپ کے آرڈر", "ابھی کوئی آرڈر نہیں لکھا۔")
            "task" -> if (c.text.isEmpty()) ask(Pending("query", "task"), "کون سا کام لکھوں؟") else remember("tasks", c.text)
            "showMemory" -> readOut("memory", "یہ باتیں یاد ہیں", "ابھی کچھ یاد کرنے کو نہیں کہا۔")
            "showTasks" -> readOut("tasks", "آپ کے کام", "ابھی کوئی کام نہیں لکھا۔")
            "open" -> openApp(c.text)
            "wacall" -> resolve(Pending("", "wa-${c.channel}", c.name))
            "reminder" -> reminder(c.text, c.channel)
            "alarm" -> alarm(c.channel)
            "timer" -> timer(c.channel)
            "torch" -> torch(c.text == "on")
            "volume" -> volume(c.text)
            "notes" -> notes()
            "maps" -> maps(c.text)
            "home" -> saveHome(c.text)
            "time" -> done("ابھی وقت ہے " + SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date())) {}
            else -> if (!sweet(Parser.clean(text))) gemini(text)
        }
    }

    private fun useNumber(number: String, text: String) {
        val waiting = pending
        pending = null
        options(emptyList())
        val name = Parser.numberName(text).takeUnless { Parser.isPronoun(it) }.orEmpty()
        if (name.isNotEmpty()) saveNumber(name, number)
        val who = Person(name.ifEmpty { number }, number)
        lastPerson = who
        val t = " ${Parser.clean(text)} "
        val channel = Parser.channelOf(text)
        val wantsCall = listOf(" call ", " کال ", " phone ", " فون ").any { it in t }
        val wantsMessage = channel.isNotEmpty() || listOf(" msg ", " message ", " میسج ", " مسیج ", " میسیج ", " پیغام ").any { it in t }
        when {
            wantsMessage -> message(Pending("", "msg", who.name, waiting?.body.orEmpty(), channel.ifEmpty { waiting?.channel.orEmpty() }, who))
            wantsCall -> proceed(Pending("", "call", who.name, person = who))
            waiting != null && waiting.step == "name" -> proceed(Pending("", waiting.action, who.name, waiting.body, waiting.channel, who))
            else -> ask(Pending("numaction", "msg", who.name, person = who),
                (if (name.isEmpty()) "" else "$name کا نمبر یاد رکھ لیا۔ ") + "اس نمبر پر کیا کروں؟", listOf("Call", "WhatsApp", "SMS"))
        }
    }

    // naam ke sath bataye gaye numbers, taake agli baar sirf naam kaafi ho
    private fun savedNumbers() = JSONObject(prefs().getString("numbers", "{}") ?: "{}")

    private fun saveNumber(name: String, number: String) {
        prefs().edit().putString("numbers", savedNumbers().put(name, number).toString()).apply()
    }

    /** true = jawab pending sawal ka tha */
    private fun reply(p: Pending, text: String): Boolean {
        val fresh = Parser.parse(text).type
        if (fresh == "call" || fresh == "msg") { pending = null; return false }
        when (p.step) {
            "numaction" -> {
                val who = p.person ?: return false
                val channel = Parser.channelOf(text)
                val t = " ${Parser.clean(text)} "
                pending = null
                options(emptyList())
                if (channel.isNotEmpty()) message(Pending("", "msg", who.name, channel = channel, person = who))
                else if (" call " in t || " کال " in t) proceed(Pending("", "call", who.name, person = who))
                else return false
            }
            "name" -> {
                p.name = Parser.clean(text).removeSuffix(" کو").removeSuffix(" ko")
                pending = null
                if (p.action == "msg") message(p) else if (p.action == "call") call(p.name) else resolve(p)
            }
            "body" -> { p.body = text.trim(); pending = null; message(p) }
            "channel" -> {
                val ch = Parser.channelOf(text)
                if (ch.isEmpty()) ask(p, "واٹس ایپ یا ایس ایم ایس؟", listOf("WhatsApp", "SMS"))
                else { p.channel = ch; pending = null; message(p) }
            }
            "query" -> {
                pending = null
                when (p.action) {
                    "youtube" -> youtube(Parser.clean(text))
                    "alarm" -> alarm(Parser.clean(text).let { if (it.matches(Regex("[0-9]{1,2}(:[0-9]{2})?"))) "$it baje" else it })
                    "timer" -> timer(Parser.clean(text))
                    "home" -> { saveHomeText(text.trim()); maps("ghar") }
                    else -> remember("tasks", text)
                }
            }
            "pick" -> {
                var i = Parser.ordinal(text)
                if (i !in p.list.indices) {
                    val hits = p.list.indices.filter {
                        Parser.clean(p.list[it].name) == Parser.clean(text) ||
                            text.contains(p.list[it].number.takeLast(4))
                    }
                    i = if (hits.size == 1) hits[0] else -1
                }
                if (i < 0) ask(p, "کون سا والا؟ پہلا، دوسرا؟", p.list.mapIndexed { n, x -> "${n + 1}. ${x.name} ${x.number}" })
                else { p.person = p.list[i]; pending = null; options(emptyList()); proceed(p) }
            }
            "confirm" -> when (Parser.yesNo(text)) {
                true -> {
                    pending = null
                    options(emptyList())
                    when (p.name) {
                        "sms-ok" -> sendSms(p.person!!, p.body)
                        "wa-ok" -> whatsapp(p.person!!, p.body, true)
                        else -> proceed(p)
                    }
                }
                false -> done("ٹھیک ہے، رہنے دیا")
                null -> ask(p, "ہاں یا نہیں؟", listOf("Haan", "Nahi"))
            }
        }
        return true
    }

    /** Buttons: Call, Message, YouTube */
    fun quick(kind: String) {
        stopSpeaking()
        stopListening()
        micOn = true
        when (kind) {
            "call" -> ask(Pending("name", "call"), "کس کو کال کروں؟")
            "message" -> ask(Pending("name", "msg"), "کس کو میسج کرنا ہے؟")
            "youtube" -> ask(Pending("query", "youtube"), "کیا چلاؤں؟")
        }
    }

    private fun contacts(query: String): Pair<List<Person>, Boolean> {
        val all = ArrayList<Person>()
        val saved = savedNumbers()
        saved.keys().forEach { all.add(Person(it, saved.getString(it))) }
        app.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: continue
                val number = it.getString(1)?.filter { c -> c.isDigit() || c == '+' } ?: continue
                all.add(Person(name, number))
            }
        }
        val q = Parser.clean(query)
        fun unique(l: List<Person>) = l.distinctBy { it.number.takeLast(10) }
        val exact = all.filter { " ${Parser.clean(it.name)} ".contains(" $q ") }
        if (exact.isNotEmpty()) return unique(exact) to true
        // andaze wale milaap par hamesha poochhte hain
        val close = all.filter { Parser.skeletonMatch(q, it.name) }
        if (close.isNotEmpty()) return unique(close) to false
        return unique(all.filter { Parser.partialMatch(q, it.name) }) to false
    }

    /** Contact dhoond kar aage barhta hai */
    private fun resolve(p: Pending) {
        val previous = lastPerson
        if (Parser.isPronoun(p.name) && previous != null) { p.person = previous; proceed(p); return }
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            return done("کانٹیکٹس کی اجازت دیں")
        val (found, sure) = contacts(p.name)
        when {
            found.isEmpty() -> ask(Pending("name", p.action, body = p.body, channel = p.channel),
                "${p.name} نہیں ملا۔ نام دوبارہ بتائیں، یا نمبر لکھ دیں")
            found.size == 1 && sure -> { p.person = found[0]; lastPerson = found[0]; proceed(p) }
            found.size == 1 -> {
                p.person = found[0]
                ask(Pending("confirm", p.action, "", p.body, p.channel, found[0]), "کیا ${found[0].name} ؟", listOf("Haan", "Nahi"))
            }
            else -> {
                val list = found.take(6)
                val next = Pending("pick", p.action, p.name, p.body, p.channel, list = list)
                ask(next, "کون سا والا؟ " + list.mapIndexed { i, x -> "${i + 1}، ${x.name}" }.joinToString("۔ "),
                    list.mapIndexed { n, x -> "${n + 1}. ${x.name} ${x.number}" })
            }
        }
    }

    private fun call(name: String) {
        if (name.isEmpty()) ask(Pending("name", "call"), "کس کو کال کروں؟")
        else resolve(Pending("", "call", name))
    }

    private fun message(p: Pending) {
        if (p.name.isEmpty()) ask(Pending("name", "msg", body = p.body, channel = p.channel), "کس کو میسج کرنا ہے؟")
        else if (p.person == null) resolve(p)
        else proceed(p)
    }

    private fun proceed(p: Pending) {
        val who = p.person ?: return
        lastPerson = who
        if (p.action.startsWith("wa-")) return whatsappCall(who, p.action == "wa-video")
        if (p.action == "call") {
            if (ContextCompat.checkSelfPermission(app, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED)
                return done("کال کی اجازت دیں")
            micOn = false
            done("${who.name} کو کال کر رہی ہوں") {
                launch(Intent(Intent.ACTION_CALL, Uri.fromParts("tel", who.number, null)))
                if (session) endSession() // call ya video me mic na sune
            }
            return
        }
        when {
            p.body.isEmpty() -> ask(Pending("body", "msg", who.name, channel = p.channel, person = who), "${who.name} کو کیا لکھوں؟")
            p.channel.isEmpty() -> ask(Pending("channel", "msg", who.name, p.body, person = who), "واٹس ایپ کروں یا ایس ایم ایس؟", listOf("WhatsApp", "SMS"))
            p.channel == "sms" -> ask(Pending("confirm", "msg", "sms-ok", p.body, "sms", who),
                "${who.name} کو ایس ایم ایس: ${p.body}۔ بھیج دوں؟", listOf("Haan", "Nahi"))
            autoSend && canAutoSend() -> ask(Pending("confirm", "msg", "wa-ok", p.body, "whatsapp", who),
                "${who.name} کو واٹس ایپ: ${p.body}۔ بھیج دوں؟", listOf("Haan", "Nahi"))
            else -> whatsapp(who, p.body, false)
        }
    }

    fun canAutoSend(): Boolean = (Settings.Secure.getString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "")
        .contains("${app.packageName}/")

    private fun waPackage(): String? = listOf("com.whatsapp", "com.whatsapp.w4b")
        .firstOrNull { app.packageManager.getLaunchIntentForPackage(it) != null }

    private fun whatsapp(who: Person, body: String, auto: Boolean) {
        var n = who.number
        n = if (n.startsWith("00")) n.drop(2) else if (n.startsWith("0")) "92" + n.drop(1) else n.removePrefix("+")
        micOn = false
        done(if (auto) "بھیج رہی ہوں" else "واٹس ایپ کھول دیا ہے، سینڈ کا بٹن دبا دیں") {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n?text=${Uri.encode(body)}"))
            waPackage()?.let { i.setPackage(it) }
            if (auto) SendService.arm(body)
            launch(i)
        }
    }

    private fun whatsappCall(who: Person, video: Boolean) {
        lastPerson = who
        val mime = "vnd.android.cursor.item/vnd.com.whatsapp.voip." + if (video) "video.call" else "call"
        var id: Long? = null
        app.contentResolver.query(ContactsContract.Data.CONTENT_URI, arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.MIMETYPE} = ? AND ${ContactsContract.Data.DISPLAY_NAME} = ?", arrayOf(mime, who.name), null)?.use {
            if (it.moveToFirst()) id = it.getLong(0)
        }
        val row = id ?: return done("${who.name} کا واٹس ایپ کال والا نمبر نہیں ملا")
        micOn = false
        done("${who.name} کو واٹس ایپ کال کر رہی ہوں") {
            launch(Intent(Intent.ACTION_VIEW)
                .setDataAndType(Uri.parse("content://com.android.contacts/data/$row"), mime)
                .setPackage("com.whatsapp"))
            if (session) endSession() // call ya video me mic na sune
        }
    }

    private fun reminder(text: String, said: String) {
        val at = Parser.whenAt(said) ?: return done("وقت سمجھ نہیں آیا")
        val what = text.ifEmpty { "یاد دہانی" }
        Reminders.add(app, what, at)
        saveItems("tasks", items("tasks") + "$what (${SimpleDateFormat("d MMM h:mm a", Locale.ENGLISH).format(Date(at))})")
        Sync.add(app, "task", what, due = at)
        agent?.invoke("task")
        done("ٹھیک ہے، " + SimpleDateFormat("d MMM h:mm a", Locale.ENGLISH).format(Date(at)) + " پر یاد دلا دوں گی۔ ہو گیا")
    }

    private fun alarm(said: String) {
        val at = Parser.whenAt(said) ?: return ask(Pending("query", "alarm"), "کتنے بجے کا الارم؟")
        val c = Calendar.getInstance().apply { timeInMillis = at }
        done("الارم لگا رہی ہوں، " + SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date(at))) {
            launch(Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, c.get(Calendar.HOUR_OF_DAY))
                .putExtra(AlarmClock.EXTRA_MINUTES, c.get(Calendar.MINUTE))
                .putExtra(AlarmClock.EXTRA_MESSAGE, "Marjan")
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
        }
    }

    private fun timer(said: String) {
        val seconds = Parser.duration(said)?.takeIf { it in 1..86400 }
            ?: return ask(Pending("query", "timer"), "کتنے منٹ کا ٹائمر؟")
        done("ٹائمر لگا دیا۔ ہو گیا") {
            launch(Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true))
        }
    }

    private fun torch(on: Boolean) {
        try {
            val cameras = app.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = torchCamera ?: cameras.cameraIdList.first {
                cameras.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            torchCamera = id
            cameras.setTorchMode(id, on)
            done(if (on) "ٹارچ جلا دی" else "ٹارچ بند کر دی")
        } catch (_: Exception) { done("ٹارچ نہیں چلی") }
    }

    private fun volume(how: String) {
        setMuted(false)
        try {
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val step = maxOf(1, max / 5)
            val next = when (how) { "full" -> max; "mute" -> 0; "up" -> minOf(max, now + step); else -> maxOf(0, now - step) }
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, next, AudioManager.FLAG_SHOW_UI)
            done("کر دیا")
        } catch (_: Exception) { done("آواز تبدیل نہیں ہوئی") }
    }

    private fun notes() {
        if (!NotificationManagerCompat.getEnabledListenerPackages(app).contains(app.packageName))
            return done("Settings میں نوٹیفکیشن کی اجازت دیں")
        val list = NoteService.take()
        if (list.isEmpty()) return done("کوئی نیا میسج نہیں")
        pending = null
        // "note" wali lines Gemini ko history me nahi jati
        speak(list.joinToString("۔ "), who = "note")
    }

    private fun saveHomeText(address: String) { prefs().edit().putString("home", address).apply() }

    private fun saveHome(address: String) {
        if (address.isEmpty()) return done("پتہ سمجھ نہیں آیا")
        saveHomeText(address)
        done("گھر کا پتہ یاد رکھ لیا۔ ہو گیا")
    }

    private fun maps(where: String) {
        var place = where
        if (Parser.clean(where) in listOf("ghar", "گھر", "apne ghar", "اپنے گھر", "home")) {
            place = prefs().getString("home", "") ?: ""
            if (place.isEmpty()) return ask(Pending("query", "home"), "گھر کا پتہ کیا ہے؟")
        }
        micOn = false
        done("راستہ دکھا رہی ہوں") {
            launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(place))))
        }
    }

    // Urdu me bole gaye app ke naam
    private val appNames = mapOf("واٹس ایپ" to "whatsapp", "واٹس اپ" to "whatsapp", "یوٹیوب" to "youtube", "یو ٹیوب" to "youtube",
        "انسٹاگرام" to "instagram", "انسٹا گرام" to "instagram", "فیس بک" to "facebook", "کیمرہ" to "camera", "کیمرا" to "camera",
        "سیٹنگ" to "settings", "سیٹنگز" to "settings", "گیلری" to "gallery", "کروم" to "chrome", "ٹک ٹاک" to "tiktok", "میپس" to "maps",
        "نقشہ" to "maps", "کیلکولیٹر" to "calculator", "گھڑی" to "clock", "کیلنڈر" to "calendar", "فون" to "phone", "پلے سٹور" to "play store")

    private fun findApp(spoken: String): String? {
        val pm = app.packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        val name = appNames[spoken] ?: spoken
        fun flat(s: String) = Parser.clean(s).replace(" ", "")
        val want = flat(name)
        if (want.isEmpty()) return null
        val key = Parser.skeleton(want)
        val hit = apps.filter { flat(it.first) == want }.ifEmpty { apps.filter { want.length > 2 && flat(it.first).contains(want) } }
            .ifEmpty { apps.filter { key.length > 1 && Parser.skeleton(flat(it.first)) == key } }
        return hit.minByOrNull { it.first.length }?.second
    }

    private fun sendSms(who: Person, body: String) {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED)
            return done("ایس ایم ایس کی اجازت دیں")
        try {
            val sms: SmsManager = if (Build.VERSION.SDK_INT >= 31) app.getSystemService(SmsManager::class.java)
                else @Suppress("DEPRECATION") SmsManager.getDefault()
            val action = "${app.packageName}.SMS_SENT.${System.currentTimeMillis()}"
            val parts = sms.divideMessage(body)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    val ok = resultCode == -1
                    try { app.unregisterReceiver(this) } catch (_: Exception) {}
                    done(if (ok) "ایس ایم ایس بھیج دیا۔ ہو گیا" else "ایس ایم ایس نہیں گیا، بیلنس اور سگنل چیک کریں")
                }
            }
            ContextCompat.registerReceiver(app, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
            val sent = PendingIntent.getBroadcast(app, 0, Intent(action).setPackage(app.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)
            val intents = ArrayList<PendingIntent?>(parts.map { null })
            intents[intents.lastIndex] = sent
            sms.sendMultipartTextMessage(who.number, null, parts, intents, null)
            chat("marjan", "بھیج رہی ہوں…")
        } catch (_: Exception) {
            done("ایس ایم ایس نہیں گیا")
        }
    }

    private fun launch(intent: Intent) {
        if (!appVisible && !Settings.canDrawOverlays(app)) {
            chat("marjan", "Background se kholne ke liye Settings me 'Popup ki ijazat' dein.")
        }
        try { app.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: Exception) { speak("یہ نہیں کھل سکا") }
    }

    private fun youtube(query: String) {
        micOn = false
        done("کر دیا، یوٹیوب کھول رہی ہوں") {
            val url = if (query.isBlank()) "https://www.youtube.com"
                else "https://www.youtube.com/results?search_query=" + Uri.encode(query)
            launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            if (session) endSession() // call ya video me mic na sune
        }
    }

    private fun openApp(which: String) {
        val intent = findApp(which)?.let { app.packageManager.getLaunchIntentForPackage(it) }
            ?: return done("$which نام کی ایپ نہیں ملی")
        micOn = false
        done("کر دیا، کھول رہی ہوں") { launch(intent) }
    }

    private fun remember(key: String, text: String) {
        saveItems(key, items(key) + "$text (${today()})")
        if (key != "orders") Sync.add(app, if (key == "tasks") "task" else "memory", text)
        agent?.invoke(if (key == "tasks") "task" else "memory")
        done(when (key) { "tasks" -> "کام لکھ دیا۔ ہو گیا"; "orders" -> "آرڈر لکھ دیا۔ ہو گیا"; else -> "یاد رکھ لیا۔ ہو گیا" })
        appUi?.onState(state)
    }

    private fun readOut(key: String, title: String, empty: String) {
        val list = items(key)
        done(if (list.isEmpty()) empty else "$title: " + list.takeLast(5).joinToString("۔ "))
    }

    // Pehle wali pyari baatein aur un ki MP3
    private val baatein = listOf(
        Triple("college|kalij|کالج", "college", "آج آپ پنجاب کالج گئے تھے؟ دن کیسا رہا؟"),
        Triple("udaas|udas|sad|dukhi|rona|اداس|دکھی|رونا", "udaas", "کیا ہوا جان؟ میں سن رہی ہوں۔ دل کی بات بتائیے، اور کسی اپنے سے بھی ضرور بات کیجیے۔"),
        Triple("thak|thaka|thaki|thakan|thakawat|tired|تھک|تھکا|تھکی|تھکن|تھکاوٹ", "thak", "آج بہت تھک گئے ہیں؟ تھوڑا آرام کر لیجیے۔"),
        Triple("love|pyar|pyaar|pyara|pyari|پیار|پیارا|پیاری", "pyar", "آپ کی یہ بات بہت پیاری لگی، جان۔"),
        Triple("kaisi ho|kaise ho|how are you|کیسی ہو|کیسے ہو", "haal", "میں ٹھیک ہوں۔ آپ بتائیے، آپ کا دن کیسا رہا؟"),
        Triple("pari|پری", "pari", "آج اپنی پری جی سے بات ہوئی؟ کیسی تھیں وہ؟ ان کا بہت خیال رکھا کیجیے، وہ تو ایک حور ہیں۔"))

    private fun sweet(t: String): Boolean {
        // lambi baat ya sawal Gemini ke paas jaye
        if (t.split(" ").size > 6) return false
        val b = baatein.firstOrNull { item -> item.first.split("|").any { " $t ".contains(" $it ") } } ?: return false
        if (!playRaw(b.second, b.third)) speak(b.third)
        return true
    }

    private fun gemini(text: String, quiet: Boolean = false) {
        if (!online()) { speak("Net nahi hai, phir try karo"); return }
        val key = geminiKey
        val backup = groqKey
        if (key.isEmpty() && backup.isEmpty()) { done("Settings میں Gemini یا Groq key ڈالیں"); return }
        busy = true
        val id = ++job
        setState("thinking")
        val past = history.dropLast(1).filter { it.first != "note" }.takeLast(8)
        val notes = Persona.prompt(app) + "User ka naam: $userName. Shehar: $city.\nOrders: ${items("orders").takeLast(30)}\nMemory: ${items("memory").takeLast(30)}\nTasks: ${items("tasks").takeLast(30)}\nAaj: ${Date()}"
        net.execute {
            val result = runCatching { Cloud.think(key, backup, past, notes, text) }
            main.post {
                if (id != job) return@post
                busy = false
                val o = result.getOrNull()
                if (o == null) { speak(result.exceptionOrNull()?.message ?: "Net nahi hai, phir try karo"); return@post }
                if (quiet) {
                    chat("marjan", o.optString("reply").ifEmpty { o.optString("message").ifEmpty { "جواب نہیں ملا، دوبارہ کوشش کریں" } })
                    setState("idle")
                    resume()
                    return@post
                }
                val name = o.optString("name")
                val msg = o.optString("message")
                when (o.optString("action")) {
                    "call" -> call(Parser.clean(name))
                    "sms" -> message(Pending("name", "msg", Parser.clean(name), msg, "sms"))
                    "whatsapp" -> message(Pending("name", "msg", Parser.clean(name), msg, "whatsapp"))
                    "message" -> message(Pending("name", "msg", Parser.clean(name), msg))
                    "youtube" -> youtube(o.optString("query"))
                    "memory" -> remember("memory", msg.ifEmpty { text })
                    "task" -> remember("tasks", msg.ifEmpty { text })
                    else -> speak(o.optString("reply").ifEmpty { "سمجھ نہیں آیا، دوبارہ بولیں" })
                }
            }
        }
    }
}

// ===================== GEMINI AUR ELEVENLABS =====================

object Cloud {
    private val voiceModels = listOf("eleven_v4_turbo", "eleven_v3")

    private class Http(val code: Int, val body: ByteArray)

    private fun request(url: String, header: String, key: String, json: String?): Http {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10000
            c.readTimeout = 30000
            c.setRequestProperty(header, key)
            if (json != null) {
                c.requestMethod = "POST"
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.outputStream.use { it.write(json.toByteArray()) }
            }
            val code = c.responseCode
            val stream = if (code < 400) c.inputStream else c.errorStream
            return Http(code, stream?.use { it.readBytes() } ?: ByteArray(0))
        } finally {
            c.disconnect()
        }
    }

    private fun content(role: String, text: String) =
        JSONObject().put("role", role).put("parts", JSONArray().put(JSONObject().put("text", text)))

    fun think(gemini: String, groq: String, past: List<Pair<String, String>>, notes: String, text: String): JSONObject {
        val live = Regex("mausam|weather|news|khabar|score|موسم|خبر|سکور|قیمت|ریٹ").containsMatchIn(text.lowercase())
        val system = "Tum Marjan ho, ek narm aur madadgar larki assistant. User Pakistan me hai aur Urdu bolta hai. " +
            "Aam baat cheet me jawab Roman Urdu me, chhota (2-4 jumle), bina markdown. Shayari, kahani, caption ya script maangi jaye to poori likho aur jo zuban maangi jaye wo use karo. " +
            "Dost ki tarah baat karo, user ka haal poochho, aur baat aage barhane ko kabhi kabhi chhota sa sawal karo. " +
            "Agar user khud ko nuqsan pohanchane ki baat kare to narmi se kisi apne aur madadgar se abhi baat karne ko kaho.\n$notes\n" +
            if (live) "Taza maloomat search karke batao. Search na ho sake to saaf kaho ke taza maloomat nahi hai. Shehar maloom na ho to poochho."
            else "Sirf JSON do: {\"action\":\"reply|call|sms|whatsapp|message|youtube|memory|task\",\"name\":\"contact ka naam English harfon me\",\"message\":\"\",\"query\":\"\",\"reply\":\"\"}. " +
                "Phone ka kaam ho to action chuno, warna action=reply aur jawab reply me."

        // tarteeb: Gemini 3.5 Flash-Lite, phir Groq, aur aakhir me 2.5 Flash-Lite
        val tries = mutableListOf<() -> String?>()
        if (gemini.isNotEmpty()) tries.add { askGemini("gemini-3.5-flash-lite", gemini, system, past, text, live) }
        if (groq.isNotEmpty()) tries.add { askGroq(groq, system, past, text, live) }
        if (gemini.isNotEmpty()) tries.add { askGemini("gemini-2.5-flash-lite", gemini, system, past, text, live) }

        var offline = false
        for (attempt in tries) {
            val answer = try { attempt() } catch (_: java.io.IOException) { offline = true; null } catch (_: Exception) { null }
            if (answer.isNullOrBlank()) continue
            if (live) return JSONObject().put("action", "reply").put("reply", answer)
            return runCatching { JSONObject(answer.substring(answer.indexOf('{'), answer.lastIndexOf('}') + 1)) }
                .getOrElse { JSONObject().put("action", "reply").put("reply", answer) }
        }
        throw Exception(if (offline) "Net nahi hai, phir try karo" else "Abhi jawab nahi mil saka. Settings me keys check karein ya thori der baad poochhein.")
    }

    private fun askGemini(model: String, key: String, system: String, past: List<Pair<String, String>>, text: String, live: Boolean): String? {
        val contents = JSONArray()
        past.forEach { contents.put(content(if (it.first == "you") "user" else "model", it.second)) }
        contents.put(content("user", text))
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("contents", contents)
        if (live) body.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        else body.put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
        val r = request("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent",
            "x-goog-api-key", key, body.toString())
        if (r.code != 200) return null
        val parts = JSONObject(String(r.body)).optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts") ?: return null
        val out = StringBuilder()
        for (i in 0 until parts.length()) out.append(parts.getJSONObject(i).optString("text"))
        return out.toString().trim()
    }

    private fun askGroq(key: String, system: String, past: List<Pair<String, String>>, text: String, live: Boolean): String? {
        val messages = JSONArray().put(JSONObject().put("role", "system").put("content", system))
        past.forEach {
            messages.put(JSONObject().put("role", if (it.first == "you") "user" else "assistant").put("content", it.second))
        }
        messages.put(JSONObject().put("role", "user").put("content", text))
        val body = JSONObject().put("model", "openai/gpt-oss-120b").put("messages", messages)
        fun send() = request("https://api.groq.com/openai/v1/chat/completions", "Authorization", "Bearer $key", body.toString())
        var r: Http
        if (live) {
            body.put("tools", JSONArray().put(JSONObject().put("type", "browser_search")))
            r = send()
            if (r.code != 200) { body.remove("tools"); r = send() }
        } else r = send()
        if (r.code != 200) return null
        return JSONObject(String(r.body)).optJSONArray("choices")?.optJSONObject(0)
            ?.optJSONObject("message")?.optString("content")?.trim()
    }

    private fun pickVoice(prefs: android.content.SharedPreferences, key: String): String {
        prefs.getString("voice", null)?.let { return it }
        var id = "EXAVITQu4vr4xnSDxMaL" // ElevenLabs ki default larki wali awaaz
        val r = request("https://api.elevenlabs.io/v1/voices", "xi-api-key", key, null)
        if (r.code == 200) {
            val voices = JSONObject(String(r.body)).optJSONArray("voices") ?: JSONArray()
            val female = (0 until voices.length()).map { voices.getJSONObject(it) }
                .filter { it.optJSONObject("labels")?.optString("gender") == "female" }
            (female.firstOrNull { it.optString("category") == "premade" } ?: female.firstOrNull())
                ?.let { id = it.getString("voice_id") }
        }
        prefs.edit().putString("voice", id).apply()
        return id
    }

    /** MP3 file deta hai; ek hi jumla dobara ho to credit kharch nahi hota */
    fun voice(cache: File, prefs: android.content.SharedPreferences, key: String, text: String): File {
        val id = pickVoice(prefs, key)
        val file = File(cache, "tts_${id}_${text.hashCode()}_${text.length}.mp3")
        if (file.exists()) return file
        var last = 0
        for (model in voiceModels) {
            val body = JSONObject().put("text", text.take(900)).put("model_id", model)
            val r = request("https://api.elevenlabs.io/v1/text-to-speech/$id?output_format=mp3_44100_64",
                "xi-api-key", key, body.toString())
            if (r.code == 200) {
                file.writeBytes(r.body)
                return file
            }
            last = r.code
            if (r.code == 401 || r.code == 429) break
        }
        throw Exception("error $last")
    }
}

// ===================== BACKGROUND SERVICE + POPUP =====================

class VoiceService : Service(), Ui {
    private val popup by lazy { Popup(this) }
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    private val calls = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.getStringExtra(TelephonyManager.EXTRA_STATE)) {
                TelephonyManager.EXTRA_STATE_RINGING -> {
                    @Suppress("DEPRECATION")
                    val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    Marjan.callState(true, false, number?.let { caller(it) })
                }
                TelephonyManager.EXTRA_STATE_OFFHOOK -> Marjan.callState(false, true, null)
                TelephonyManager.EXTRA_STATE_IDLE -> Marjan.callState(false, false, null)
            }
        }
    }

    private fun caller(number: String): String {
        try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) return it.getString(0)
            }
        } catch (_: Exception) {}
        return "انجان نمبر"
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, calls, IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Marjan.init(this)
        if (intent?.action == STOP) {
            Marjan.wakeEnabled = false
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(1, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            else startForeground(1, note())
        } catch (_: Exception) {
            // Android background se mic service shuru nahi karne deta; app kholne par chalegi
            stopSelf()
            return START_NOT_STICKY
        }
        if (lock == null) {
            lock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "marjan:wake").apply { acquire() }
        }
        Marjan.popupUi = this
        Marjan.serviceStarted()
        return START_STICKY
    }

    private fun note(): Notification {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel("wake", "Marjan sun rahi hai", NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this, "wake")
        } else @Suppress("DEPRECATION") Notification.Builder(this)
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, VoiceService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION")
        return builder.setContentTitle("Marjan")
            .setContentText(if (Marjan.clapWake) "Do taali bajao, me aa jaungi" else "\"Marjan\" bolo, me aa jaungi")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .addAction(0, "Band karo", stop)
            .setOngoing(true)
            .build()
    }

    override fun onSession(open: Boolean) { if (open) popup.show() else popup.hide() }
    override fun onPartial(text: String) = popup.partial(text)
    override fun onChat(who: String, text: String) = popup.say(who, text)
    override fun onOptions(options: List<String>) {}
    override fun onState(state: String) = popup.state(state)

    override fun onDestroy() {
        popup.hide()
        try { unregisterReceiver(calls) } catch (_: Exception) {}
        if (Marjan.popupUi === this) Marjan.popupUi = null
        lock?.let { if (it.isHeld) it.release() }
        lock = null
        Marjan.serviceStopped()
        super.onDestroy()
    }

    companion object { const val STOP = "com.marjan.assistant.STOP" }
}
