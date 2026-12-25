package com.manifesta.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ManifestaApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Memastikan alarm aktif tetap terjadwal setiap aplikasi dimulai.
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { container.reminderRepository.rescheduleAll() }
        }
    }
}
