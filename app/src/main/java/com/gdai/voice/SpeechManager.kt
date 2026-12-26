package com.gdai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class SpeechManager(
    private val context: Context,
    private val onResult: (String) -> Unit,
    private val onError: (String) -> Unit,
    private val onStateChange: (Boolean) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null

    fun startListening(languageTag: String = "km-KH") {
        stopListening()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("ទូរស័ព្ទនេះមិនទាន់គាំទ្រ Speech Recognition ទេ")
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = onStateChange(true)
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() = onStateChange(false)

                override fun onError(error: Int) {
                    onStateChange(false)
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH ->
                            if (languageTag == "km-KH")
                                "អត់ឮសំឡេងខ្មែរច្បាស់ទេ សូមសាកនិយាយម្ដងទៀត ឬប្ដូរទៅ EN"
                            else
                                "Didn't catch that. Please tap the orb and try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            if (languageTag == "km-KH") "អស់ម៉ោងរង់ចាំសំឡេង សូមចុចនិយាយម្ដងទៀត"
                            else "No speech detected. Try again."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "អត់មានអ៊ីនធឺណិត ឬសេវាខ្សោយ"
                        SpeechRecognizer.ERROR_AUDIO ->
                            "មានបញ្ហាជាមួយ Microphone"
                        else -> "Voice error ($error)"
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    onStateChange(false)
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull()?.trim()
                    if (!text.isNullOrEmpty()) {
                        onResult(text)
                    } else {
                        onError("អត់ឮសំឡេងច្បាស់ទេ សូមសាកម្ដងទៀត")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        onStateChange(true)
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
            onStateChange(false)
        }
    }
}
