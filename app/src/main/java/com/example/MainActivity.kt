package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.navigation.StickReelApp
import com.example.ui.theme.StickReelTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required before setContent, ViewModels, or any Firebase AI Logic call.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            StickReelTheme(darkTheme = true) {
                StickReelApp()
            }
        }
    }
}
