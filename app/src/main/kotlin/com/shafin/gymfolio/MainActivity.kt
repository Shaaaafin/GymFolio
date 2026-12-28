package com.shafin.gymfolio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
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
            val prefs by app.preferences.preferences.collectAsStateWithLifecycle(initialValue = AppPreferences())
            GymFolioTheme(prefs = prefs) {
                GymFolioApp(app = app, prefs = prefs)
            }
        }
    }
}
