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
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Remembers the last used times, sounds and vibrations, and whether to get ready first. A change
 * counts at once and is saved after that. When saving fails, it lasts until the app is closed.
 */
class PlanStore(private val preferences: DataStore<Preferences>, scope: CoroutineScope) {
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
    scope,
  )

  /** Null until it has been read from storage. */
  val plan: StateFlow<Plan?>
    field = MutableStateFlow<Plan?>(null)

  init {
    scope.launch {
      val saved =
        try {
          read(preferences.data.first())
        } catch (_: IOException) {
          Plan.DEFAULT
        }
      plan.value = saved
      plan.filterNotNull().dropWhile { it == saved }.collect(::save)
    }
  }

  /** Does nothing before the plan has been read. */
  fun update(change: (Plan) -> Plan) {
    plan.update { it?.let(change) }
  }

  fun update(phase: Phase, change: (Interval) -> Interval) = update {
    it.with(phase, change(it[phase]))
  }

  private suspend fun save(plan: Plan) {
    try {
      preferences.edit { stored ->
        stored[getReadyKey] = plan.getReady
        stored[soundKey] = plan.hasSound
        stored[dimmedTimeKey] = plan.showsDimmedTime
        for (phase in Phase.entries) {
          val interval = plan[phase]
          stored[lengthKey(phase)] = interval.length.inWholeSeconds.toInt()
          stored[cueKey(phase)] = interval.cue.name
          stored[rumbleKey(phase)] = interval.rumble.name
        }
      }
    } catch (_: IOException) {
      // A full disk for example. The next change tries again.
    }
  }

  private fun read(stored: Preferences) =
    Plan(
      work = readInterval(stored, Phase.WORK),
      rest = readInterval(stored, Phase.REST),
      getReady = stored[getReadyKey] ?: Plan.DEFAULT.getReady,
      hasSound = stored[soundKey] ?: Plan.DEFAULT.hasSound,
      showsDimmedTime = stored[dimmedTimeKey] ?: Plan.DEFAULT.showsDimmedTime,
    )

  private fun readInterval(stored: Preferences, phase: Phase): Interval {
    val default = Plan.DEFAULT[phase]
    val length = stored[lengthKey(phase)]?.seconds
    return Interval(
      length = length?.takeIf { it in Interval.MIN_LENGTH..Interval.MAX_LENGTH } ?: default.length,
      cue = Cue.fromNameOrNull(stored[cueKey(phase)]) ?: default.cue,
      rumble = Rumble.fromNameOrNull(stored[rumbleKey(phase)]) ?: default.rumble,
    )
  }
}

private val getReadyKey = booleanPreferencesKey("get_ready")
private val soundKey = booleanPreferencesKey("sound")
private val dimmedTimeKey = booleanPreferencesKey("dimmed_time")

private fun lengthKey(phase: Phase) = intPreferencesKey("${phase.name.lowercase()}_seconds")

private fun cueKey(phase: Phase) = stringPreferencesKey("${phase.name.lowercase()}_cue")

private fun rumbleKey(phase: Phase) = stringPreferencesKey("${phase.name.lowercase()}_rumble")
