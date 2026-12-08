package com.gardemanger.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.gardemanger.app.ui.GardeMangerRoot
import com.gardemanger.app.ui.theme.GardeMangerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Target SDK 35+ forces edge-to-edge; opt in explicitly so insets behave the same on every OS version.
        enableEdgeToEdge()
        setContent { GardeMangerTheme { GardeMangerRoot() } }
    }
}
