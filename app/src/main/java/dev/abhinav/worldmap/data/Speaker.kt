package dev.abhinav.worldmap.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * Reads names aloud. Call it from the main thread.
 *
 * The speech engine is a separate app that takes a moment to connect, so it is started by the first
 * request, which is held until the engine answers. If there is no usable engine the request ends in
 * [unavailable], and the next one tries again in case the user has installed one since.
 */
class Speaker(private val context: Context) {

    private data class Request(val id: String, val text: String)

    private var engine: TextToSpeech? = null
    private var engineReady = false
    private var pending: Request? = null

    private val _speakingId = MutableStateFlow<String?>(null)

    /** The id passed to [speak] for the words being spoken now. */
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    private val _unavailable = Channel<Unit>(Channel.CONFLATED)
    val unavailable: Flow<Unit> = _unavailable.receiveAsFlow()

    /** Says [text], cutting off anything already being said. */
    fun speak(id: String, text: String) {
        val request = Request(id, text)
        _speakingId.value = id
        if (engineReady) {
            say(request)
        } else {
            pending = request
            if (engine == null) start()
        }
    }

    fun stop() {
        pending = null
        _speakingId.value = null
        if (engineReady) engine?.stop()
    }

    private fun start() {
        // The callback can run inside this constructor, before `engine` is assigned, when no engine
        // is installed. Posting it makes both cases arrive in the same order.
        engine = TextToSpeech(context) { status ->
            context.mainExecutor.execute { onStarted(status) }
        }
    }

    private fun onStarted(status: Int) {
        val tts = engine ?: return
        val usable = status == TextToSpeech.SUCCESS &&
            tts.setLanguage(Locale.US) >= TextToSpeech.LANG_AVAILABLE
        if (!usable) {
            fail()
            return
        }
        tts.setSpeechRate(SPEECH_RATE)
        tts.setOnUtteranceProgressListener(progressListener)
        engineReady = true
        pending?.let(::say)
        pending = null
    }

    private fun say(request: Request) {
        val result = engine?.speak(request.text, TextToSpeech.QUEUE_FLUSH, null, request.id)
        if (result != TextToSpeech.SUCCESS) fail()
    }

    private fun fail() {
        engine?.shutdown()
        engine = null
        engineReady = false
        pending = null
        _speakingId.value = null
        _unavailable.trySend(Unit)
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = Unit
        override fun onDone(utteranceId: String) = finished(utteranceId)
        override fun onStop(utteranceId: String, interrupted: Boolean) = finished(utteranceId)

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = finished(utteranceId)

        override fun onError(utteranceId: String, errorCode: Int) = finished(utteranceId)

        private fun finished(utteranceId: String) {
            _speakingId.update { if (it == utteranceId) null else it }
        }
    }

    private companion object {
        const val SPEECH_RATE = 0.9f
    }
}
