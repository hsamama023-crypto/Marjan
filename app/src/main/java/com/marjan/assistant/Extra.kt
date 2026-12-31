package com.marjan.assistant

import android.content.Context

/** Maze aur Extra ke awaaz wale commands */
object Extra {
    fun command(c: Context, said: String, t: String): Boolean = playlist(c, said, t)

    private fun playlist(c: Context, said: String, t: String): Boolean {
        if (Regex("^(gana|gaana|music|playlist|گانا|میوزک|پلے لسٹ) ?(band|bnd|roko|stop|بند|روکو)( karo| kar do| کرو| کر دو)?$").matches(t)) {
            Music.stop()
            Marjan.answer(said, "گانا بند کر دیا۔")
            return true
        }
        Regex("^(.+?) (?:playlist|پلے لسٹ) (?:me|mein|میں) (?:save|add|daal|dal|سیو|ایڈ|ڈال)(?: karo| kar do| do| کرو| کر دو| دو)?$").find(t)?.let {
            val name = it.groupValues[1].removePrefix("gana ").removePrefix("گانا ").trim()
            Persona.add(c, "songs", org.json.JSONObject().put("name", name))
            Marjan.answer(said, "$name پلے لسٹ میں سیو کر دیا۔ یہ یوٹیوب سے چلے گا۔")
            return true
        }
        if (Regex("^(agla|next|اگلا) (gana|gaana|song|گانا).*").matches(t)) {
            Marjan.play(said, "اگلا گانا۔") { if (!Music.next(c)) Marjan.say("پلے لسٹ میں اور کوئی فائل نہیں۔") }
            return true
        }
        val all = Regex("^(meri |میری )?(playlist|پلے لسٹ|gana|gaana|گانا)( chalao| chala do| sunao| bajao| چلاؤ| چلا دو| سناؤ| بجاؤ)$").matches(t)
        var index = -1
        if (all) index = Music.nextLocal(c, 0).takeIf { it >= 0 } ?: if (Music.songs(c).isEmpty()) -1 else 0
        else Regex("^(?:gana |گانا )?(.+?) (?:chalao|chala do|bajao|sunao|چلاؤ|چلا دو|بجاؤ|سناؤ)$").find(t)?.let {
            index = Music.find(c, it.groupValues[1])
        }
        if (index < 0) {
            if (!all) return false
            Marjan.answer(said, "آپ کی پلے لسٹ خالی ہے۔ مزے والے حصے میں پلے لسٹ کھول کر گانے ڈالیں۔")
            return true
        }
        val song = Music.songs(c)[index]
        val name = song.getString("name")
        if (song.has("uri")) Marjan.play(said, "$name چلا رہی ہوں۔") {
            if (!Music.play(c, index)) Marjan.say("یہ فائل نہیں چلی۔ دوبارہ پلے لسٹ میں ڈالیں۔")
        }
        else Marjan.openSong(said, name)
        return true
    }
}
