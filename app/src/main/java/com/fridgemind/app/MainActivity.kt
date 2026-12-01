package com.fridgemind.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fridgemind.app.ui.FridgeMindRoot
import com.fridgemind.app.ui.theme.FridgeMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Target SDK 35+ forces edge-to-edge; opt in explicitly so insets behave the same on every OS version.
        enableEdgeToEdge()
        setContent { FridgeMindTheme { FridgeMindRoot() } }
    }
}
