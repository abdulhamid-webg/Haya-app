package com.example

import android.app.Application
import com.example.core.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HayaApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.shizukuRepository.startMonitoring()
        appScope.launch {
            runCatching { container.enforcementEngine.reconcile("app_start") }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        container.shizukuRepository.stopMonitoring()
    }
}
