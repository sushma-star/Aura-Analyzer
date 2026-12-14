package com.sushma.auraanalyzer

import android.app.Application
import android.content.Context
import com.sushma.auraanalyzer.data.HistoryRepository
import com.sushma.auraanalyzer.domain.ScanRecorder
import com.sushma.auraanalyzer.sensors.SensorHub

/** Tiny service locator — one shared instance of each dependency. */
class AppContainer(context: Context) {
    val history = HistoryRepository(context)
    val sensors = SensorHub(context)
    val recorder = ScanRecorder(context, history)
}

class AuraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as AuraApp).container
