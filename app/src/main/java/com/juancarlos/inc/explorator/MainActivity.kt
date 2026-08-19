package com.juancarlos.inc.explorator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.juancarlos.inc.explorator.ui.ExploratorApp
import com.juancarlos.inc.explorator.ui.theme.ExploratorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExploratorTheme {
                ExploratorApp()
            }
        }
    }
}