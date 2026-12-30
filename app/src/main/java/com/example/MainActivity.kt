package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import com.example.player.ExtremePlayerViewModel
import com.example.ui.theme.ExtremePlayerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ExtremePlayerViewModel by viewModels()
    private val incomingUriState = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        handleIntent(intent)

        setContent {
            ExtremePlayerTheme {
                ExtremePlayerApp(
                    viewModel = viewModel,
                    incomingUri = incomingUriState.value,
                    onConsumeIncomingUri = { incomingUriState.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                incomingUriState.value = uri
            }
        }
    }
}
