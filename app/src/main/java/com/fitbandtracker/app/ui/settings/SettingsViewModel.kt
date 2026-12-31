package com.fitbandtracker.app.ui.settings

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.export.MonthlyReportExporter
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.widget.FitBandGlanceWidget
import com.fitbandtracker.app.worker.WaterReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null,
    val isExporting: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val waterReminderScheduler: WaterReminderScheduler,
    private val monthlyReportExporter: MonthlyReportExporter
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val isExporting = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        statusMessage,
        isExporting
    ) { settings, msg, exporting ->
        SettingsUiState(settings = settings, statusMessage = msg, isExporting = exporting)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun saveSettings(updated: UserSettings) {
        viewModelScope.launch {
            settingsRepository.saveSettings(updated)
            waterReminderScheduler.schedulePeriodicReminders(
                enabled = updated.waterRemindersEnabled,
                intervalMinutes = updated.reminderIntervalMinutes
            )
            runCatching { FitBandGlanceWidget().updateAll(context) }
            statusMessage.value = "Paramètres enregistrés."
        }
    }

    fun exportCsv(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            isExporting.value = true
            monthlyReportExporter.exportMonthlyCsv()
                .onSuccess { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "FitBandTracker — Bilan mensuel CSV")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    onShareIntent(Intent.createChooser(shareIntent, "Exporter le bilan CSV"))
                    statusMessage.value = "Export CSV prêt au partage."
                }
                .onFailure { err ->
                    statusMessage.value = "Erreur export CSV : ${err.localizedMessage}"
                }
            isExporting.value = false
        }
    }

    fun exportPdf(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            isExporting.value = true
            monthlyReportExporter.exportMonthlyPdf()
                .onSuccess { uri ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "FitBandTracker — Bilan mensuel PDF")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    onShareIntent(Intent.createChooser(shareIntent, "Exporter le bilan PDF"))
                    statusMessage.value = "Export PDF prêt au partage."
                }
                .onFailure { err ->
                    statusMessage.value = "Erreur export PDF : ${err.localizedMessage}"
                }
            isExporting.value = false
        }
    }
}
