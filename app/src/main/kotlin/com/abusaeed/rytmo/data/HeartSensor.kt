package com.abusaeed.rytmo.data

import android.annotation.SuppressLint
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
import android.os.Build
import android.os.ParcelUuid
import com.abusaeed.rytmo.domain.HeartRateProfile
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FoundSensor(val address: String, val name: String)

data class SensorState(
    val scanning: Boolean = false,
    val found: List<FoundSensor> = emptyList(),
    val connecting: FoundSensor? = null,
    val connected: FoundSensor? = null,
    val bpm: Int? = null,
    /** False when the sensor says it is not touching the skin. */
    val contact: Boolean? = null,
    val lowest: Int? = null,
    val highest: Int? = null,
    val sum: Long = 0,
    val count: Int = 0,
    val failed: Boolean = false,
) {
    val average: Int? get() = if (count > 0) (sum / count).toInt() else null
}

private val SERVICE = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
private val MEASUREMENT = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
private val NOTIFY_SWITCH = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

/**
 * Live heart rate from any sensor that offers the standard Heart Rate Service. It only listens:
 * the one thing written is the standard switch that asks for the readings. Nothing is stored.
 * The caller must hold the Bluetooth scan and connect permissions.
 */
@SuppressLint("MissingPermission")
class HeartSensor(private val context: Context) {
    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val mutable = MutableStateFlow(SensorState())
    val state = mutable.asStateFlow()
    private var gatt: BluetoothGatt? = null
    private var scanning: ScanCallback? = null

    fun bluetoothOn() = manager.adapter?.isEnabled == true

    fun search() {
        val scanner = manager.adapter?.bluetoothLeScanner ?: return
        stopSearch()
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device
                val sensor = FoundSensor(device.address, result.scanRecord?.deviceName ?: device.address)
                mutable.update { s -> if (s.found.any { it.address == sensor.address }) s else s.copy(found = s.found + sensor) }
            }

            override fun onScanFailed(errorCode: Int) {
                mutable.update { it.copy(scanning = false, failed = true) }
            }
        }
        scanning = callback
        mutable.value = SensorState(scanning = true)
        runCatching {
            scanner.startScan(
                listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE)).build()),
                ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                callback,
            )
        }.onFailure { mutable.update { it.copy(scanning = false, failed = true) } }
    }

    fun stopSearch() {
        scanning?.let { callback -> runCatching { manager.adapter?.bluetoothLeScanner?.stopScan(callback) } }
        scanning = null
        mutable.update { it.copy(scanning = false) }
    }

    fun connect(sensor: FoundSensor) {
        stopSearch()
        disconnect()
        val device = runCatching { manager.adapter?.getRemoteDevice(sensor.address) }.getOrNull() ?: return
        mutable.update { it.copy(connecting = sensor, failed = false) }
        gatt = device.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        gatt?.let {
            runCatching { it.disconnect() }
            runCatching { it.close() }
        }
        gatt = null
        mutable.update { it.copy(connecting = null, connected = null, bpm = null) }
    }

    fun close() {
        stopSearch()
        disconnect()
    }

    private fun failed() {
        disconnect()
        mutable.update { it.copy(failed = true) }
    }

    private fun heard(value: ByteArray) {
        val reading = HeartRateProfile.parse(value)
        mutable.update {
            if (reading == null || reading.contact == false) {
                it.copy(bpm = null, contact = reading?.contact)
            } else {
                it.copy(
                    bpm = reading.bpm, contact = reading.contact,
                    lowest = minOf(it.lowest ?: reading.bpm, reading.bpm),
                    highest = maxOf(it.highest ?: reading.bpm, reading.bpm),
                    sum = it.sum + reading.bpm, count = it.count + 1,
                )
            }
        }
    }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (g !== gatt) return
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                if (!g.discoverServices()) failed()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                failed()
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== gatt) return
            val measurement = g.getService(SERVICE)?.getCharacteristic(MEASUREMENT)
            val switch = measurement?.getDescriptor(NOTIFY_SWITCH)
            if (measurement == null || switch == null || !g.setCharacteristicNotification(measurement, true)) {
                failed()
                return
            }
            val on = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            if (Build.VERSION.SDK_INT >= 33) {
                g.writeDescriptor(switch, on)
            } else {
                @Suppress("DEPRECATION")
                switch.value = on
                @Suppress("DEPRECATION")
                g.writeDescriptor(switch)
            }
            mutable.update { it.copy(connected = it.connecting, connecting = null) }
        }

        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (g === gatt) heard(value)
        }

        @Deprecated("Used before Android 13")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            if (Build.VERSION.SDK_INT < 33 && g === gatt) heard(characteristic.value ?: return)
        }
    }
}
