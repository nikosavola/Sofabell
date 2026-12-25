package fi.nikosavola.sofabell

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanStoreTest {
  /** A disk that can fail. */
  private class FakePreferences(var saved: Preferences = emptyPreferences()) :
    DataStore<Preferences> {
    var isBroken = false

    override val data: Flow<Preferences> = flow {
      if (isBroken) throw IOException("broken")
      emit(saved)
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) =
      if (isBroken) throw IOException("full") else transform(saved).also { saved = it }
  }

  private val disk = FakePreferences()

  /** As after closing the app and opening it again. */
  private fun TestScope.open() = PlanStore(disk, backgroundScope).also { runCurrent() }

  @Test
  fun `every setting is still there the next time`() = runTest {
    val changed =
      Plan.DEFAULT.run {
        copy(
          work = work.copy(length = 30.seconds, cue = Cue.HORN),
          rest = rest.copy(cue = Cue.SIREN, rumble = Rumble.HEARTBEAT),
          getReady = false,
          hasSound = false,
          showsDimmedTime = false,
        )
      }
    open().update { changed }
    runCurrent()
    assertEquals(changed, open().plan.value)
  }

  @Test
  fun `changes to the two timers are kept apart`() = runTest {
    val store = open()
    store.update(Phase.WORK) { it.copy(length = 30.seconds) }
    store.update(Phase.REST) { it.copy(cue = Cue.SIREN) }
    val expected =
      Plan.DEFAULT.run {
        copy(work = work.copy(length = 30.seconds), rest = rest.copy(cue = Cue.SIREN))
      }
    assertEquals("before saving", expected, store.plan.value)
    runCurrent()
    assertEquals(expected, open().plan.value)
  }

  @Test
  fun `a full disk loses nothing while the app is open`() = runTest {
    val store = open()
    disk.isBroken = true
    store.update(Phase.WORK) { it.copy(length = 30.seconds) }
    runCurrent()
    assertEquals(30.seconds, store.plan.value?.work?.length)
    disk.isBroken = false
    store.update { it.copy(getReady = false) }
    runCurrent()
    assertEquals(store.plan.value, open().plan.value)
  }

  @Test
  fun `a disk that can't be read gives the usual plan`() = runTest {
    disk.isBroken = true
    assertEquals(Plan.DEFAULT, open().plan.value)
  }

  @Test
  fun `a change before the plan is read is not saved over it`() = runTest {
    val store = PlanStore(disk, backgroundScope)
    store.update { it.copy(getReady = false) }
    assertNull(store.plan.value)
    runCurrent()
    assertEquals(Plan.DEFAULT, store.plan.value)
  }

  @Test
  fun `a damaged value falls back alone`() = runTest {
    disk.saved =
      preferencesOf(
        intPreferencesKey("work_seconds") to 0,
        stringPreferencesKey("work_cue") to Cue.HORN.name,
        stringPreferencesKey("work_rumble") to Rumble.OFF.name,
        intPreferencesKey("rest_seconds") to 75,
        stringPreferencesKey("rest_cue") to "KAZOO",
        stringPreferencesKey("rest_rumble") to "EARTHQUAKE",
      )
    val expected =
      Plan.DEFAULT.run {
        copy(
          work = work.copy(cue = Cue.HORN, rumble = Rumble.OFF),
          rest = rest.copy(length = 75.seconds),
        )
      }
    assertEquals(expected, open().plan.value)
  }
}
