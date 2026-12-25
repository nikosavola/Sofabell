package fi.nikosavola.sofabell.assistant

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionRequest
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val INDEXING_TRIES = 30
private const val INDEXING_WAIT_MILLIS = 1_000L
private const val TIMEOUT_SECONDS = 20L

/**
 * Calls the functions through Android, the way an assistant does. A plain Android 16 image from the
 * SDK manager can't run this, because app functions are turned off in it.
 */
@SdkSuppress(minSdkVersion = 36)
class TimerFunctionsCallTest {
  private val context = InstrumentationRegistry.getInstrumentation().targetContext
  private val manager = checkNotNull(context.getSystemService(AppFunctionManager::class.java))

  private fun execute(function: String, lengths: Map<String, Long>): ExecuteAppFunctionResponse {
    val parameters = GenericDocument.Builder<GenericDocument.Builder<*>>("", "", "")
    lengths.forEach { (name, seconds) -> parameters.setPropertyLong(name, seconds) }
    val id = "fi.nikosavola.sofabell.assistant.TimerFunctions#$function"
    val request =
      ExecuteAppFunctionRequest.Builder(context.packageName, id)
        .setParameters(parameters.build())
        .build()
    val result = CompletableFuture<ExecuteAppFunctionResponse>()
    manager.executeAppFunction(
      request,
      Runnable::run,
      CancellationSignal(),
      object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
        override fun onResult(response: ExecuteAppFunctionResponse) {
          result.complete(response)
        }

        override fun onError(error: AppFunctionException) {
          result.completeExceptionally(error)
        }
      },
    )
    try {
      return result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS)
    } catch (e: ExecutionException) {
      throw e.cause ?: e
    }
  }

  /** Android indexes the functions some time after the installation. */
  private fun call(function: String, vararg lengths: Pair<String, Long>): GenericDocument {
    repeat(INDEXING_TRIES) {
      try {
        val response = execute(function, lengths.toMap())
        val key = ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE
        val document = checkNotNull(response.resultDocument.getPropertyDocument(key))
        return document
      } catch (e: AppFunctionException) {
        if (e.errorCode != AppFunctionException.ERROR_FUNCTION_NOT_FOUND) throw e
        Thread.sleep(INDEXING_WAIT_MILLIS)
      }
    }
    error("Android has not indexed $function")
  }

  @After
  fun stop() {
    runCatching { call("stopTimer") }
  }

  @Test
  fun the_timer_can_be_run() {
    val started = call("startTimer", "setSeconds" to 30L)
    assertEquals("get ready", started.getPropertyString("phase"))
    assertEquals(30L, started.getPropertyLong("setSeconds"))
    assertEquals("set", call("skipPhase").getPropertyString("phase"))
    assertTrue(call("pauseTimer").getPropertyBoolean("isPaused"))
    assertEquals("rest", call("skipPhase").getPropertyString("phase"))
    assertEquals(2L, call("skipPhase").getPropertyLong("setNumber"))
    assertEquals(2L, call("stopTimer").getPropertyLong("setNumber"))
    assertEquals("none", call("getTimer").getPropertyString("phase"))
  }

  @Test
  fun a_wrong_length_is_refused() {
    val error =
      assertThrows(AppFunctionException::class.java) { call("startTimer", "restSeconds" to 0L) }
    assertEquals(AppFunctionException.ERROR_INVALID_ARGUMENT, error.errorCode)
  }
}
