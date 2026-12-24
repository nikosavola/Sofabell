package fi.nikosavola.kellotus.cue

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.content.getSystemService
import fi.nikosavola.kellotus.timer.Phase
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A little longer than the longest cue. */
private val DUCKING_TIME = 1_600.milliseconds
private const val NO_REPEAT = -1

class CuePlayer(context: Context, private val scope: CoroutineScope) {
  // Media usage follows the headphones and the volume that the user's music has.
  private val attributes =
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_MEDIA)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
  private val focus =
    AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
      .setAudioAttributes(attributes)
      .build()
  private val audioManager = checkNotNull(context.getSystemService<AudioManager>())
  private val vibrator = context.getSystemService<VibratorManager>()?.defaultVibrator
  private val pool = SoundPool.Builder().setAudioAttributes(attributes).build()
  private val sounds = Cue.entries.associateWith { pool.load(context, it.sound, 1) }
  private var playing = 0
  private var unduck: Job? = null

  /** Plays [cue] over any music, cutting off the previous one. */
  fun play(cue: Cue, vibrateFor: Phase? = null) {
    unduck?.cancel()
    pool.stop(playing)
    // Refused during a call for example, where hearing the cue still beats missing it.
    audioManager.requestAudioFocus(focus)
    playing = pool.play(sounds.getValue(cue), 1f, 1f, 1, 0, 1f)
    vibrateFor?.let(::vibrate)
    unduck = scope.launch {
      delay(DUCKING_TIME)
      audioManager.abandonAudioFocusRequest(focus)
    }
  }

  /** One long buzz to stop, three short ones to go. */
  private fun vibrate(ended: Phase) {
    val timings =
      when (ended) {
        Phase.WORK -> longArrayOf(0, 800)
        Phase.REST -> longArrayOf(0, 150, 100, 150, 100, 150)
      }
    // Alarm usage also vibrates when touch feedback is turned off.
    vibrator?.vibrate(
      VibrationEffect.createWaveform(timings, NO_REPEAT),
      VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
    )
  }
}
