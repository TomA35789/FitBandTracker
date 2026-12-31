package com.fitbandtracker.app.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.core.content.ContextCompat
import com.fitbandtracker.app.domain.model.BleHeartRateState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BleHeartRateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val HEART_RATE_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private const val SCAN_TIMEOUT_MS = 15_000L
    }

    private val _state = MutableStateFlow(BleHeartRateState())
    val state: StateFlow<BleHeartRateState> = _state.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val discoveredDevices: StateFlow<List<Pair<String, String>>> = _discoveredDevices.asStateFlow()

    private var bluetoothGatt: BluetoothGatt? = null
    private var activeScanCallback: ScanCallback? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stopScanRunnable = Runnable {
        if (_state.value.isScanning) {
            stopScan()
            if (_discoveredDevices.value.isEmpty()) {
                _state.update {
                    it.copy(
                        statusMessage = "Aucun capteur détecté. Activez « Partage de la FC » dans Mi Fitness ou utilisez la synchro Health Connect."
                    )
                }
            } else {
                _state.update {
                    it.copy(statusMessage = "${_discoveredDevices.value.size} appareil(s) trouvé(s) — appuyez pour connecter")
                }
            }
        }
    }

    private fun getBluetoothManager(): BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private fun getBluetoothAdapter(): BluetoothAdapter? = getBluetoothManager()?.adapter

    fun hasBlePermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        if (!hasBlePermissions()) {
            _state.update { it.copy(statusMessage = "Permissions Bluetooth BLE manquantes") }
            return
        }
        val manager = getBluetoothManager()
        val adapter = manager?.adapter
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(statusMessage = "Activez le Bluetooth pour rechercher votre Band 10 Pro") }
            return
        }

        stopScan()
        val initialDevices = mutableListOf<Pair<String, String>>()

        // 1. Immediately include already-connected GATT devices & bonded wearable devices (crucial for Xiaomi Band!)
        runCatching {
            val connected = manager.getConnectedDevices(BluetoothProfile.GATT)
            connected.forEach { dev ->
                val name = dev.name ?: "Appareil connecté (${dev.address.takeLast(5)})"
                if (initialDevices.none { it.second == dev.address }) {
                    initialDevices.add("$name (Connecté)" to dev.address)
                }
            }
        }
        runCatching {
            adapter.bondedDevices.orEmpty().forEach { dev ->
                val name = dev.name.orEmpty()
                if (isLikelyWearableName(name) && initialDevices.none { it.second == dev.address }) {
                    initialDevices.add("$name (Appairé)" to dev.address)
                }
            }
        }

        _discoveredDevices.value = initialDevices
        _state.update {
            it.copy(
                isScanning = true,
                statusMessage = "Recherche Band 10 Pro / capteurs FC BLE..."
            )
        }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update { it.copy(isScanning = false, statusMessage = "Scanner BLE indisponible") }
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val rawName = device.name ?: result.scanRecord?.deviceName
                val hasHrUuid = result.scanRecord?.serviceUuids
                    ?.contains(ParcelUuid(HEART_RATE_SERVICE_UUID)) == true

                // Skip unnamed noisy BLE beacons unless they advertise Heart Rate Service
                if (rawName.isNullOrBlank() && !hasHrUuid) return

                val displayName = buildString {
                    append(rawName?.trim().takeIf { !it.isNullOrBlank() } ?: "Capteur FC")
                    if (hasHrUuid) append(" • FC")
                }

                _discoveredDevices.update { current ->
                    if (current.any { it.second == device.address }) {
                        current
                    } else {
                        val updated = current + (displayName to device.address)
                        updated.sortedByDescending { (n, _) ->
                            when {
                                n.contains("• FC") -> 3
                                isLikelyWearableName(n) -> 2
                                else -> 1
                            }
                        }
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                mainHandler.removeCallbacks(stopScanRunnable)
                _state.update { it.copy(isScanning = false, statusMessage = "Échec du scan BLE (code $errorCode)") }
            }
        }

        activeScanCallback = callback
        try {
            // Unfiltered BLE scan so Xiaomi Band 10 Pro is found even when 0x180D isn't in adv packets
            scanner.startScan(null, settings, callback)
            mainHandler.postDelayed(stopScanRunnable, SCAN_TIMEOUT_MS)
        } catch (e: Exception) {
            _state.update { it.copy(isScanning = false, statusMessage = "Erreur BLE : ${e.localizedMessage}") }
        }
    }

    private fun isLikelyWearableName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("band") ||
            lower.contains("xiaomi") ||
            lower.contains("mi ") ||
            lower.contains("smart") ||
            lower.contains("watch") ||
            lower.contains("polar") ||
            lower.contains("garmin") ||
            lower.contains("hr")
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        mainHandler.removeCallbacks(stopScanRunnable)
        val callback = activeScanCallback ?: return
        activeScanCallback = null
        try {
            getBluetoothAdapter()?.bluetoothLeScanner?.stopScan(callback)
        } catch (_: Exception) {
        }
        _state.update { it.copy(isScanning = false) }
    }

    @SuppressLint("MissingPermission")
    fun connectToAddress(address: String) {
        if (!hasBlePermissions()) {
            _state.update { it.copy(statusMessage = "Permission BLUETOOTH_CONNECT requise") }
            return
        }
        stopScan()
        disconnect()

        val adapter = getBluetoothAdapter() ?: return
        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            _state.update { it.copy(statusMessage = "Adresse BLE invalide") }
            return
        }

        val name = device.name ?: "Band 10 Pro"
        _state.update {
            it.copy(
                deviceName = name,
                deviceAddress = address,
                statusMessage = "Connexion GATT à $name..."
            )
        }

        bluetoothGatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {
        }
        bluetoothGatt = null
        _state.update {
            it.copy(
                isConnected = false,
                currentBpm = null,
                statusMessage = "Déconnecté"
            )
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _state.update {
                    it.copy(
                        isConnected = true,
                        statusMessage = "Connecté — recherche du service FC (0x180D)..."
                    )
                }
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                _state.update {
                    it.copy(
                        isConnected = false,
                        currentBpm = null,
                        statusMessage = "Déconnecté"
                    )
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _state.update { it.copy(statusMessage = "Échec découverte services GATT") }
                return
            }
            val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
            val hrCharacteristic = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            if (hrCharacteristic == null) {
                _state.update {
                    it.copy(
                        statusMessage = "Profil FC (0x180D) inactif sur la montre : activez « Partage de la fréquence cardiaque » dans Mi Fitness → Appareil → Fréquence cardiaque."
                    )
                }
                return
            }

            gatt.setCharacteristicNotification(hrCharacteristic, true)
            val cccd = hrCharacteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG_UUID)
            if (cccd != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                } else {
                    @Suppress("DEPRECATION")
                    cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
            }
            _state.update { it.copy(statusMessage = "FC en direct active — en attente des battements...") }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                parseHeartRateValue(value)?.let { bpm ->
                    _state.update { it.copy(currentBpm = bpm, statusMessage = "FC en direct : $bpm bpm") }
                }
            }
        }

        @Suppress("DEPRECATION")
        @Deprecated("Deprecated in Android 13")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU &&
                characteristic.uuid == HEART_RATE_MEASUREMENT_UUID
            ) {
                val data = characteristic.value ?: return
                parseHeartRateValue(data)?.let { bpm ->
                    _state.update { it.copy(currentBpm = bpm, statusMessage = "FC en direct : $bpm bpm") }
                }
            }
        }
    }

    internal fun parseHeartRateValue(data: ByteArray): Int? {
        if (data.size < 2) return null
        val flags = data[0].toInt() and 0xFF
        val is16Bit = (flags and 0x01) != 0
        return if (is16Bit) {
            if (data.size < 3) null
            else ((data[2].toInt() and 0xFF) shl 8) or (data[1].toInt() and 0xFF)
        } else {
            data[1].toInt() and 0xFF
        }
    }
}
