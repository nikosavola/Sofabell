package fi.nikosavola.sofabell

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Remembers the last used times and sounds, and whether to get ready first. */
class PlanStore(private val preferences: DataStore<Preferences>) {
  constructor(
    context: Context,
    scope: CoroutineScope,
  ) : this(
    PreferenceDataStoreFactory.create(
      corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
      scope = scope,
    ) {
      context.preferencesDataStoreFile("plan")
    },
  )

  val plan: Flow<Plan> = preferences.data.map(::read)

  suspend fun update(phase: Phase, change: (Interval) -> Interval) {
    preferences.edit { stored ->
      val interval = change(read(stored)[phase])
      stored[lengthKey(phase)] = interval.length.inWholeSeconds.toInt()
      stored[cueKey(phase)] = interval.cue.name
    }
  }

  suspend fun setGetReady(isOn: Boolean) {
    preferences.edit { it[getReadyKey] = isOn }
  }

  private fun read(stored: Preferences) =
    Plan(
      work = readInterval(stored, Phase.WORK),
      rest = readInterval(stored, Phase.REST),
      getReady = stored[getReadyKey] ?: Plan.DEFAULT.getReady,
    )

  private fun readInterval(stored: Preferences, phase: Phase): Interval {
    val default = Plan.DEFAULT[phase]
    val length = stored[lengthKey(phase)]?.seconds
    return Interval(
      length = length?.takeIf { it in Interval.MIN_LENGTH..Interval.MAX_LENGTH } ?: default.length,
      cue = Cue.fromNameOrNull(stored[cueKey(phase)]) ?: default.cue,
    )
  }
}

private val getReadyKey = booleanPreferencesKey("get_ready")

private fun lengthKey(phase: Phase) = intPreferencesKey("${phase.name.lowercase()}_seconds")

private fun cueKey(phase: Phase) = stringPreferencesKey("${phase.name.lowercase()}_cue")
