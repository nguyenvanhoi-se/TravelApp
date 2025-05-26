package com.example.traveltour

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.example.traveltour.navigation.AppNav
import com.example.traveltour.ui.theme.TravelTourTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TravelTourTheme {
                Surface {
                    val navController = rememberNavController()
                    AppNav(navController = navController)
                }
            }
        }
    }
}
