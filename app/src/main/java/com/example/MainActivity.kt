package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.MainCalculatorScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CalculatorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Calculator ViewModel
        val viewModel = ViewModelProvider(this)[CalculatorViewModel::class.java]

        setContent {
            val isDark by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()

            MyApplicationTheme(
                darkTheme = isDark,
                appThemeColor = themeColor
            ) {
                MainCalculatorScreen(viewModel = viewModel)
            }
        }
    }
}
