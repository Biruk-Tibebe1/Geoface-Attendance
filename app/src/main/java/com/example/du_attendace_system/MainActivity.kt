package com.example.du_attendace_system

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.rememberNavController
import com.example.du_attendace_system.ui.navigation.AppNavGraph
import com.example.du_attendace_system.ui.theme.Du_Attendace_systemTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val navController = rememberNavController()
            var darkTheme by rememberSaveable { mutableStateOf(false) }

            Du_Attendace_systemTheme(darkTheme = darkTheme) {
                AppNavGraph(
                    navController = navController,
                    darkTheme = darkTheme,
                    onDarkThemeChange = { darkTheme = it }
                )
            }
        }
    }
}
