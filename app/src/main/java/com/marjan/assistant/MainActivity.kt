package com.marjan.assistant

import android.Manifest
import android.app.KeyguardManager
import android.view.View
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : AppCompatActivity(), Ui {

    private lateinit var web: WebView
    private var ready = false
    private var greet = false

    private var picked: ((Uri) -> Unit)? = null
    private var picking = false
    private val opener = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        picking = false
        if (uri != null) picked?.invoke(uri)
    }

    fun pick(types: Array<String>, then: (Uri) -> Unit) {
        picked = then
        picking = true
        opener.launch(types)
    }

    private var saved: ((Uri) -> Unit)? = null
    private val creator = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        picking = false
        if (uri != null) saved?.invoke(uri)
    }

    fun create(name: String, then: (Uri) -> Unit) {
        saved = then
        picking = true
        creator.launch(name)
    }

    private var shot: ((Uri) -> Unit)? = null
    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        picking = false
        if (ok) shot?.invoke(photoUri())
    }

    private fun photoUri(): Uri {
        val dir = java.io.File(cacheDir, "share").apply { mkdirs() }
        return androidx.core.content.FileProvider.getUriForFile(this, "$packageName.files", java.io.File(dir, "photo.jpg"))
    }

    /** phone ka camera app (CAMERA permission ki zaroorat nahi) */
    fun shoot(then: (Uri) -> Unit) {
        shot = then
        picking = true
        try { camera.launch(photoUri()) } catch (_: Exception) {
            picking = false
            toast("Camera app nahi mili")
        }
    }

    private val ask = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (!granted(Manifest.permission.RECORD_AUDIO)) toast("Mic ki permission zaroori hai")
        startWakeService()
        pushSettings()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Marjan.init(this)
        greet = savedInstanceState == null
        Marjan.agent = { name -> js("ui.agent&&ui.agent(${q(name)})") }
        Mood.onChange = { js("ui.mood&&ui.mood(${q(Mood.label)},${Mood.percent})") }
        web = WebView(this)
        web.setBackgroundColor(0xFF01060D.toInt())
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            // App ke andar koi bahar ka page nahi khulta
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
        }
        web.addJavascriptInterface(Bridge(), "Android")
        web.addJavascriptInterface(Pro(this), "Pro")
        web.loadUrl("file:///android_asset/index.html")
        setContentView(web)
        if (savedInstanceState == null) { takeShare(intent); takeSay(intent) }

        val wanted = mutableListOf(
            Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE, Manifest.permission.SEND_SMS)
        if (Build.VERSION.SDK_INT >= 33) wanted.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = wanted.filterNot { granted(it) }
        if (missing.isNotEmpty() && savedInstanceState == null) ask.launch(missing.toTypedArray())
    }

    /** voice note: app se chuni hui ya WhatsApp se share ki hui */
    fun voiceNote(uri: Uri) {
        val mime = contentResolver.getType(uri)?.substringBefore(';') ?: "audio/ogg"
        val name = Marjan.userName
        Marjan.external("🎧 Voice note", "وائس نوٹ سمجھ نہیں آیا۔ Gemini key اور نیٹ چیک کریں۔") {
            val bytes = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
            if (bytes.size > 10_000_000) "یہ آڈیو بہت بڑی ہے" else Media.ask(Marjan.geminiKey, bytes, mime,
                "Tum Marjan ho. Ye voice note $name ne sunaya hai. Urdu script me batao us me kya kaha gaya, phir chhota sa mashwara ya jawab do. Markdown mat likho.")
        }
    }

    private var shared: Uri? = null
    private var toSay: String? = null

    var unlocked = false
    private var unlocking = false
    private val unlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        unlocking = false
        if (it.resultCode == RESULT_OK) {
            unlocked = true
            web.visibility = View.VISIBLE
        } else finish()
    }

    private var owner: ((Boolean) -> Unit)? = null
    private val confirm = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        unlocking = false
        picking = false
        owner?.invoke(it.resultCode == RESULT_OK)
    }

    /** PIN bhool jane par phone ke apne lock se tasdeeq */
    fun confirmOwner(then: (Boolean) -> Unit) {
        @Suppress("DEPRECATION")
        val screen = (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
            .createConfirmDeviceCredentialIntent("Marjan PRO", "Settings ka PIN hatane ke liye") ?: return then(false)
        owner = then
        unlocking = true
        picking = true
        confirm.launch(screen)
    }

    private fun checkLock() {
        if (unlocked || unlocking || !Persona.prefs(this).getBoolean("lock", false)) return
        @Suppress("DEPRECATION")
        val screen = (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager)
            .createConfirmDeviceCredentialIntent("Marjan PRO", "App kholne ke liye") ?: return
        unlocking = true
        web.visibility = View.INVISIBLE
        unlock.launch(screen)
    }

    /** notification ya alarm se aaya hua jumla */
    private fun takeSay(intent: Intent?) {
        if (intent?.getBooleanExtra("mic", false) == true) {
            // home screen widget se: app khulte hi sunna shuru
            intent.removeExtra("mic")
            greet = false
            web.postDelayed({ js("window.skipIntro&&skipIntro()"); Marjan.listen() }, 900)
            return
        }
        val text = intent?.getStringExtra("say") ?: return
        val alarm = intent.getBooleanExtra("alarm", false)
        intent.removeExtra("say")
        if (alarm && Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        toSay = if (alarm) "اٹھ جائیے ${Marjan.userName} Sir! $text" else text
        if (ready) sayPending()
    }

    private fun sayPending() {
        val text = toSay ?: return
        toSay = null
        greet = false
        web.postDelayed({ js("window.skipIntro&&skipIntro()"); Marjan.say(text) }, 600)
    }

    private fun takeShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("audio/") != true) return
        @Suppress("DEPRECATION")
        shared = intent.getParcelableExtra(Intent.EXTRA_STREAM)
        intent.action = null
        if (ready) askShare()
    }

    private fun askShare() {
        val uri = shared ?: return
        shared = null
        AlertDialog.Builder(this)
            .setMessage("Ye audio jawab ke liye Google Gemini ko bheji jayegi. Bhejein?")
            .setPositiveButton("Haan") { _, _ -> voiceNote(uri) }
            .setNegativeButton("Nahi", null)
            .show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeShare(intent)
        takeSay(intent)
    }

    private fun granted(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    override fun onResume() {
        super.onResume()
        checkLock()
        Marjan.appUi = this
        Marjan.setVisible(true)
        startWakeService()
        pushSettings()
    }

    override fun onPause() {
        Marjan.setVisible(false)
        super.onPause()
    }

    override fun onDestroy() {
        if (Marjan.appUi === this) Marjan.appUi = null
        web.destroy()
        super.onDestroy()
    }

    private fun startWakeService() {
        if (!Marjan.wakeEnabled || !granted(Manifest.permission.RECORD_AUDIO)) return
        try { ContextCompat.startForegroundService(this, Intent(this, VoiceService::class.java)) }
        catch (_: Exception) { toast("Background service shuru nahi hui") }
    }

    fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    override fun onStop() {
        // secret chat app se nikalte hi mit jati hai
        if (!picking && !isChangingConfigurations && Chats.dropSecret(this)) {
            Marjan.reload()
            js("Chat.reload()")
        }
        if (!picking && !unlocking && !isChangingConfigurations) unlocked = false
        super.onStop()
    }

    fun js(code: String) {
        if (ready) web.evaluateJavascript(code, null)
    }

    private fun q(s: String) = JSONObject.quote(s)

    override fun onState(state: String) {
        js("ui.state(${q(state)})")
        if (state == "speaking" && ready) pushLists()
    }
    override fun onChat(who: String, text: String) = js("ui.chat(${q(who)},${q(text)})")
    override fun onPartial(text: String) = js("ui.partial(${q(text)})")
    override fun onOptions(options: List<String>) = js("ui.options(${JSONArray(options)})")
    override fun onSession(open: Boolean) {}

    private fun pushLists() {
        val o = JSONObject()
            .put("memory", JSONArray(Marjan.items("memory")))
            .put("tasks", JSONArray(Marjan.items("tasks")))
            .put("orders", JSONArray(Marjan.items("orders")))
            .put("reminders", Reminders.count(this))
        js("ui.lists($o)")
    }

    private fun pushSettings() {
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        // key wapas page ko nahi bhejte, sirf itna ke save hai ya nahi
        val o = JSONObject()
            .put("gemini", Marjan.geminiKey.isNotEmpty())
            .put("eleven", Marjan.elevenKey.isNotEmpty())
            .put("groq", Marjan.groqKey.isNotEmpty())
            .put("elevenon", Marjan.elevenOn)
            .put("wake", Marjan.wakeEnabled)
            .put("clap", Marjan.clapWake)
            .put("cloud", Sync.enabled(this))
            .put("hue", Kirdar.current(this).hue)
            .put("namazfix", JSONArray(Persona.prefs(this).getString("namazfix", "[]")))
            .put("name", Marjan.userName)
            .put("city", Marjan.city)
            .put("overlay", Settings.canDrawOverlays(this))
            .put("autosend", Marjan.autoSend && Marjan.canAutoSend())
            .put("notes", NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName))
            .put("callnames", Marjan.callNames && granted(Manifest.permission.READ_PHONE_STATE) && granted(Manifest.permission.READ_CALL_LOG))
            .put("battery", power.isIgnoringBatteryOptimizations(packageName))
        js("ui.settings($o)")
    }

    private fun openSettingsPage(action: String) {
        val own = Uri.parse("package:$packageName")
        try { startActivity(Intent(action, own)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, own)) }
    }

    @Suppress("DEPRECATION")
    private fun buzz() {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
        else v.vibrate(45)
    }

    inner class Bridge {
        private fun ui(block: () -> Unit) = runOnUiThread(block)

        @JavascriptInterface
        fun ready() = ui {
            this@MainActivity.ready = true
            js("Chat.reload()")
            onState(Marjan.state)
            pushLists()
            pushSettings()
            if (shared != null) { greet = false; askShare() }
            sayPending()
            if (greet) { greet = false; Marjan.greet() }
        }

        @JavascriptInterface
        fun mic() = ui {
            buzz()
            if (!granted(Manifest.permission.RECORD_AUDIO)) ask.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            else Marjan.toggleMic()
        }

        @JavascriptInterface
        fun quick(kind: String) = ui { buzz(); Marjan.quick(kind) }

        @JavascriptInterface
        fun send(text: String) = ui { Marjan.handle(text) }

        @JavascriptInterface
        fun clearChat() = ui { Marjan.clearChat() }

        @JavascriptInterface
        fun lists() = ui { pushLists() }

        @JavascriptInterface
        fun remove(key: String, index: Int) = ui {
            if (key == "memory" || key == "tasks" || key == "orders") Marjan.removeItem(key, index)
            pushLists()
        }

        @JavascriptInterface
        fun saveKeys(gemini: String, eleven: String, groq: String) = ui {
            // khali box purani key ko nahi mitata
            if (gemini.isNotBlank()) Marjan.geminiKey = gemini.trim()
            if (eleven.isNotBlank()) Marjan.elevenKey = eleven.trim()
            if (groq.isNotBlank()) Marjan.groqKey = groq.trim()
            pushSettings()
            toast("Keys save ho gayin")
        }

        @JavascriptInterface
        fun clearKeys() = ui {
            Marjan.geminiKey = ""
            Marjan.elevenKey = ""
            Marjan.groqKey = ""
            pushSettings()
        }

        @JavascriptInterface
        fun setWake(on: Boolean) = ui {
            Marjan.wakeEnabled = on
            if (on) {
                if (!granted(Manifest.permission.RECORD_AUDIO)) ask.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                else startWakeService()
                if (!Settings.canDrawOverlays(this@MainActivity)) openSettingsPage(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            } else {
                stopService(Intent(this@MainActivity, VoiceService::class.java))
            }
            pushSettings()
        }

        @JavascriptInterface
        fun setClap(on: Boolean) = ui {
            Marjan.clapWake = on
            startWakeService() // notification ka matan taaza
            pushSettings()
        }

        @JavascriptInterface
        fun laptop() = ui { Laptop.start(this@MainActivity) }

        @JavascriptInterface
        fun duaaDash() = ui {
            val messages = Chats.messages(this@MainActivity, Chats.current(this@MainActivity).getString("id"))
            val day = java.text.SimpleDateFormat("EEE", java.util.Locale.ENGLISH)
            val week = JSONArray()
            for (back in 6 downTo 0) {
                val label = day.format(java.util.Date(System.currentTimeMillis() - back * 86_400_000L))
                val count = messages.count { it.optString("w") == "you" && day.format(java.util.Date(it.optLong("at"))) == label &&
                    System.currentTimeMillis() - it.optLong("at") < 7 * 86_400_000L }
                week.put(JSONArray().put(label).put(count))
            }
            val extra = Persona.prefs(this@MainActivity)
            js("ui.dash(${JSONObject().put("weather", extra.getString("weather", "")).put("namaz", Kaam.namaz(this@MainActivity))
                .put("level", Kirdar.level(this@MainActivity)).put("stage", Kirdar.stage(this@MainActivity)).put("days", Kirdar.days(this@MainActivity))
                .put("tasks", JSONArray(Marjan.items("tasks"))).put("memory", JSONArray(Marjan.items("memory")))
                .put("reminders", Reminders.count(this@MainActivity)).put("week", week)})")
        }

        @JavascriptInterface
        fun duaaRecalls() = ui { js("ui.recalls(${JSONArray(Marjan.items("memory"))})") }

        @JavascriptInterface
        fun duaaPair() = ui {
            Sync.pairCode(this@MainActivity) { code ->
                js("ui.pair(${q(code.orEmpty())})")
                if (code != null) { Handoff.start(this@MainActivity); startWakeService() }
            }
        }

        @JavascriptInterface
        fun duaaToPc() = ui { Handoff.toPc(this@MainActivity) }

        @JavascriptInterface
        fun duaaCloud(on: Boolean) = ui { Sync.setEnabled(this@MainActivity, on); pushSettings() }

        @JavascriptInterface
        fun duaaForget() = ui { Handoff.stop(); Sync.forget(this@MainActivity) }

        @JavascriptInterface
        fun memoryList() = ui { js("ui.memories(${JSONArray(Marjan.items("memory"))},${Kirdar.level(this@MainActivity)})") }

        @JavascriptInterface
        fun memoryDel(index: Int) = ui { Marjan.removeItem("memory", index); memoryList() }

        @JavascriptInterface
        fun roleList() = ui {
            val list = JSONArray()
            Kirdar.roles.forEach { (id, r) -> list.put(JSONObject().put("id", id).put("name", r.name).put("hue", r.hue)) }
            js("ui.roles($list,${q(Kirdar.id(this@MainActivity))})")
        }

        @JavascriptInterface
        fun roleSet(id: String) = ui {
            Kirdar.set(this@MainActivity, id)
            pushSettings()
            Marjan.say(Kirdar.current(this@MainActivity).hello)
        }

        @JavascriptInterface
        fun namazSet(json: String) = ui {
            Persona.prefs(this@MainActivity).edit().putString("namazfix", JSONArray(json).toString()).apply()
            toast("Namaz ke waqt save ho gaye")
        }

        @JavascriptInterface
        fun screenPermission() = ui { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        @JavascriptInterface
        fun overlayPermission() = ui { openSettingsPage(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }

        @JavascriptInterface
        fun batteryPermission() = ui {
            try { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
            catch (_: Exception) { openSettingsPage(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
        }

        @JavascriptInterface
        fun setEleven(on: Boolean) = ui { Marjan.elevenOn = on; pushSettings() }

        @JavascriptInterface
        fun setAutoSend(on: Boolean) = ui {
            Marjan.autoSend = on
            if (on && !Marjan.canAutoSend()) {
                toast("Marjan PRO ko Accessibility me ON karein")
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            pushSettings()
        }

        @JavascriptInterface
        fun notesPermission() = ui { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }

        @JavascriptInterface
        fun setCallNames(on: Boolean) = ui {
            Marjan.callNames = on
            val need = arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG)
            if (on && !need.all { granted(it) }) ask.launch(need)
            if (on && !Marjan.wakeEnabled) toast("Is ke liye \"Marjan\" popup bhi ON rakhein")
            pushSettings()
        }

        @JavascriptInterface
        fun ask(label: String, prompt: String) = ui { Marjan.askAI(label, prompt) }

        @JavascriptInterface
        fun say(text: String) = ui { Marjan.say(text) }

        @JavascriptInterface
        fun report(extra: String) = ui { Marjan.report(extra) }

        @JavascriptInterface
        fun addOrder(text: String) = ui { Marjan.addOrder(text); pushLists() }

        @JavascriptInterface
        fun saveProfile(name: String, city: String) = ui {
            if (name.isNotBlank()) Marjan.userName = name.trim()
            if (city.isNotBlank()) Marjan.city = city.trim()
            pushSettings()
            toast("Save ho gaya")
        }

        @JavascriptInterface
        fun copy(text: String) = ui {
            (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Marjan", text))
            toast("Copy ho gaya")
        }

        @JavascriptInterface
        fun testVoice() = ui { Marjan.speak("اسلام علیکم، میں مرجان ہوں۔") }
    }
}
