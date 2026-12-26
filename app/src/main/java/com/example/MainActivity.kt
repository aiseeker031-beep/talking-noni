package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TalkingMiloApp
import com.example.ui.theme.TalkingMiloTheme
import com.example.viewmodel.TalkingMiloViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TalkingMiloTheme {
                val viewModel: TalkingMiloViewModel = viewModel()
                TalkingMiloApp(viewModel = viewModel)
            }
        }
    }
}
