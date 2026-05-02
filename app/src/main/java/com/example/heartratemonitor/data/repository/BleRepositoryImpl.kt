package com.example.heartratemonitor.data.repository

import com.example.heartratemonitor.data.ble.BleManager
import com.example.heartratemonitor.domain.model.BleDevice
import com.example.heartratemonitor.domain.repository.BleRepository
import kotlinx.coroutines.flow.Flow

class BleRepositoryImpl(private val bleManager: BleManager) : BleRepository {
    override val scannedDevices: Flow<List<BleDevice>> = bleManager.scannedDevices
    override val heartRate: Flow<Int> = bleManager.heartRate
    override val connectionState: Flow<String> = bleManager.connectionState

    override fun startScan() = bleManager.startScan()
    override fun stopScan() = bleManager.stopScan()
    override fun connectDevice(address: String) = bleManager.connectDevice(address)
    override fun disconnect() = bleManager.disconnect()
    override fun readHeartRate() = bleManager.readHeartRate()
    override fun refreshHeartRate() = bleManager.refreshHeartRate()
}