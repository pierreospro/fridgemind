package com.fridgemind.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fridgemind.app.ui.FridgeMindRoot
import com.fridgemind.app.ui.theme.FridgeMindTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FridgeMindTheme { FridgeMindRoot() } }
    }
}
