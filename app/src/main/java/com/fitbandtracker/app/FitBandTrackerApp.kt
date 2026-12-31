package com.fitbandtracker.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.worker.NotificationHelper
import com.fitbandtracker.app.worker.WaterReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FitBandTrackerApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var waterReminderScheduler: WaterReminderScheduler

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        appScope.launch {
            val settings = settingsRepository.getSettings()
            waterReminderScheduler.schedulePeriodicReminders(
                enabled = settings.waterRemindersEnabled,
                intervalMinutes = settings.reminderIntervalMinutes
            )
        }
    }
}
