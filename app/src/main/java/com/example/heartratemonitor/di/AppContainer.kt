package com.example.heartratemonitor.di

import android.content.Context
import com.example.heartratemonitor.data.ble.BleManager
import com.example.heartratemonitor.data.repository.BleRepositoryImpl
import com.example.heartratemonitor.domain.repository.BleRepository

class AppContainer(context: Context) {
    private val bleManager = BleManager(context)
    val bleRepository: BleRepository = BleRepositoryImpl(bleManager)
}