package es.igarciadelamo.txoka

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import es.igarciadelamo.txoka.domain.settings.ThemeRepository
import es.igarciadelamo.txoka.nfc.NfcReader
import es.igarciadelamo.txoka.ui.TxokaApp
import es.igarciadelamo.txoka.ui.theme.TxokaTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var nfcReader: NfcReader

    @Inject
    lateinit var themeRepository: ThemeRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        var themeReady = false
        splash.setKeepOnScreenCondition { !themeReady }
        nfcReader.handle(intent)
        setContent {
            val mode by themeRepository.mode.collectAsStateWithLifecycle(initialValue = null)
            val dark = (mode ?: return@setContent).isDark(isSystemInDarkTheme())
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                themeReady = true
            }
            TxokaTheme(darkTheme = dark) {
                TxokaApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcReader.start(this)
    }

    override fun onPause() {
        nfcReader.stop(this)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        nfcReader.handle(intent)
    }
}
