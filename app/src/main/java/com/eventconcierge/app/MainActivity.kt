package com.eventconcierge.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.eventconcierge.app.auth.FacebookLoginBridge
import com.eventconcierge.app.ui.theme.EventConciergeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EventConciergeTheme {
                EventConciergeApp()
            }
        }
    }

    @Suppress("DEPRECATION")
    @Deprecated("Facebook SDK still routes login results through onActivityResult.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!FacebookLoginBridge.onActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }
}
