package es.igarciadelamo.txoka.ui.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardTextStyle
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.profile.TextFinish
import es.igarciadelamo.txoka.domain.profile.TextSize
import es.igarciadelamo.txoka.ui.components.CardMotion
import es.igarciadelamo.txoka.ui.components.FinishedCardText

@Composable
internal fun LetteringPreview(finish: TextFinish, color: RgbColor?) {
    FinishedCardText(
        text = stringResource(R.string.appearance_sample_letters),
        finish = CardTextStyle(finish = finish, size = TextSize.M, color = color),
        motion = CardMotion(.15f, -.1f),
        baseSize = 24.sp,
    )
}
