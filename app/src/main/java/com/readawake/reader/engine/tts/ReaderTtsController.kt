package com.readawake.reader.engine.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TtsPlaybackState {
    IDLE,
    PLAYING,
    PAUSED
}

data class TtsUiState(
    val playbackState: TtsPlaybackState = TtsPlaybackState.IDLE,
    val isReady: Boolean = false,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 0,
    val speechRate: Float = 1.0f,
    val errorMessage: String? = null
)

class ReaderTtsController(
    context: Context,
    private val onCompletedAllChunks: () -> Unit = {}
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isShutdown = false

    private val generation = AtomicLong(0L)
    private var chunks: List<String> = emptyList()
    private var currentIndex: Int = 0
    private var pendingSpeak: Pair<List<String>, Int>? = null

    private val _uiState = MutableStateFlow(TtsUiState())
    val uiState: StateFlow<TtsUiState> = _uiState.asStateFlow()

    init {
        tts = TextToSpeech(appContext, this)
    }

    override fun onInit(status: Int) {
        if (isShutdown) return
        val engine = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            _uiState.update {
                it.copy(
                    isReady = false,
                    playbackState = TtsPlaybackState.IDLE,
                    errorMessage = "Text-to-Speech engine is unavailable on this device."
                )
            }
            return
        }

        val defaultLocale = Locale.getDefault()
        val langResult = engine.setLanguage(defaultLocale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA ||
            langResult == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            engine.setLanguage(Locale.US)
        }

        engine.setSpeechRate(_uiState.value.speechRate)
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    handleUtteranceDone(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    handleUtteranceError(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    handleUtteranceError(utteranceId)
                }
            }
        )

        isInitialized = true
        _uiState.update { it.copy(isReady = true, errorMessage = null) }

        val pending = pendingSpeak
        pendingSpeak = null
        if (pending != null) {
            playChunks(pending.first, pending.second, _uiState.value.speechRate)
        }
    }

    fun playChunks(newChunks: List<String>, startIndex: Int = 0, rate: Float = _uiState.value.speechRate) {
        if (isShutdown) return
        if (newChunks.isEmpty()) {
            _uiState.update {
                it.copy(
                    playbackState = TtsPlaybackState.IDLE,
                    errorMessage = "No readable text found on this page."
                )
            }
            return
        }

        val clampedRate = rate.coerceIn(0.75f, 2.0f)
        val safeStart = startIndex.coerceIn(0, newChunks.lastIndex)

        if (!isInitialized) {
            pendingSpeak = newChunks to safeStart
            _uiState.update {
                it.copy(
                    speechRate = clampedRate,
                    totalChunks = newChunks.size,
                    currentChunkIndex = safeStart,
                    playbackState = TtsPlaybackState.PLAYING,
                    errorMessage = null
                )
            }
            return
        }

        chunks = newChunks
        currentIndex = safeStart
        _uiState.update {
            it.copy(
                speechRate = clampedRate,
                totalChunks = newChunks.size,
                currentChunkIndex = safeStart,
                playbackState = TtsPlaybackState.PLAYING,
                errorMessage = null
            )
        }
        tts?.setSpeechRate(clampedRate)
        speakCurrentChunk()
    }

    fun pause() {
        if (_uiState.value.playbackState != TtsPlaybackState.PLAYING) return
        generation.incrementAndGet()
        tts?.stop()
        _uiState.update { it.copy(playbackState = TtsPlaybackState.PAUSED) }
    }

    fun resume() {
        if (chunks.isEmpty() || _uiState.value.playbackState != TtsPlaybackState.PAUSED) return
        _uiState.update { it.copy(playbackState = TtsPlaybackState.PLAYING) }
        speakCurrentChunk()
    }

    fun stop() {
        pendingSpeak = null
        generation.incrementAndGet()
        tts?.stop()
        currentIndex = 0
        _uiState.update {
            it.copy(
                playbackState = TtsPlaybackState.IDLE,
                currentChunkIndex = 0
            )
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.75f, 2.0f)
        _uiState.update { it.copy(speechRate = clamped) }
        tts?.setSpeechRate(clamped)
        if (_uiState.value.playbackState == TtsPlaybackState.PLAYING && isInitialized) {
            speakCurrentChunk()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun speakCurrentChunk() {
        val engine = tts ?: return
        if (!isInitialized || isShutdown) return
        if (currentIndex !in chunks.indices) {
            _uiState.update {
                it.copy(playbackState = TtsPlaybackState.IDLE, currentChunkIndex = 0)
            }
            onCompletedAllChunks()
            return
        }

        val gen = generation.incrementAndGet()
        val utteranceId = "${gen}_$currentIndex"
        _uiState.update {
            it.copy(
                currentChunkIndex = currentIndex,
                totalChunks = chunks.size,
                playbackState = TtsPlaybackState.PLAYING
            )
        }
        engine.speak(chunks[currentIndex], TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    private fun handleUtteranceDone(utteranceId: String?) {
        if (isShutdown || utteranceId == null) return
        val expectedGen = generation.get()
        if (!utteranceId.startsWith("${expectedGen}_")) return

        val next = currentIndex + 1
        if (next < chunks.size) {
            currentIndex = next
            speakCurrentChunk()
        } else {
            currentIndex = 0
            _uiState.update {
                it.copy(playbackState = TtsPlaybackState.IDLE, currentChunkIndex = 0)
            }
            onCompletedAllChunks()
        }
    }

    private fun handleUtteranceError(utteranceId: String?) {
        if (isShutdown || utteranceId == null) return
        val expectedGen = generation.get()
        if (!utteranceId.startsWith("${expectedGen}_")) return
        _uiState.update {
            it.copy(
                playbackState = TtsPlaybackState.IDLE,
                errorMessage = "Text-to-Speech encountered an audio error."
            )
        }
    }

    fun shutdown() {
        isShutdown = true
        pendingSpeak = null
        generation.incrementAndGet()
        runCatching { tts?.stop() }
        runCatching { tts?.shutdown() }
        tts = null
    }
}
