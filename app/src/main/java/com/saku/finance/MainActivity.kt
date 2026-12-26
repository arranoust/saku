package com.saku.finance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.saku.finance.ui.SakuApp
import com.saku.finance.ui.state.SakuViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val app = application as SakuApplication
        val viewModel = ViewModelProvider(
            this,
            SakuViewModel.Factory(app.repository),
        )[SakuViewModel::class.java]

        splashScreen.setKeepOnScreenCondition { !viewModel.uiState.value.isReady }
        enableEdgeToEdge()

        setContent {
            SakuApp(viewModel = viewModel)
        }
    }
}
