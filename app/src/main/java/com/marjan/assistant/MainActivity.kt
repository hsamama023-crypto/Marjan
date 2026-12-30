package com.marjan.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONObject
import java.util.Locale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val askContacts = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok -> if (!ok) toast("Contacts permission nahi mili") }

    private val listen = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        js("appListening(false)")
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull() ?: return@registerForActivityResult
        // Web page save / search / time khud sambhalta hai, baqi command() ko bhejta hai
        js("run(${JSONObject.quote(text)})")
    }

    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient() // delete wala confirm() dikhane ke liye
        web.webViewClient = object : WebViewClient() {
            // Bahar ke links app ke andar nahi khulte
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                open(request.url.toString())
                return true
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
        tts = TextToSpeech(this) {
            tts?.language = Locale("ur", "PK")
            tts?.setPitch(1.25f)
        }
        if (savedInstanceState == null) play("salam")
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) askContacts.launch(Manifest.permission.READ_CONTACTS)
    }

    inner class Bridge {
        @JavascriptInterface
        fun listen() = runOnUiThread { startListening() }

        @JavascriptInterface
        fun command(text: String) = runOnUiThread { this@MainActivity.command(text) }

        @JavascriptInterface
        fun openUrl(url: String) = runOnUiThread {
            if (url.startsWith("https://")) open(url)
        }
    }

    private fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            // en-IN se Roman likhai aati hai, jo contact names se match hoti hai
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        player?.pause()
        js("appListening(true)")
        try { listen.launch(intent) }
        catch (e: Exception) {
            js("appListening(false)")
            toast("Speech recognition nahi mili")
        }
    }

    private fun js(code: String) = web.evaluateJavascript(code, null)

    private fun say(text: String) = js("appReply(${JSONObject.quote(text)})")

    private fun command(text: String) {
        // Misal: "Ali ko message main aa raha hu"
        val msg = Regex("(.+?) ko (?:message|msg)(?: (?:bhejo|bhej do|karo|kar do|likho|send karo)(?: k[ei]\\b)?)? (.+)").find(text)
        val app = listOf("youtube", "instagram", "calendar", "whatsapp").firstOrNull { it in text }
        if (msg != null) play("ji") else if (app != null) {
            play(app)
            say("Khol rahi hoon")
        }
        if (msg == null && app == null && baat(text)) return
        when {
            msg != null -> messageContact(msg.groupValues[1].trim(), msg.groupValues[2])
            "youtube" in text -> openYouTube(text)
            "instagram" in text -> open("https://www.instagram.com")
            "calendar" in text -> open("content://com.android.calendar/time/" +
                System.currentTimeMillis())
            "whatsapp" in text -> openWhatsApp()
            else -> toast("Samajh nahi aaya: $text", "samajh")
        }
    }

    private fun openYouTube(text: String) {
        // Command wale lafz hata kar sirf search wali baat rakhein
        val query = text.replace(Regex("\\b(youtube|kholo|chalao|lagao|karo|open|play|par|pe|per|on)\\b"), " ")
            .replace(Regex("\\s+"), " ").trim()
        open(if (query.isEmpty()) "https://www.youtube.com"
             else "https://www.youtube.com/results?search_query=" + Uri.encode(query))
    }

    private fun messageContact(name: String, message: String) {
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return askContacts.launch(Manifest.permission.READ_CONTACTS)

        val found = linkedMapOf<String, String>() // number -> naam
        contentResolver.query(
            Phone.CONTENT_URI,
            arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER),
            "${Phone.DISPLAY_NAME} LIKE ?", arrayOf("%$name%"), null
        )?.use {
            while (it.moveToNext()) {
                var n = it.getString(1).filter { c -> c.isDigit() || c == '+' }
                if (n.startsWith("00")) n = n.drop(2)
                else if (n.startsWith("0")) n = "92" + n.drop(1) // Pakistan
                found[n.removePrefix("+")] = it.getString(0)
            }
        }
        if (found.isEmpty()) return toast("$name contacts me nahi mila", "nahi_mila")

        // Ghalat bande ko msg na jaye, is liye aap chunein
        val numbers = found.keys.toList()
        val labels = numbers.map { "${found[it]}  +$it" }.toTypedArray()
        playNext("kis_ko")
        say("Kis ko bhejna hai?")
        AlertDialog.Builder(this)
            .setTitle("Kis ko bhejna hai?")
            .setItems(labels) { _, i ->
                open("https://wa.me/${numbers[i]}?text=${Uri.encode(message)}")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun openWhatsApp() {
        val intent = packageManager.getLaunchIntentForPackage("com.whatsapp")
            ?: packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        if (intent != null) startActivity(intent) else toast("WhatsApp installed nahi")
    }

    private fun open(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (e: Exception) { toast("Ye nahi khul saka") }
    }

    private var player: MediaPlayer? = null
    private var tts: TextToSpeech? = null

    // Pyari baatein: (sunne wale lafz, awaaz ki file, jawab)
    private val baatein = listOf(
        Triple("college|kalij", "college",
            "آج آپ پنجاب کالج گئے تھے؟ دن کیسا رہا؟"),
        Triple("udaas|udas|sad|dukhi|rona", "udaas",
            "کیا ہوا جان؟ میں سن رہی ہوں۔ دل کی بات بتائیے، اور کسی اپنے سے بھی ضرور بات کیجیے۔"),
        Triple("thak|thaka|thaki|thakan|thakawat|tired", "thak", "آج بہت تھک گئے ہیں؟ تھوڑا آرام کر لیجیے۔"),
        Triple("love|pyar|pyaar|pyara|pyari", "pyar", "آپ کی یہ بات بہت پیاری لگی، جان۔"),
        Triple("kaisi ho|kaise ho|how are you", "haal", "میں ٹھیک ہوں۔ آپ بتائیے، آپ کا دن کیسا رہا؟"),
        Triple("pari", "pari", "آج اپنی پری جی سے بات ہوئی؟ کیسی تھیں وہ؟ ان کا بہت خیال رکھا کیجیے، وہ تو ایک حور ہیں۔")
    )

    private fun baat(text: String): Boolean {
        val b = baatein.firstOrNull { Regex("\\b(?:${it.first})\\b").containsMatchIn(text) } ?: return false
        say(b.third)
        // MP3 ho to wohi, warna phone ki awaaz
        if (resources.getIdentifier(b.second, "raw", packageName) != 0) play(b.second)
        else tts?.speak(b.third, TextToSpeech.QUEUE_FLUSH, null, b.second)
        return true
    }

    // res/raw ki MP3 chalata hai; file na ho to chup rehta hai
    private fun play(name: String) {
        val id = resources.getIdentifier(name, "raw", packageName)
        if (id == 0) return
        player?.release()
        player = MediaPlayer.create(this, id)
        player?.start()
    }

    // Pehli awaaz chal rahi ho to us ke khatam hone par chalata hai
    private fun playNext(name: String) {
        val current = player
        if (current != null && current.isPlaying) current.setOnCompletionListener { play(name) }
        else play(name)
    }

    override fun onDestroy() {
        player?.release()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun toast(msg: String, sound: String? = null) {
        say(msg)
        sound?.let { playNext(it) }
    }
}
