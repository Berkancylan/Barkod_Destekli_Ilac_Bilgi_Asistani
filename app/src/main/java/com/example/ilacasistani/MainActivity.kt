package com.example.ilacasistani

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ilacasistani.ui.IlacApp
import com.example.ilacasistani.ui.IlacViewModel
import com.example.ilacasistani.ui.theme.IlacAsistaniTheme

class MainActivity : ComponentActivity() {
    private val model by viewModels<IlacViewModel> { AppContainer(applicationContext).factory }

    // Temayı ve ekranı buradan ayağa kaldırırız.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = transparent, navigationBarStyle = transparent)
        preferHighRefreshRate()

        setContent {
            val ui by model.state.collectAsStateWithLifecycle()
            IlacAsistaniTheme(ui.theme) {
                IlacApp(ui, model)
            }
        }
    }

    @Suppress("DEPRECATION")
    // Destekleyen telefonda 120 Hz'e yaklaşırız.
    private fun preferHighRefreshRate() {
        val screen = if (Build.VERSION.SDK_INT >= 30) display ?: return else windowManager.defaultDisplay
        val current = screen.mode
        // Çözünürlüğü değiştirmeden 120 Hz'e en yakın desteklenen hızı istiyoruz.
        val rate = screen.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
            .map { it.refreshRate }
            .filter { it > 60.5f && it <= 120.5f }
            .maxOrNull() ?: return
        window.attributes = window.attributes.apply { preferredRefreshRate = rate }
    }
}
