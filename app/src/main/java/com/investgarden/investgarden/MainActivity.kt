package com.investgarden.investgarden

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.investgarden.investgarden.data.Storage
import com.investgarden.investgarden.state.AppState
import com.investgarden.investgarden.ui.MainScreen
import com.investgarden.investgarden.ui.theme.InvestGardenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val storage = Storage(applicationContext)
        val state = ViewModelProvider(this, AppState.Factory(storage, applicationContext))[AppState::class.java]

        setContent {
            val profile by state.profile.collectAsStateWithLifecycle()
            InvestGardenTheme(dark = profile.darkMode) {
                MainScreen(state)
            }
        }
    }
}
