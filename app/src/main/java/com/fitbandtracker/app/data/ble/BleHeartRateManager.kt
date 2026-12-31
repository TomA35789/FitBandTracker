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
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
    }

    private val _state = MutableStateFlow(BleHeartRateState())
    val state: StateFlow<BleHeartRateState> = _state.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val discoveredDevices: StateFlow<List<Pair<String, String>>> = _discoveredDevices.asStateFlow()

    private var bluetoothGatt: BluetoothGatt? = null
    private var activeScanCallback: ScanCallback? = null

    private fun getBluetoothAdapter(): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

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
        val adapter = getBluetoothAdapter()
        if (adapter == null || !adapter.isEnabled) {
            _state.update { it.copy(statusMessage = "Activez le Bluetooth pour scanner la Band 10 Pro") }
            return
        }

        stopScan()
        _discoveredDevices.value = emptyList()
        _state.update { it.copy(isScanning = true, statusMessage = "Recherche capteurs FC (0x180D)...") }

        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            _state.update { it.copy(isScanning = false, statusMessage = "Scanner BLE indisponible") }
            return
        }

        val filters = listOf(
            ScanFilter.Builder()
                .setServiceUuid(ParcelUuid(HEART_RATE_SERVICE_UUID))
                .build()
        )
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val name = device.name ?: result.scanRecord?.deviceName ?: "Capteur BLE (${device.address.takeLast(5)})"
                val entry = name to device.address
                _discoveredDevices.update { current ->
                    if (current.any { it.second == device.address }) current else current + entry
                }
                if (name.contains("Band 10", ignoreCase = true) || name.contains("Band", ignoreCase = true)) {
                    stopScan()
                    connectToAddress(device.address)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _state.update { it.copy(isScanning = false, statusMessage = "Échec du scan BLE (code $errorCode)") }
            }
        }
        activeScanCallback = callback
        try {
            scanner.startScan(filters, settings, callback)
        } catch (e: Exception) {
            _state.update { it.copy(isScanning = false, statusMessage = "Erreur BLE : ${e.localizedMessage}") }
        }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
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
                statusMessage = "Connexion à $name..."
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
                        statusMessage = "Connecté — découverte du service FC..."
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
                _state.update { it.copy(statusMessage = "Service FC introuvable") }
                return
            }
            val hrService = gatt.getService(HEART_RATE_SERVICE_UUID)
            val hrCharacteristic = hrService?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            if (hrCharacteristic == null) {
                _state.update { it.copy(statusMessage = "Profil 0x180D non exposé par l'appareil") }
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
            _state.update { it.copy(statusMessage = "FC en direct active (0x180D)") }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                parseHeartRateValue(value)?.let { bpm ->
                    _state.update { it.copy(currentBpm = bpm, statusMessage = "FC temps réel : $bpm bpm") }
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
                    _state.update { it.copy(currentBpm = bpm, statusMessage = "FC temps réel : $bpm bpm") }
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
