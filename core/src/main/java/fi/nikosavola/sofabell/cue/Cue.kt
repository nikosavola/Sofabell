package fi.nikosavola.sofabell.cue

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import fi.nikosavola.sofabell.core.R

/** The sounds to choose from. The names are stored, so keep them when adding more. */
enum class Cue(
  @param:RawRes val sound: Int,
  @param:DrawableRes val icon: Int,
  @param:StringRes val label: Int,
) {
  BELL(R.raw.cue_bell, R.drawable.ic_notifications, R.string.cue_bell),
  WHISTLE(R.raw.cue_whistle, R.drawable.ic_sports, R.string.cue_whistle),
  HORN(R.raw.cue_horn, R.drawable.ic_campaign, R.string.cue_horn),
  BEEP(R.raw.cue_beep, R.drawable.ic_timer, R.string.cue_beep),
  CHIME(R.raw.cue_chime, R.drawable.ic_music_note, R.string.cue_chime),
  SIREN(R.raw.cue_siren, R.drawable.ic_graphic_eq, R.string.cue_siren);

  companion object {
    fun fromNameOrNull(name: String?): Cue? = entries.find { it.name == name }
  }
}
