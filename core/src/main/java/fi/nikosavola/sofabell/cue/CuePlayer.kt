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
import fi.nikosavola.sofabell.timer.Plan
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** A little longer than the longest cue. */
private val DUCKING_TIME = 1_600.milliseconds
private const val NO_REPEAT = -1
private const val MAX_AMPLITUDE = 255
private val TICK = listOf(Rumble.Pulse(0, 60))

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
  fun play(cue: Cue) {
    pool.stop(playing)
    duck()
    playing = play(sounds.getValue(cue))
  }

  /** Ends the timer of [phase] with its sound and its vibration. */
  fun end(phase: Phase, plan: Plan) {
    if (plan.hasSound) play(plan[phase].cue)
    rumble(plan[phase].rumble)
  }

  /** One of the seconds before a set. The music stays quiet from the first of them to the cue. */
  fun tick(plan: Plan) {
    if (plan.hasSound) {
      duck()
      play(tick)
    }
    if (vibrateOnTicks && plan.rest.rumble != Rumble.OFF) vibrate(TICK)
  }

  /** Also cuts off the previous vibration, so [Rumble.OFF] stops it. */
  fun rumble(rumble: Rumble) {
    vibrator?.cancel()
    if (rumble.pulses.isNotEmpty()) vibrate(rumble.pulses)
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

  private fun vibrate(pulses: List<Rumble.Pulse>) {
    var end = 0L
    val timings = mutableListOf<Long>()
    val strengths = mutableListOf<Int>()
    for (pulse in pulses) {
      timings += pulse.startMillis - end
      strengths += 0
      timings += pulse.millis
      strengths += (pulse.strength * MAX_AMPLITUDE).roundToInt()
      end = pulse.startMillis + pulse.millis
    }
    val effect =
      VibrationEffect.createWaveform(timings.toLongArray(), strengths.toIntArray(), NO_REPEAT)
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
