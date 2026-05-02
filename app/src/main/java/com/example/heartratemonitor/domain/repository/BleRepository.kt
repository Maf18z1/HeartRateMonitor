package com.example.heartratemonitor.domain.repository

import com.example.heartratemonitor.domain.model.BleDevice
import kotlinx.coroutines.flow.Flow

interface BleRepository {
    val scannedDevices: Flow<List<BleDevice>>
    val heartRate: Flow<Int>
    val connectionState: Flow<String>
    fun startScan()
    fun stopScan()
    fun connectDevice(address: String)
    fun disconnect()
    fun readHeartRate()
    fun refreshHeartRate()
}