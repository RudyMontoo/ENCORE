package com.example.saathi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.navigation.SaathiNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SaathiTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SaathiNavHost(Modifier.padding(innerPadding))
                }
            }
        }
    }
}
