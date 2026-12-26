package com.glassframe.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.glassframe.studio.data.ThemeRepository
import com.glassframe.studio.shizuku.ShizukuManager
import com.glassframe.studio.ui.GlassFrameApp
import com.glassframe.studio.ui.theme.GlassFrameTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ShizukuManager.init(applicationContext)

        val repository = ThemeRepository(applicationContext)

        setContent {
            var config by remember { mutableStateOf(repository.loadActiveConfig()) }

            GlassFrameTheme(config = config) {
                GlassFrameApp(
                    config = config,
                    repository = repository,
                    onConfigChange = { updated ->
                        config = updated
                        repository.saveActiveConfig(updated)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ShizukuManager.refreshStatus(applicationContext)
    }
}
