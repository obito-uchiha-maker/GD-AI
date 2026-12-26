package com.gdai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class TTSManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isReady = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isReady = true
            tts?.language = Locale("km", "KH")
        }
    }

    fun speak(text: String, languageTag: String = "km-KH") {
        if (!isReady) return
        val locale = if (languageTag == "en-US") Locale.US else Locale("km", "KH")
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.US
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "gd_ai_tts")
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
