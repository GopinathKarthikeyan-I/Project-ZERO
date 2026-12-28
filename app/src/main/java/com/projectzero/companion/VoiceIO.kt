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

/** Default strictly on-device; system recognition only when explicitly selected. */
class VoiceIO(private val context: Context, private val status: (String) -> Unit, private val listeningState: (Boolean) -> Unit = {}) {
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
                if (voice != null) {
                    offlineVoice = engine.setVoice(voice) == TextToSpeech.SUCCESS
                }
                if (!offlineVoice) status("Offline Tamil TTS voice not installed; text output remains available.")
            }
        }
    }
    fun listen(mode:SpeechMode, onText: (String) -> Unit, onPartial: (String) -> Unit = {}) {
        if (mode.offline && (Build.VERSION.SDK_INT < 31 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context))) {
            status("On-device recognition unavailable. Choose Voice settings or keyboard mic.")
            return
        }
        if(!mode.offline && !SpeechRecognizer.isRecognitionAvailable(context)){status("System speech service unavailable. Use keyboard mic.");return}
        try {
            listeningState(true)
            tts?.stop()
            val token = ++generation
            recognizer?.destroy()
            val r = if(mode.offline) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = r
            r.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { if(token == generation) status(if(mode.offline)"Listening offline…" else "Listening via system speech service…") }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { if(token == generation) status("Processing…") }
                override fun onError(error: Int) { if(token == generation) { listeningState(false); status(SpeechStatus.error(error,mode)) } }
                override fun onResults(results: Bundle?) {
                    if(token != generation) return
                    listeningState(false)
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (text.isNullOrBlank()) status("No speech recognized.") else {
                        status("Transcript ready."); onText(text)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) { if(token==generation) partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(onPartial) }
                override fun onEvent(eventType:Int, params: Bundle?) {}
            })
            r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,mode.language)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,mode.offline)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
            })
        } catch(e: Exception) { listeningState(false); status("Voice could not start. Try voice settings or keyboard mic.") }
    }
    fun requestOfflineModel(mode:SpeechMode) {
        if(Build.VERSION.SDK_INT<33 || !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)){
            status("Offline model download is unavailable on this device.");return
        }
        try{
            ++generation
            recognizer?.destroy()
            val r=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer=r
            val request=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply{
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE,mode.language)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
            }
            r.triggerModelDownload(request)
            status("Model download requested. Availability depends on installed speech service; retry later.")
        }catch(_:Exception){status("Offline model download failed; choose system voice or keyboard mic.")}
    }
    fun stopListening() { try { recognizer?.stopListening();status("Processing speech…") } catch(_:Exception){ cancelListening() } }
    fun cancelListening() { generation++;recognizer?.cancel();listeningState(false);status("Voice input stopped.") }
    fun stopSpeaking() { tts?.stop() }
    fun speak(text: String) {
        if (offlineVoice) {
            if (tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"zero-reply") != TextToSpeech.SUCCESS)
                status("Tamil voice failed; read the text response.")
        } else status("Offline Tamil voice unavailable.")
    }
    fun close() { closed = true; generation++; recognizer?.destroy(); tts?.stop(); tts?.shutdown() }
}
