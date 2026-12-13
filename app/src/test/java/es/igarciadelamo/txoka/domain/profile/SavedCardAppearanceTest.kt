package es.igarciadelamo.txoka.domain.profile

import org.junit.Assert.assertEquals
import org.junit.Test

class SavedCardAppearanceTest {
    @Test
    fun `all backgrounds and text choices survive encoding`() {
        CardBackground.entries.forEach { background ->
            TextFinish.entries.forEach { finish ->
                TextSize.entries.forEach { size ->
                    val appearance = CardAppearance(
                        background = background,
                        name = CardTextStyle(finish, size, RgbColor(10, 20, 30)),
                        data = CardTextStyle(finish, size, RgbColor(40, 50, 60)),
                    )
                    assertEquals(appearance, CardAppearanceCodec.decode(CardAppearanceCodec.encode(appearance)))
                }
            }
        }
    }

    @Test
    fun `background edits retain other fields from an earlier preview`() {
        val original = CardAppearanceCodec.decode("1:cGgFoA")
        val saved = requireNotNull(original)
        for (background in CardBackground.entries) {
            val edited = saved.copy(background = background)
            val reopened = requireNotNull(CardAppearanceCodec.decode(CardAppearanceCodec.encode(edited)))
            assertEquals(background, reopened.background)
            assertEquals(saved, reopened.copy(background = saved.background))
        }
    }
}
