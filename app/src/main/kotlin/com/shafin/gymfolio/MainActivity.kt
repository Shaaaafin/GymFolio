package com.shafin.gymfolio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shafin.gymfolio.data.prefs.AppPreferences
import com.shafin.gymfolio.ui.GymFolioApp
import com.shafin.gymfolio.ui.theme.GymFolioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as GymFolioApplication
        setContent {
            // Wait for DataStore to emit the persisted preferences before deciding
            // between Onboarding and Home so returning users never see a fresh-install flash.
            val prefs by app.preferences.preferences.collectAsStateWithLifecycle<AppPreferences?>(initialValue = null)
            val loadedPrefs = prefs
            if (loadedPrefs == null) {
                val bg = if (isSystemInDarkTheme()) Color.Black else Color(0xFFF1F3F8)
                Box(modifier = Modifier.fillMaxSize().background(bg))
            } else {
                GymFolioTheme(prefs = loadedPrefs) {
                    GymFolioApp(app = app, prefs = loadedPrefs)
                }
            }
        }
    }
}
