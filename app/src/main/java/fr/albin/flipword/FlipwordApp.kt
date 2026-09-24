package fr.albin.flipword

import android.app.Application
import fr.albin.flipword.data.Deck
import fr.albin.flipword.data.Store
import fr.albin.flipword.reminder.Reminders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FlipwordApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Keep the reminder armed across app updates (WorkManager survives reboots on its own).
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val s = Store(this@FlipwordApp).current()
            if (s.reminderOn) Reminders.schedule(this@FlipwordApp, true, s.reminderMinutes)
        }
    }
}
