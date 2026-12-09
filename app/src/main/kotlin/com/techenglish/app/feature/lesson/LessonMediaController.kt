package com.techenglish.app.feature.lesson

import com.techenglish.app.core.audio.OnDeviceSpeechRecognizerHelper
import com.techenglish.app.core.audio.TechAudioController
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Abstraction over TTS playback and on-device speech recognition so [LessonViewModel]
 * stays pure and deterministic in unit tests while using [TechAudioController] and
 * [OnDeviceSpeechRecognizerHelper] at runtime.
 */
interface LessonMediaController {
    fun speak(text: String, speed: Float = 1.0f)
    fun stopAudio()
    fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean
    fun stopListening()
}

@Singleton
class AndroidLessonMediaController @Inject constructor(
    private val audioController: TechAudioController,
    private val speechRecognizerHelper: OnDeviceSpeechRecognizerHelper
) : LessonMediaController {

    override fun speak(text: String, speed: Float) {
        audioController.speakQuick(text = text, speed = speed)
    }

    override fun stopAudio() {
        audioController.stop()
    }

    override fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = speechRecognizerHelper.startListening(
        onPartialResult = onPartialResult,
        onFinalResult = onFinalResult,
        onError = onError
    )

    override fun stopListening() {
        speechRecognizerHelper.stopListening()
    }
}

object NoOpLessonMediaController : LessonMediaController {
    override fun speak(text: String, speed: Float) = Unit
    override fun stopAudio() = Unit
    override fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean = false
    override fun stopListening() = Unit
}
