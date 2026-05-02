package com.example.heartratemonitor

import android.app.Application
import com.example.heartratemonitor.di.AppContainer

class HeartRateApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}