package com.haseeb.unplug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.haseeb.unplug.app.UnplugApplication
import com.haseeb.unplug.core.ui.theme.UnplugTheme
import com.haseeb.unplug.nav.AppNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as UnplugApplication).container
        setContent {
            UnplugTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(container)
                }
            }
        }
    }
}
