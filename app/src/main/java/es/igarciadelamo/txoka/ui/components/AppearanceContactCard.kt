package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.SocialHandle
import es.igarciadelamo.txoka.domain.profile.SocialNetwork
import es.igarciadelamo.txoka.ui.theme.Corners

@Composable
internal fun AppearanceContactCard(
    profile: Profile,
    motion: CardMotion?,
    onSurfaceLuminance: ((Float) -> Unit)? = null,
) {
    val appearance = requireNotNull(profile.card.appearance)
    val pose = (motion ?: rememberCardMotionController().motion).bounded()
    val shape = RoundedCornerShape(Corners.card)
    val rows = remember(profile) {
        listOf(profile.phone, profile.email, profile.linkedin, profile.instagram).count { !it.isNullOrBlank() }
    }
    // Materials decide their own lightness, so the lettering the user did not colour waits for it.
    // The keys match the ones the material renderer restarts on: a finish change keeps the tone.
    var surfaceLuminance by remember(
        appearance.background,
        profile.card.accent,
        profile.card.accent2,
        appearance.topRight,
        appearance.bottomLeft,
    ) { mutableStateOf<Float?>(null) }
    val name = appearance.name.colouredOn(profile.card, surfaceLuminance)
    val data = appearance.data.colouredOn(profile.card, surfaceLuminance)
    Box(
        Modifier
            .fillMaxSize()
            .shadow(16.dp, shape)
            .clip(shape)
            .semantics(mergeDescendants = true) {},
    ) {
        CardMaterialLayer(profile.card, pose, Modifier.matchParentSize()) {
            surfaceLuminance = it
            onSurfaceLuminance?.invoke(it)
        }
        Column(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(if (rows >= 3) 4.dp else 8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FinishedCardText(
                    text = profile.name.ifBlank { stringResource(R.string.profile_name_placeholder) },
                    finish = name,
                    motion = pose,
                    baseSize = 29.sp,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    maxLines = if (rows >= 3) 1 else 2,
                )
                Text(
                    text = profile.initials,
                    modifier = Modifier.padding(start = 8.dp)
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = .15f), CircleShape)
                        .border(1.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = .25f), CircleShape)
                        .padding(9.dp).clearAndSetSemantics {},
                    color = name.effectiveColor.toComposeColor(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            AppearanceContactRows(profile, data, pose, maxLines = if (rows <= 1) 2 else 1)
        }
        Text(
            text = "TXOKA",
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 14.dp)
                .clearAndSetSemantics {},
            color = data.effectiveColor.toComposeColor().copy(alpha = .65f),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
        )
    }
}

@Composable
private fun AppearanceContactRows(profile: Profile, style: CardTextStyle, pose: CardMotion, maxLines: Int) {
    val color = style.effectiveColor.toComposeColor()
    profile.phone?.takeIf(String::isNotBlank)?.let {
        AppearanceDetail(it, style, pose, maxLines) {
            Icon(Icons.Filled.Phone, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
    }
    profile.email?.takeIf(String::isNotBlank)?.let {
        AppearanceDetail(it, style, pose, maxLines) {
            Icon(Icons.Filled.Email, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
    }
    listOf(SocialNetwork.LinkedIn to profile.linkedin, SocialNetwork.Instagram to profile.instagram)
        .forEach { (network, handle) ->
            handle?.takeIf(String::isNotBlank)?.let {
                AppearanceDetail(
                    SocialHandle.display(network, it),
                    style,
                    pose,
                    maxLines = maxLines,
                    description = stringResource(
                        R.string.social_handle_description,
                        network.label(),
                        SocialHandle.display(network, it),
                    ),
                ) {
                    SocialIcon(network, color, Modifier.size(16.dp))
                }
            }
        }
}

@Composable
private fun AppearanceDetail(
    value: String,
    style: CardTextStyle,
    motion: CardMotion,
    maxLines: Int,
    description: String? = null,
    icon: @Composable () -> Unit,
) {
    FinishedCardText(
        text = value,
        finish = style,
        motion = motion,
        baseSize = 14.sp,
        maxLines = maxLines,
        leading = icon,
        modifier = if (description == null) {
            Modifier
        } else {
            Modifier.clearAndSetSemantics { contentDescription = description }
        },
    )
}
