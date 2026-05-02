package com.example.heartratemonitor.presentation.screen.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.heartratemonitor.domain.model.BleDevice
import com.example.heartratemonitor.domain.repository.BleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MainUiState(
    val scannedDevices: List<BleDevice> = emptyList(),
    val heartRate: Int = 0,
    val connectionState: String = "Disconnected",
    val isScanning: Boolean = false
)

class MainViewModel(private val bleRepository: BleRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            bleRepository.scannedDevices.collect { devices ->
                _uiState.value = _uiState.value.copy(scannedDevices = devices)
            }
        }
        viewModelScope.launch {
            bleRepository.heartRate.collect { hr ->
                _uiState.value = _uiState.value.copy(heartRate = hr)
            }
        }
        viewModelScope.launch {
            bleRepository.connectionState.collect { state ->
                _uiState.value = _uiState.value.copy(connectionState = state)
            }
        }
    }

    fun startScan() {
        bleRepository.startScan()
        _uiState.value = _uiState.value.copy(isScanning = true)
    }

    fun stopScan() {
        bleRepository.stopScan()
        _uiState.value = _uiState.value.copy(isScanning = false)
    }

    fun connectDevice(address: String) {
        bleRepository.stopScan()
        _uiState.value = _uiState.value.copy(isScanning = false)
        bleRepository.connectDevice(address)
    }

    fun disconnect() {
        bleRepository.disconnect()
    }

    fun updateHeartRate() {
        bleRepository.refreshHeartRate()
    }
}