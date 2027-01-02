package com.marjan.assistant

/** Khamoshi me Marjan khud baat chherti hai. Sawal yahin likhe hain, AI ka kharcha nahi. */
object Baatein {
    private val sawal = listOf(
        "آج کا دن کیسا گزر رہا ہے؟",
        "کھانا کھا لیا آپ نے؟",
        "پانی پیا کافی دیر سے؟",
        "آج کون سا کام سب سے ضروری ہے؟",
        "کوئی لطیفہ سنیں گے؟",
        "آج کوئی اچھی بات ہوئی؟",
        "کسی کو فون یا میسج کرنا رہتا تو نہیں؟",
        "سر تھک تو نہیں گئے؟ تھوڑا آرام کر لیجیے۔",
        "کوئی گانا لگا دوں؟",
        "آج کل کیا نیا سیکھ رہے ہیں؟",
        "کل کے لیے کوئی یاد دہانی لگانی ہے؟",
        "چھٹی ملے تو کہاں گھومنے جائیں گے؟")
    private var bag = emptyList<String>()

    /** sab sawal ek ek bar, phir nayi tarteeb */
    fun next(): String {
        if (bag.isEmpty()) bag = sawal.shuffled()
        return bag.first().also { bag = bag.drop(1) }
    }
}
