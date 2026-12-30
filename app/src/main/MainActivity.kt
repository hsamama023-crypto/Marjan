package com.marjan.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.speech.RecognizerIntent
import android.widget.Button
import android.widget.Toast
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
        val text = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.lowercase() ?: return@registerForActivityResult
        run(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val button = Button(this).apply { this.text = "🎤 Bolo" }
        button.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                // en-IN se Roman likhai aati hai, jo contact names se match hoti hai
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
            try { listen.launch(intent) }
            catch (e: Exception) { toast("Speech recognition nahi mili") }
        }
        setContentView(button)
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) askContacts.launch(Manifest.permission.READ_CONTACTS)
    }

    private fun run(text: String) {
        // Misal: "Ali ko message main aa raha hu"
        val msg = Regex("(.+?) ko (?:message|msg) (.+)").find(text)
        when {
            msg != null -> messageContact(msg.groupValues[1].trim(), msg.groupValues[2])
            "youtube" in text -> open("https://www.youtube.com/results?search_query=" +
                Uri.encode(text.replace(Regex("youtube|kholo|chalao"), "").trim()))
            "instagram" in text -> open("https://www.instagram.com")
            "calendar" in text -> open("content://com.android.calendar/time/" +
                System.currentTimeMillis())
            "whatsapp" in text -> openWhatsApp()
            else -> toast("Samajh nahi aaya: $text")
        }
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
        if (found.isEmpty()) return toast("$name contacts me nahi mila")

        // Ghalat bande ko msg na jaye, is liye aap chunein
        val numbers = found.keys.toList()
        val labels = numbers.map { "${found[it]}  +$it" }.toTypedArray()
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

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
