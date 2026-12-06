package com.lumi.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumi.music.data.LumiSettings
import com.lumi.music.playback.PlayerConnection
import com.lumi.music.ui.LumiRoot
import com.lumi.music.ui.theme.LumiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LumiApplication).container
        PlayerConnection.init(this, container.repository)
        setContent {
            val settings by container.settingsStore.settings
                .collectAsStateWithLifecycle(initialValue = LumiSettings())
            LumiTheme(amoled = settings.amoled, accent = Color(settings.accent)) {
                LumiRoot(container)
            }
        }
    }
}
