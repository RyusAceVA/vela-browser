package io.github.velabrowser.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * On-device Text-to-Speech (TTS) audio reader for web pages.
 * 100% local Android TTS — zero cloud calls, supports paragraph skip & speed controls.
 */
@Stable
class PageAudioPlayer(context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var paragraphs: List<String> = emptyList()

    var isVisible by mutableStateOf(false)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var pageTitle by mutableStateOf("")
        private set

    var currentIndex by mutableIntStateOf(0)
        private set

    var totalParagraphs by mutableIntStateOf(0)
        private set

    var speed by mutableFloatStateOf(1.0f)
        private set

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onError(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                if (!isPlaying) return@post
                                if (currentIndex < paragraphs.lastIndex) {
                                    currentIndex += 1
                                    speakCurrent()
                                } else {
                                    isPlaying = false
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    fun startReading(title: String, chunks: List<String>) {
        if (chunks.isEmpty()) return
        paragraphs = chunks
        pageTitle = title
        currentIndex = 0
        totalParagraphs = chunks.size
        isVisible = true
        isPlaying = true
        speakCurrent()
    }

    fun togglePlayPause() {
        if (!isVisible || paragraphs.isEmpty()) return
        if (isPlaying) {
            isPlaying = false
            tts?.stop()
        } else {
            isPlaying = true
            speakCurrent()
        }
    }

    fun nextParagraph() {
        if (currentIndex < paragraphs.lastIndex) {
            currentIndex += 1
            if (isPlaying) speakCurrent()
        }
    }

    fun previousParagraph() {
        if (currentIndex > 0) {
            currentIndex -= 1
            if (isPlaying) speakCurrent()
        }
    }

    fun cycleSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f, 2.0f)
        val nextIdx = (speeds.indexOfFirst { it == speed } + 1) % speeds.size
        speed = speeds[nextIdx]
        tts?.setSpeechRate(speed)
        if (isPlaying) speakCurrent()
    }

    fun stopAndHide() {
        isPlaying = false
        isVisible = false
        tts?.stop()
        paragraphs = emptyList()
        currentIndex = 0
        totalParagraphs = 0
    }

    private fun speakCurrent() {
        if (!ready || paragraphs.isEmpty()) return
        val text = paragraphs.getOrNull(currentIndex) ?: return
        tts?.setSpeechRate(speed)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vela_tts_$currentIndex")
    }

    fun dispose() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
