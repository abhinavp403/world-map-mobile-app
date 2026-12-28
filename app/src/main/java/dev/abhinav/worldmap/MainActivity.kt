package dev.abhinav.worldmap

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhinav.worldmap.data.Speaker
import dev.abhinav.worldmap.data.ThemeMode
import dev.abhinav.worldmap.ui.app.AppViewModel
import dev.abhinav.worldmap.ui.app.WorldMapScaffold
import dev.abhinav.worldmap.ui.common.LocalSpeaker
import dev.abhinav.worldmap.ui.theme.WorldMapTheme
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModel()
    private val speaker: Speaker by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode = viewModel.themeMode.collectAsStateWithLifecycle().value ?: return@setContent
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            WorldMapTheme(darkTheme) {
                CompositionLocalProvider(LocalSpeaker provides speaker) {
                    WorldMapScaffold(
                        themeMode = themeMode,
                        onThemeModeChange = viewModel::setThemeMode,
                        speechUnavailable = speaker.unavailable,
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) speaker.stop()
    }
}
