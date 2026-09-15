package ru.targo.wms.core.feedback.impl

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.content.getSystemService
import ru.targo.wms.core.feedback.api.FeedbackPlayer
import ru.targo.wms.core.feedback.api.FeedbackType

/**
 * Тактильный и звуковой отклик на сканирование. Звук синтезируется через [ToneGenerator] —
 * для короткого сигнала подтверждения этого достаточно, и не нужно тащить в проект
 * аудио-ассеты и разбираться с их лицензией.
 */
class AndroidFeedbackPlayer(context: Context) : FeedbackPlayer {

    private val vibrator = context.getSystemService<Vibrator>()
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, TONE_VOLUME)

    override fun play(type: FeedbackType) {
        when (type) {
            FeedbackType.SUCCESS -> {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, TONE_DURATION_MS)
                vibrate(VibrationEffect.createOneShot(SUCCESS_VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
            }

            FeedbackType.ERROR -> {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_NACK, TONE_DURATION_MS)
                vibrate(VibrationEffect.createWaveform(ERROR_VIBRATION_PATTERN, NO_REPEAT))
            }

            FeedbackType.WARNING -> {
                toneGenerator.startTone(ToneGenerator.TONE_PROP_PROMPT, TONE_DURATION_MS)
                vibrate(VibrationEffect.createOneShot(WARNING_VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }

    private fun vibrate(effect: VibrationEffect) {
        vibrator?.vibrate(effect)
    }

    override fun release() {
        toneGenerator.release()
    }

    private companion object {
        const val TONE_VOLUME = 100
        const val TONE_DURATION_MS = 120
        const val SUCCESS_VIBRATION_MS = 40L
        const val WARNING_VIBRATION_MS = 80L
        const val NO_REPEAT = -1

        // Двойной короткий рывок — тактильно отличим от одиночного success-щелчка вслепую,
        // не глядя на экран (актуально при работе в перчатках на складе).
        val ERROR_VIBRATION_PATTERN = longArrayOf(0, 80, 60, 80)
    }
}
