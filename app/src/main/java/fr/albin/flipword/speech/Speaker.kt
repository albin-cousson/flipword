package fr.albin.flipword.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Offline pronunciation through the phone's text-to-speech engine (British English, else US). */
class Speaker(context: Context) {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) ready = setLanguage()
    }

    private fun setLanguage(): Boolean {
        for (locale in listOf(Locale.UK, Locale.US, Locale.ENGLISH)) {
            val r = tts.setLanguage(locale)
            if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) return true
        }
        return false
    }

    val available: Boolean get() = ready

    fun speak(text: String) {
        if (!ready) return
        tts.setSpeechRate(0.9f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }

    fun shutdown() = tts.shutdown()
}
