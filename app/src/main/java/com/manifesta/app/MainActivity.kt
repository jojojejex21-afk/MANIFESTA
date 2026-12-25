package com.manifesta.app

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.manifesta.app.data.LanguageStore
import com.manifesta.app.ui.ManifestaApp
import com.manifesta.app.ui.theme.ManifestaTheme

// FragmentActivity diperlukan oleh BiometricPrompt; tetap kompatibel dengan Compose.
class MainActivity : FragmentActivity() {

    private val journalLock
        get() = (application as ManifestaApplication).container.journalLock

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageStore.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ManifestaTheme {
                ManifestaApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        journalLock.onForegrounded()
    }

    override fun onStop() {
        journalLock.onBackgrounded()
        super.onStop()
    }
}
