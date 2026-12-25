package fi.nikosavola.sofabell

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PlanStoreTest {
  @get:Rule val folder = TemporaryFolder()

  private val preferences = PreferenceDataStoreFactory.create {
    folder.root.resolve("plan.preferences_pb")
  }
  private val store = PlanStore(preferences)

  @Test
  fun `changes to the two timers are kept apart`() = runTest {
    store.update(Phase.WORK) { it.copy(length = 30.seconds) }
    store.update(Phase.REST) { it.copy(cue = Cue.SIREN) }
    val expected =
      Plan(
        work = Interval(30.seconds, Plan.DEFAULT.work.cue),
        rest = Interval(Plan.DEFAULT.rest.length, Cue.SIREN),
      )
    assertEquals(expected, store.plan.first())
  }

  @Test
  fun `getting ready is on until it is turned off`() = runTest {
    assertTrue(store.plan.first().getReady)
    store.setGetReady(false)
    store.update(Phase.WORK) { it.copy(cue = Cue.HORN) }
    assertFalse(store.plan.first().getReady)
  }

  @Test
  fun `a damaged value falls back alone`() = runTest {
    preferences.edit {
      it[intPreferencesKey("work_seconds")] = 0
      it[stringPreferencesKey("work_cue")] = Cue.HORN.name
      it[intPreferencesKey("rest_seconds")] = 75
      it[stringPreferencesKey("rest_cue")] = "KAZOO"
    }
    val expected =
      Plan(
        work = Interval(Plan.DEFAULT.work.length, Cue.HORN),
        rest = Interval(75.seconds, Plan.DEFAULT.rest.cue),
      )
    assertEquals(expected, store.plan.first())
  }
}
