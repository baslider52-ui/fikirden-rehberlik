package com.example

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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.example.core.UpdateConfig
import com.example.core.configureAppCheck
import com.example.ui.FikirdenApp
import com.example.ui.theme.FikirdenTheme

class MainActivity : ComponentActivity() {
    private val openUpdatesSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)
        handleNavigationIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE)
        )
        setContent {
            FikirdenTheme(darkTheme = false) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FikirdenApp(openUpdatesSignal = openUpdatesSignal.intValue)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        if (intent == null) return
        val shouldOpenUpdates =
            intent.getBooleanExtra(UpdateConfig.EXTRA_OPEN_UPDATES, false) ||
                intent.getStringExtra("action") == "open_updates" ||
                intent.getStringExtra("type") == "APP_UPDATE"
        if (shouldOpenUpdates) {
            openUpdatesSignal.intValue += 1
            intent.removeExtra(UpdateConfig.EXTRA_OPEN_UPDATES)
            if (intent.getStringExtra("action") == "open_updates") {
                intent.removeExtra("action")
            }
            if (intent.getStringExtra("type") == "APP_UPDATE") {
                intent.removeExtra("type")
            }
        }
    }
}
