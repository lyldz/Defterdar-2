package com.example.defterdar

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.defterdar.ui.DefterdarApp
import com.example.defterdar.ui.theme.DefterdarTheme
import com.example.defterdar.update.NotificationHelper
import com.example.defterdar.update.UpdateCheckJobService

class MainActivity : ComponentActivity() {
  private var openUpdateSignal by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Arka plan 6 saatlik sessiz güncelleme kontrolünü ve bildirim kanallarını güvenli şekilde başlat
    runCatching { UpdateCheckJobService.schedulePeriodic(applicationContext) }
    if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_UPDATE, false) == true) {
      openUpdateSignal += 1
    }

    // Aydınlık tema üst/alt çubuğunda koyu sistem ikonlarını garanti altına al
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    )
    setContent {
      DefterdarTheme(darkTheme = false) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          DefterdarApp(openUpdateSignal = openUpdateSignal)
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_UPDATE, false)) {
      openUpdateSignal += 1
    }
  }
}
