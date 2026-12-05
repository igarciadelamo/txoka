package es.igarciadelamo.txoka.domain.profile

/** Rendering capabilities never change the appearance stored or shared with another device. */
object CardAppearanceSupport {
    const val MOSAICS = false
    const val EFFECTS = false

    fun canRender(appearance: CardAppearance): Boolean =
        (MOSAICS || appearance.mosaic == CardMosaic.NONE) && (EFFECTS || appearance.effect == CardEffect.NONE)
}
