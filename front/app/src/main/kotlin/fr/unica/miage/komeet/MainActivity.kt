package fr.unica.miage.komeet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.unica.miage.komeet.data.local.Appearance
import fr.unica.miage.komeet.data.local.AppearanceStore
import fr.unica.miage.komeet.navigation.KoMeetNavHost
import fr.unica.miage.komeet.ui.theme.MeetMeTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val appearanceStore: AppearanceStore by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appearance by appearanceStore.appearance.collectAsStateWithLifecycle(initialValue = null)
            val selected = appearance ?: return@setContent
            val darkTheme = when (selected) {
                Appearance.LIGHT -> false
                Appearance.DARK -> true
                Appearance.SYSTEM -> isSystemInDarkTheme()
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            MeetMeTheme(darkTheme = darkTheme) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    KoMeetNavHost(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}
