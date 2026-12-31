package com.fitbandtracker.app.ui.settings

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fitbandtracker.app.data.export.MonthlyReportExporter
import com.fitbandtracker.app.data.health.HealthConnectDiagnostics
import com.fitbandtracker.app.data.health.HealthConnectManager
import com.fitbandtracker.app.domain.model.UserSettings
import com.fitbandtracker.app.domain.repository.BiometricRepository
import com.fitbandtracker.app.domain.repository.SettingsRepository
import com.fitbandtracker.app.domain.usecase.DateUtils
import com.fitbandtracker.app.domain.usecase.SyncBand10ProUseCase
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
    val diagnostics: HealthConnectDiagnostics = HealthConnectDiagnostics(),
    val statusMessage: String? = null,
    val isSyncing: Boolean = false,
    val isExporting: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val biometricRepository: BiometricRepository,
    private val healthConnectManager: HealthConnectManager,
    private val syncBand10ProUseCase: SyncBand10ProUseCase,
    private val waterReminderScheduler: WaterReminderScheduler,
    private val monthlyReportExporter: MonthlyReportExporter
) : ViewModel() {

    private val today = DateUtils.todayIso()
    private val diagnostics = MutableStateFlow(HealthConnectDiagnostics())
    private val statusMessage = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val isExporting = MutableStateFlow(false)

    val requiredHealthPermissions: Set<String>
        get() = healthConnectManager.requiredPermissions

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        diagnostics,
        statusMessage,
        isSyncing,
        isExporting
    ) { settings, diag, msg, syncing, exporting ->
        SettingsUiState(
            settings = settings,
            diagnostics = diag,
            statusMessage = msg,
            isSyncing = syncing,
            isExporting = exporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        refreshDiagnostics()
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val todaySnap = biometricRepository.getSnapshotForDate(today)
            diagnostics.value = healthConnectManager.collectDiagnostics(todaySnap)
        }
    }

    fun onHealthPermissionsResult(granted: Set<String>) {
        if (requiredHealthPermissions.any { it in granted }) {
            syncNow()
        } else {
            refreshDiagnostics()
            statusMessage.value = "Autorisez les permissions Health Connect pour importer Mi Fitness."
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            statusMessage.value = null
            syncBand10ProUseCase(days = 7)
                .onSuccess { summary ->
                    refreshDiagnostics()
                    statusMessage.value = if (summary.heartRateSamples24h > 0) {
                        "✓ Synchronisé : ${summary.heartRateSamples24h} mesures BPM sur 24h (dernier : ${summary.latestHeartRateBpm ?: "--"} bpm)."
                    } else {
                        "Synchronisé, mais 0 mesure BPM trouvée sur 24h dans Health Connect : vérifiez l'écriture FC dans Mi Fitness → Données tierces → Health Connect."
                    }
                }
                .onFailure { err ->
                    refreshDiagnostics()
                    statusMessage.value = err.localizedMessage ?: "Échec de synchronisation Health Connect."
                }
            isSyncing.value = false
        }
    }

    fun createMiFitnessIntent(): Intent? = healthConnectManager.createMiFitnessLaunchIntent()

    fun createHealthConnectSettingsIntent(): Intent = healthConnectManager.createHealthConnectSettingsIntent()

    fun saveSettings(updated: UserSettings) {
        viewModelScope.launch {
            settingsRepository.saveSettings(updated)
            waterReminderScheduler.schedulePeriodicReminders(
                enabled = updated.waterRemindersEnabled,
                intervalMinutes = updated.reminderIntervalMinutes
            )
            runCatching { FitBandGlanceWidget().updateAll(context) }
            statusMessage.value = "✓ Paramètres enregistrés."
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
