package com.example.companion

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class VoiceEngineUiState(
    val voiceState: VoiceState = VoiceState.IDLE,
    val isMuted: Boolean = false,
    val handsFreeEnabled: Boolean = false,
    val preset: VoicePreset = VoicePreset.FRIENDLY,
    val pitch: Float = VoicePreset.FRIENDLY.pitch,
    val rate: Float = VoicePreset.FRIENDLY.rate,
    val ttsAvailable: Boolean = false,
    val sttAvailable: Boolean = false,
    val partialTranscript: String = "",
    val lastSpokenText: String = "",
    val statusNotice: String? = null
)

/**
 * Unified real Android Speech-to-Text + Text-to-Speech engine with live voice style conversion
 * (preset, pitch, rate), mute control, utterance state tracking, and graceful fallbacks.
 */
class VoiceEngine(
    context: Context,
    private val onSpeechResult: (String) -> Unit
) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(
        VoiceEngineUiState(
            sttAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }.getOrDefault(false)
        )
    )
    val state: StateFlow<VoiceEngineUiState> = _state.asStateFlow()

    init {
        initTts()
        initStt()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                val ready = status == TextToSpeech.SUCCESS
                if (ready) {
                    tts?.language = Locale.getDefault()
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _state.update {
                                it.copy(voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.SPEAKING)
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            _state.update {
                                it.copy(voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _state.update {
                                it.copy(voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE)
                            }
                        }
                    })
                }
                _state.update {
                    it.copy(
                        ttsAvailable = ready,
                        statusNotice = if (ready) null else "Device Text-to-Speech unavailable — text mode active."
                    )
                }
            }
        }.onFailure {
            _state.update {
                it.copy(
                    ttsAvailable = false,
                    statusNotice = "Voice output unavailable on this device."
                )
            }
        }
    }

    private fun initStt() {
        if (!_state.value.sttAvailable) return
        runCatching {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.update { it.copy(voiceState = VoiceState.LISTENING, partialTranscript = "", statusNotice = null) }
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.update {
                            if (it.voiceState == VoiceState.LISTENING) it.copy(voiceState = VoiceState.THINKING) else it
                        }
                    }

                    override fun onError(error: Int) {
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — tap mic to speak again."
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording issue."
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required for voice input."
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Voice recognition network issue."
                            else -> "Voice input paused."
                        }
                        _state.update {
                            it.copy(
                                voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE,
                                partialTranscript = "",
                                statusNotice = msg
                            )
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        _state.update {
                            it.copy(
                                partialTranscript = "",
                                voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.THINKING,
                                statusNotice = null
                            )
                        }
                        if (text.isNotEmpty()) {
                            onSpeechResult(text)
                        } else {
                            _state.update {
                                it.copy(voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE)
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            _state.update { it.copy(partialTranscript = partial) }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }.onFailure {
            _state.update { it.copy(sttAvailable = false) }
        }
    }

    fun applyPreset(preset: VoicePreset) {
        _state.update {
            it.copy(preset = preset, pitch = preset.pitch, rate = preset.rate)
        }
    }

    fun setPitch(pitch: Float) {
        _state.update { it.copy(pitch = pitch.coerceIn(0.5f, 1.6f)) }
    }

    fun setRate(rate: Float) {
        _state.update { it.copy(rate = rate.coerceIn(0.6f, 1.8f)) }
    }

    fun toggleMute() {
        val nextMuted = !_state.value.isMuted
        if (nextMuted) {
            runCatching { tts?.stop() }
        }
        _state.update {
            it.copy(
                isMuted = nextMuted,
                voiceState = if (nextMuted) VoiceState.MUTED else VoiceState.IDLE
            )
        }
    }

    fun setHandsFree(enabled: Boolean) {
        _state.update { it.copy(handsFreeEnabled = enabled) }
    }

    fun setThinking(thinking: Boolean) {
        _state.update {
            if (it.voiceState == VoiceState.SPEAKING || it.voiceState == VoiceState.LISTENING) it
            else it.copy(
                voiceState = when {
                    thinking -> VoiceState.THINKING
                    it.isMuted -> VoiceState.MUTED
                    else -> VoiceState.IDLE
                }
            )
        }
    }

    fun speak(text: String, forceEvenIfMuted: Boolean = false) {
        val current = _state.value
        speakWithStyle(text, current.pitch, current.rate, forceEvenIfMuted)
    }

    fun speakWithStyle(
        text: String,
        pitch: Float,
        rate: Float,
        forceEvenIfMuted: Boolean = false
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val current = _state.value
        _state.update { it.copy(lastSpokenText = clean) }
        if (current.isMuted && !forceEvenIfMuted) return
        if (!current.ttsAvailable || tts == null) {
            _state.update { it.copy(statusNotice = "TTS engine unavailable — showing text response.") }
            return
        }
        runCatching {
            tts?.setPitch(pitch.coerceIn(0.55f, 1.6f))
            tts?.setSpeechRate(rate.coerceIn(0.65f, 1.7f))
            tts?.speak(clean, TextToSpeech.QUEUE_ADD, null, "companion_${System.currentTimeMillis()}")
            _state.update { it.copy(voiceState = VoiceState.SPEAKING, statusNotice = null) }
        }.onFailure {
            _state.update { it.copy(statusNotice = "Unable to play voice output right now.") }
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        _state.update {
            it.copy(voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE)
        }
    }

    fun startListening() {
        val rec = recognizer
        if (!_state.value.sttAvailable || rec == null) {
            _state.update {
                it.copy(statusNotice = "Speech-to-Text unavailable on this device. Please type your message.")
            }
            return
        }
        runCatching {
            tts?.stop()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            rec.startListening(intent)
        }.onFailure {
            _state.update {
                it.copy(
                    voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE,
                    statusNotice = "Could not start microphone listener."
                )
            }
        }
    }

    fun stopListening() {
        runCatching { recognizer?.stopListening() }
        _state.update {
            it.copy(
                voiceState = if (it.isMuted) VoiceState.MUTED else VoiceState.IDLE,
                partialTranscript = ""
            )
        }
    }

    fun clearNotice() {
        _state.update { it.copy(statusNotice = null) }
    }

    fun release() {
        runCatching { recognizer?.destroy() }
        recognizer = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
