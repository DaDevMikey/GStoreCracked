package com.samsung.sdcc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.samsung.sdcc.ui.main.MainScreen
import com.samsung.sdcc.ui.theme.LocalOneUiPalette
import com.samsung.sdcc.ui.theme.OneUiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OneUiTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LocalOneUiPalette.current.bg)
                ) {
                    MainScreen()
                }
            }
        }
    }
}
