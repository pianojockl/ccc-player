package org.pianojockl.cccplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.pianojockl.cccplayer.ui.CccPlayerApp
import org.pianojockl.cccplayer.ui.theme.CccPlayerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as CccPlayerApplication).container
        setContent {
            CccPlayerTheme {
                CccPlayerApp(container)
            }
        }
    }
}
