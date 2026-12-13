package es.igarciadelamo.txoka.ui.profile

import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.TextFinish
import es.igarciadelamo.txoka.domain.profile.TextSize

internal val CardBackground.label: Int
    get() = when (this) {
        CardBackground.GRADIENT -> R.string.appearance_gradient
        CardBackground.HOLOGRAM -> R.string.appearance_hologram
        CardBackground.STAINED_GLASS -> R.string.appearance_bg_stained_glass
        CardBackground.NACRE -> R.string.appearance_bg_nacre
        CardBackground.BRUSHED_METAL -> R.string.appearance_bg_brushed_metal
        CardBackground.FLAT -> R.string.appearance_flat
    }

internal val TextFinish.label: Int
    get() = when (this) {
        TextFinish.PLAIN -> R.string.appearance_plain
        TextFinish.EMBOSSED -> R.string.appearance_embossed
        TextFinish.RAISED -> R.string.appearance_raised
        TextFinish.FRAME -> R.string.appearance_frame
        TextFinish.METAL -> R.string.appearance_metal
        TextFinish.BUBBLE -> R.string.appearance_bubble
    }

internal val TextSize.label: Int
    get() = when (this) {
        TextSize.S -> R.string.appearance_size_small
        TextSize.M -> R.string.appearance_size_medium
        TextSize.L -> R.string.appearance_size_large
        TextSize.XL -> R.string.appearance_size_extra_large
    }
