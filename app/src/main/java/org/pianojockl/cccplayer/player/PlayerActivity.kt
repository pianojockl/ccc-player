package org.pianojockl.cccplayer.player

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.pianojockl.cccplayer.ui.simpleViewModelFactory
import org.pianojockl.cccplayer.ui.theme.CccPlayerTheme

class PlayerActivity : ComponentActivity() {

    private val session: PlayerSession by lazy { PlayerContract.session(intent) }

    private val viewModel: PlayerViewModel by viewModels {
        simpleViewModelFactory { PlayerViewModel(application, session) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (session.url.isBlank()) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            CccPlayerTheme {
                PlayerScreen(
                    viewModel = viewModel,
                    onBack = { finish() },
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onStop() {
        viewModel.onHostStopped()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onStop()
    }
}
