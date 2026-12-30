package fi.nikosavola.sofabell

import android.os.Bundle
import android.view.Display
import androidx.core.content.ContextCompat

/** The app on the car screen. Android Auto closes it when the car starts to move. */
class CarActivity : MainActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    // Android can move it to the phone when the car screen goes away.
    if (ContextCompat.getDisplayOrDefault(this).displayId == Display.DEFAULT_DISPLAY) {
      app.timer.pause()
      finish()
    }
  }

  // The question for the permission shows up on the phone, where nobody is looking.
  override fun onStartPressed() = startTimer()

  override fun onStop() {
    super.onStop()
    // No sounds while driving.
    if (!isChangingConfigurations) app.timer.pause()
  }
}
