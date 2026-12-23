package com.tom7.gene

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        val initialPersonId = savedInstanceState?.getLong("person_id", intent?.getLongExtra("person_id", -1L) ?: -1L)
            ?: intent?.getLongExtra("person_id", -1L)
            ?: -1L
        val openCapture = intent?.getBooleanExtra("open_capture", false) == true
        setContent {
            GeneApp(initialPersonId = initialPersonId, initialOpenCapture = openCapture)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }
}
