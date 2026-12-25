package fi.nikosavola.sofabell.cue

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.content.getSystemService
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Phase
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A little longer than the longest cue. */
private val DUCKING_TIME = 1_600.milliseconds
private const val NO_REPEAT = -1

/** With [vibrateOnTicks] the ticks can also be felt, for a watch that may have no speaker. */
class CuePlayer(
  context: Context,
  private val scope: CoroutineScope,
  private val vibrateOnTicks: Boolean = false,
) {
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
  private val vibrator = context.getSystemService<Vibrator>()
  // Two, so that the first tick of a very short rest can't cut off the sound before it.
  private val pool = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build()
  private val sounds = Cue.entries.associateWith { pool.load(context, it.sound, 1) }
  private val tick = pool.load(context, R.raw.tick, 1)
  private var playing = 0
  private var unduck: Job? = null

  /** Plays [cue] over any music, cutting off the previous one. */
  fun play(cue: Cue, vibrateFor: Phase? = null) {
    pool.stop(playing)
    duck()
    playing = play(sounds.getValue(cue))
    vibrateFor?.let(::vibrate)
  }

  /** One of the seconds before a set. The music stays quiet from the first of them to the cue. */
  fun tick() {
    duck()
    play(tick)
    if (vibrateOnTicks) vibrate(longArrayOf(0, 60))
  }

  private fun play(sound: Int) = pool.play(sound, 1f, 1f, 1, 0, 1f)

  private fun duck() {
    unduck?.cancel()
    // Refused during a call for example, where hearing the cue still beats missing it.
    audioManager.requestAudioFocus(focus)
    unduck = scope.launch {
      delay(DUCKING_TIME)
      audioManager.abandonAudioFocusRequest(focus)
    }
  }

  /** One long buzz to stop, three short ones to go. */
  private fun vibrate(ended: Phase) {
    vibrate(
      when (ended) {
        Phase.WORK -> longArrayOf(0, 800)
        Phase.REST -> longArrayOf(0, 150, 100, 150, 100, 150)
      },
    )
  }

  private fun vibrate(timings: LongArray) {
    val effect = VibrationEffect.createWaveform(timings, NO_REPEAT)
    // Alarm usage also vibrates when touch feedback is turned off.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      vibrator?.vibrate(
        effect,
        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM),
      )
    } else {
      val alarm = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
      @Suppress("DEPRECATION") vibrator?.vibrate(effect, alarm)
    }
  }
}
