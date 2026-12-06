package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.ui.profile.AppearanceMotionControls
import es.igarciadelamo.txoka.ui.theme.Spacing

/** Uses the current window orientation without changing the activity's rotation policy. */
@Composable
fun CardViewer(profile: Profile, onDismiss: () -> Unit, stageStart: Color? = null, stageEnd: Color? = null) {
    val motion = rememberCardMotionController()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            CardViewerSystemBars(immersive = maxWidth > maxHeight)
            val actions: @Composable () -> Unit = {
                ViewerActions(onDismiss)
            }
            val card: @Composable (Modifier) -> Unit = { modifier ->
                CardPresentationStage(
                    profile = profile,
                    modifier = modifier,
                    motion = motion.motion,
                    stageStart = stageStart,
                    stageEnd = stageEnd,
                    reflected = true,
                )
            }
            ViewerLayout(
                modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                card = card,
                actions = actions,
                motionControls = { stacked ->
                    AppearanceMotionControls(motion, stacked = stacked)
                },
            )
        }
    }
}

@Composable
private fun CardViewerSystemBars(immersive: Boolean) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    val lightBackground = MaterialTheme.colorScheme.background.luminance() > .5f
    DisposableEffect(window, view, lightBackground, immersive) {
        val controller = WindowCompat.getInsetsController(window, view)
        val previousStatusBars = controller.isAppearanceLightStatusBars
        val previousNavigationBars = controller.isAppearanceLightNavigationBars
        val previousBehavior = controller.systemBarsBehavior
        val insets = ViewCompat.getRootWindowInsets(view)
        val statusWasVisible = insets?.isVisible(WindowInsetsCompat.Type.statusBars()) ?: true
        val navigationWasVisible = insets?.isVisible(WindowInsetsCompat.Type.navigationBars()) ?: true
        controller.isAppearanceLightStatusBars = lightBackground
        controller.isAppearanceLightNavigationBars = lightBackground
        if (immersive) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller.isAppearanceLightStatusBars = previousStatusBars
            controller.isAppearanceLightNavigationBars = previousNavigationBars
            controller.systemBarsBehavior = previousBehavior
            if (statusWasVisible) {
                controller.show(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            }
            if (navigationWasVisible) {
                controller.show(WindowInsetsCompat.Type.navigationBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            }
        }
    }
}

@Composable
private fun ViewerLayout(
    modifier: Modifier,
    card: @Composable (Modifier) -> Unit,
    actions: @Composable () -> Unit,
    motionControls: @Composable (Boolean) -> Unit,
) {
    BoxWithConstraints(modifier) {
        if (maxWidth > maxHeight) {
            val railWidth = minOf(120.dp, maxWidth * .4f)
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                card(Modifier.weight(1f).fillMaxHeight())
                Column(
                    Modifier.width(railWidth).fillMaxHeight().verticalScroll(rememberScrollState()).padding(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically),
                ) {
                    actions()
                    motionControls(true)
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md, Alignment.CenterVertically),
            ) {
                actions()
                card(Modifier.fillMaxWidth().aspectRatio(REFLECTED_CARD_RATIO))
                motionControls(false)
            }
        }
    }
}

@Composable
private fun ViewerActions(onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.card_viewer_close))
        }
    }
}

/** The measured stage owns the card and its reflection. Its sibling controls keep their own layout space. */
@Composable
internal fun CardPresentationStage(
    profile: Profile,
    modifier: Modifier,
    motion: CardMotion? = null,
    paused: Boolean = false,
    stageStart: Color? = null,
    stageEnd: Color? = null,
    reflected: Boolean = false,
) {
    val backdrop = if (reflected) {
        Modifier.cardStageBackground(
            stageStart ?: profile.card.accent.toComposeColor(),
            stageEnd ?: stageStart ?: profile.card.accent2.toComposeColor(),
        )
    } else {
        Modifier
    }
    BoxWithConstraints(
        modifier.then(backdrop).padding(Spacing.xs)
            .testTag("card-presentation-stage").semantics { testTagsAsResourceId = true },
        contentAlignment = Alignment.Center,
    ) {
        val ratio = if (reflected) REFLECTED_CARD_RATIO else PHYSICAL_CARD_RATIO
        val cardWidth = minOf(maxWidth, maxHeight * ratio)
        val card: @Composable () -> Unit = {
            ContactCard(
                profile = profile,
                motion = motion,
                paused = paused,
            )
        }
        if (reflected) {
            ReflectedCard(Modifier.width(cardWidth), card)
        } else {
            Box(Modifier.width(cardWidth).aspectRatio(PHYSICAL_CARD_RATIO)) { card() }
        }
    }
}
