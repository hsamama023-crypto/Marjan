package com.marjan.assistant

import android.content.Context
import android.os.Handler
import android.os.Looper

/** Ek jumle se kai kaam, screen parhna aur phone dhoondna */
object Routines {
    fun command(c: Context, said: String, t: String): Boolean {
        fun any(vararg phrases: String) = phrases.any { t == it || t.startsWith("$it ") }

        if (any("subah ho gayi", "subah ho gai", "meri routine", "morning routine", "صبح ہو گئی", "میری روٹین")) {
            Thread {
                Kaam.refresh(c) // mausam aur namaz ke waqt
                Handler(Looper.getMainLooper()).post {
                    val messages = NoteService.take()
                    val news = if (messages.isEmpty()) " کوئی نیا میسج نہیں۔" else " نئے میسج: " + messages.joinToString("۔ ")
                    // "note": doosron ke message AI ki history me nahi jate
                    Marjan.speak(Kaam.report(c) + news, "note")
                }
            }.start()
            return true
        }
        if (any("raat ho gayi", "raat ho gai", "sone laga hoon", "sone laga hun", "رات ہو گئی", "سونے لگا ہوں")) {
            Marjan.torchOff()
            Music.stop()
            Marjan.play(said, "شب بخیر ${Marjan.userName} Sir! آپ کی ${Reminders.count(c)} یاد دہانیاں باقی ہیں۔ ٹارچ اور گانا بند ہے۔") {}
            return true
        }
        if (any("ye parho", "yeh parho", "isko parho", "screen parho", "screen parh kar sunao", "ye parh kar sunao",
                "یہ پڑھو", "اسکرین پڑھو", "سکرین پڑھو", "یہ پڑھ کر سناؤ")) {
            val service = SendService.live
            if (service == null) {
                Marjan.answer(said, "اسکرین پڑھنے کے لیے فون کی Accessibility سیٹنگ میں Marjan PRO کو آن کریں۔")
                return true
            }
            val text = service.screenText()
            if (text.isEmpty()) Marjan.answer(said, "اس اسکرین پر پڑھنے کو کچھ نہیں ملا۔")
            else Marjan.readAloud(text)
            return true
        }
        if (any("phone dhoondo", "mera phone kahan hai", "tum kahan ho", "kahan ho", "فون ڈھونڈو", "تم کہاں ہو", "کہاں ہو")) {
            Marjan.findPhone()
            return true
        }
        return false
    }
}
