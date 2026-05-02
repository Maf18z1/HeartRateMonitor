package com.example.heartratemonitor.data.ble

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import com.example.heartratemonitor.domain.model.BleDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class BleManager(context: Context) {
    companion object {
        val HEART_RATE_SERVICE_UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT_UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val CCC_DESCRIPTOR_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val appContext: Context = context.applicationContext
    private val bluetoothAdapter: BluetoothAdapter?
    private val bluetoothLeScanner: BluetoothLeScanner?
    private var bluetoothGatt: BluetoothGatt? = null

    private val _scannedDevices = MutableStateFlow<List<BleDevice>>(emptyList())
    val scannedDevices: StateFlow<List<BleDevice>> = _scannedDevices.asStateFlow()

    private val _heartRate = MutableStateFlow(0)
    val heartRate: StateFlow<Int> = _heartRate.asStateFlow()

    private val _connectionState = MutableStateFlow("Disconnected")
    val connectionState: StateFlow<String> = _connectionState.asStateFlow()

    init {
        val bluetoothManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: "Unknown"
            val currentList = _scannedDevices.value.toMutableList()
            if (currentList.none { it.address == device.address }) {
                currentList.add(BleDevice(name = name, address = device.address, rssi = result.rssi))
                _scannedDevices.value = currentList
            }
        }
        override fun onScanFailed(errorCode: Int) {}
    }

    fun startScan() {
        _scannedDevices.value = emptyList()
        bluetoothLeScanner?.startScan(scanCallback)
    }

    fun stopScan() {
        bluetoothLeScanner?.stopScan(scanCallback)
    }

    fun connectDevice(address: String) {
        _connectionState.value = "Connecting"
        val device = bluetoothAdapter?.getRemoteDevice(address)
        device?.let {
            bluetoothGatt = it.connectGatt(appContext, false, gattCallback)
        }
    }

    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        _connectionState.value = "Disconnected"
        _heartRate.value = 0
    }

    fun readHeartRate() {
        bluetoothGatt?.let { gatt ->
            val service = gatt.getService(HEART_RATE_SERVICE_UUID)
            val characteristic = service?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            characteristic?.let {
                gatt.readCharacteristic(it)
            }
        }
    }

    fun refreshHeartRate() {
        bluetoothGatt?.let { gatt ->
            val service = gatt.getService(HEART_RATE_SERVICE_UUID)
            val characteristic = service?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            if (characteristic != null) {
                val descriptor = characteristic.getDescriptor(CCC_DESCRIPTOR_UUID)
                descriptor?.value = BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                if (descriptor != null) {
                    gatt.writeDescriptor(descriptor)
                }
                Thread.sleep(150)
                descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                if (descriptor != null) {
                    gatt.writeDescriptor(descriptor)
                }
                gatt.readCharacteristic(characteristic)
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d("BleManager", "onConnectionStateChange status=$status newState=$newState")
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                _connectionState.value = "Connected"
                gatt.discoverServices()
            } else {
                _connectionState.value = "Disconnected"
                _heartRate.value = 0
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d("BleManager", "onServicesDiscovered status=$status")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val service = gatt.getService(HEART_RATE_SERVICE_UUID)
                if (service == null) {
                    Log.w("BleManager", "Heart Rate Service not found")
                    disconnect()
                    return
                }
                val characteristic = service.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
                if (characteristic == null) {
                    Log.w("BleManager", "HR Measurement characteristic not found")
                    disconnect()
                    return
                }

                gatt.setCharacteristicNotification(characteristic, true)
                val descriptor = characteristic.getDescriptor(CCC_DESCRIPTOR_UUID)
                if (descriptor != null) {
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    val success = gatt.writeDescriptor(descriptor)
                    Log.d("BleManager", "Write descriptor success=$success")
                } else {
                    Log.w("BleManager", "CCC descriptor not found, trying direct read")
                    gatt.readCharacteristic(characteristic)
                }
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            Log.d("BleManager", "onDescriptorWrite status=$status")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                val characteristic = gatt.getService(HEART_RATE_SERVICE_UUID)
                    ?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
                if (characteristic != null) {
                    val success = gatt.readCharacteristic(characteristic)
                    Log.d("BleManager", "Read characteristic after descriptor write, success=$success")
                }
            }
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            Log.d("BleManager", "onCharacteristicRead status=$status data=${characteristic.value.toHex()}")
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                val hr = parseHeartRate(characteristic.value)
                Log.d("BleManager", "Heart rate = $hr bpm")
                _heartRate.value = hr
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            Log.d("BleManager", "onCharacteristicChanged uuid=${characteristic.uuid} data=${characteristic.value.toHex()}")
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                val hr = parseHeartRate(characteristic.value)
                Log.d("BleManager", "Heart rate (notify) = $hr bpm")
                _heartRate.value = hr
            }
        }
    }

    private fun ByteArray.toHex(): String = joinToString(" ") { "%02X".format(it) }

    private fun parseHeartRate(data: ByteArray): Int {
        if (data.size < 2) return 0
        val flags = data[0].toInt() and 0xFF
        val hrFormat = flags and 0x01
        return if (hrFormat == 0) {
            (data[1].toInt() and 0xFF)
        } else {
            ((data[1].toInt() and 0xFF) or ((data[2].toInt() and 0xFF) shl 8))
        }
    }
}