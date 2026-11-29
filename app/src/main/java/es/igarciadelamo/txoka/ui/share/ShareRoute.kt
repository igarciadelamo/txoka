package es.igarciadelamo.txoka.ui.share

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ShareRoute(
    onOpenReceived: () -> Unit,
    onOpenSettings: () -> Unit,
    onCreateCard: () -> Unit,
    onEditProfile: () -> Unit,
    onScanQr: () -> Unit,
    modifier: Modifier = Modifier,
    receiveRequested: Boolean = false,
    onReceiveRequestConsumed: () -> Unit = {},
    viewModel: ShareViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(receiveRequested) {
        if (receiveRequested) {
            viewModel.onReceiveRequested()
            onReceiveRequestConsumed()
        }
    }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshNfcStatus()
        onPauseOrDispose { }
    }

    ShareScreen(
        profile = state.profile,
        role = state.role,
        nfc = state.nfc,
        onOpenReceived = onOpenReceived,
        onOpenSettings = onOpenSettings,
        onCreateCard = onCreateCard,
        onEditProfile = onEditProfile,
        onScanQr = onScanQr,
        onRoleSelected = viewModel::onRoleSelected,
        onCancelReturn = viewModel::onCancelReturn,
        requireUnlock = state.requireUnlock,
        cardTooLarge = state.cardTooLarge,
        modifier = modifier,
    )
}

/**
 * Keeps the screen awake while the card is being advertised, because HCE only answers with the
 * display on.
 */
@Composable
fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
