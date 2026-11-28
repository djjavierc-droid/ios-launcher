package com.ioslauncher.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import com.ioslauncher.app.data.AppRepository
import com.ioslauncher.app.ui.HomeScreen
import com.ioslauncher.app.ui.theme.IosLauncherTheme

/**
 * Actividad principal del launcher. Se registra como HOME en el
 * manifiesto: el usuario la elige como launcher por defecto y el botón
 * de inicio vuelve siempre aquí.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = AppRepository(applicationContext)
        setContent {
            IosLauncherTheme(darkTheme = isSystemInDarkTheme()) {
                HomeScreen(repository = repository)
            }
        }
    }
}
