package com.projectzero.companion

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/** No fallback to online recognition; system language availability varies by device. */
class VoiceIO(private val context: Context, private val status: (String) -> Unit) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var offlineVoice = false
    private var closed = false
    private var generation = 0
    init {
        tts = TextToSpeech(context) { result ->
            if (!closed && result == TextToSpeech.SUCCESS) {
                val engine = tts
                val voice = engine?.voices?.filter { it.locale.language == "ta" && !it.isNetworkConnectionRequired }
                    ?.maxByOrNull { it.quality }
                if (voice != null && engine != null) {
                    offlineVoice = engine.setVoice(voice) == TextToSpeech.SUCCESS
                }
                if (!offlineVoice) status("Offline Tamil TTS voice not installed; text output remains available.")
            }
        }
    }
    fun listen(onText: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            status("On-device recognizer unavailable. Use text or install a local Tamil speech model.")
            return
        }
        try {
            tts?.stop()
            val token = ++generation
            recognizer?.destroy()
            val r = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = r
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { if(token == generation) status("Listening offline…") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { if(token == generation) status("Processing…") }
                override fun onError(error: Int) { if(token == generation) status("Tamil recognition unavailable/error $error. Use text; no cloud fallback.") }
                override fun onResults(results: Bundle?) {
                    if(token != generation) return
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (text.isNullOrBlank()) status("No speech recognized.") else {
                        onText(text); status("Transcript ready. Review before sending.")
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType:Int, params: Bundle?) {}
            })
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ta-IN")
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
            })
        } catch(e: Exception) { status("Offline voice could not start; use text.") }
    }
    fun speak(text: String) {
        if (offlineVoice) {
            if (tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"zero-reply") != TextToSpeech.SUCCESS)
                status("Tamil voice failed; read the text response.")
        } else status("Offline Tamil voice unavailable.")
    }
    fun close() { closed = true; generation++; recognizer?.destroy(); tts?.stop(); tts?.shutdown() }
}
