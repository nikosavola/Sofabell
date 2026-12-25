package fi.nikosavola.sofabell.cue

import androidx.annotation.StringRes
import fi.nikosavola.sofabell.core.R

/**
 * The vibrations to choose from. They differ in rhythm as well as in strength, because many
 * vibrators have only one strength. The names are stored, so keep them when adding more.
 */
enum class Rumble(@param:StringRes val label: Int, val pulses: List<Pulse>) {
  LONG(R.string.rumble_long, listOf(Pulse(0, 800))),
  DOUBLE(R.string.rumble_double, listOf(Pulse(0, 300), Pulse(450, 300))),
  TRIPLE(R.string.rumble_triple, listOf(Pulse(0, 150), Pulse(250, 150), Pulse(500, 150))),
  RAPID(R.string.rumble_rapid, List(7) { Pulse(it * 130L, 70) }),
  HEARTBEAT(
    R.string.rumble_heartbeat,
    listOf(Pulse(0, 80, 0.6f), Pulse(170, 190), Pulse(620, 80, 0.6f), Pulse(790, 190)),
  ),
  RISING(
    R.string.rumble_rising,
    listOf(Pulse(0, 60, 0.3f), Pulse(150, 90, 0.5f), Pulse(330, 150, 0.75f), Pulse(570, 380)),
  ),
  OFF(R.string.rumble_off, emptyList());

  /** A buzz from [startMillis] for [millis], with a [strength] up to 1. */
  data class Pulse(val startMillis: Long, val millis: Long, val strength: Float = 1f)

  companion object {
    fun fromNameOrNull(name: String?): Rumble? = entries.find { it.name == name }
  }
}
