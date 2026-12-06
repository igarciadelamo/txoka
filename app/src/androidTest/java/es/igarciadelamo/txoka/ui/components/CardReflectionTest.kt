package es.igarciadelamo.txoka.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import es.igarciadelamo.txoka.domain.library.LibraryCategory
import es.igarciadelamo.txoka.domain.library.LibraryCategoryIcon
import es.igarciadelamo.txoka.domain.library.LibraryOrganization
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.ui.library.LibraryCoverFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardReflectionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun floorMirrorsTheBottomOfTheLiveFaceAndFadesToBlack() {
        var leftInk by mutableStateOf(Color.Red)
        compose.setContent {
            ReflectedCard(Modifier.width(240.dp).background(Color.Black).testTag("reflection")) {
                Canvas(Modifier.fillMaxSize().testTag("face")) {
                    drawRect(Color.Blue)
                    val halfWidth = size.width / 2
                    drawRect(leftInk, Offset(0f, size.height * .9f), Size(halfWidth, size.height * .1f))
                    drawRect(Color.Green, Offset(halfWidth, size.height * .9f), Size(halfWidth, size.height * .1f))
                }
            }
        }
        val image = compose.onNodeWithTag("reflection")
        val pixels = image.captureToImage().toPixelMap()
        val face = pixels.width / PHYSICAL_CARD_RATIO
        val stageBounds = image.fetchSemanticsNode().boundsInRoot
        val faceBounds = compose.onNodeWithTag("face").fetchSemanticsNode().boundsInRoot
        assertEquals(faceBounds.top - stageBounds.top, stageBounds.bottom - faceBounds.bottom, 1f)
        val headroom = (pixels.height - face) / 2f
        val left = pixels.width / 4
        val right = left * 3
        val near = (headroom + 1.035f * face).toInt()
        val far = (headroom + 1.12f * face).toInt()
        assertTrue(pixels[left, (headroom / 2).toInt()].blue < .04f)
        val leftMirror = pixels[left, near]
        val rightMirror = pixels[right, near]
        assertTrue(leftMirror.red in 0.15f..0.55f && leftMirror.green < .04f)
        assertTrue(rightMirror.green in 0.15f..0.55f && rightMirror.red < .04f)
        assertTrue(pixels[left, far].blue > pixels[left, far].red)
        assertTrue(pixels[right, pixels.height - 1].green < .04f)
        compose.runOnIdle { leftInk = Color.Green }
        val updated = image.captureToImage().toPixelMap()[left, near]
        assertTrue(updated.green > .15f && updated.red < .04f)
    }

    @Test
    fun landscapeGalleryClipsNeighbourCardsAtTheNavigationRail() {
        val contacts = (1L..5L).map { ReceivedContact(id = it, name = "Card $it") }
        val category = LibraryCategory("work", "Work", LibraryCategoryIcon.WORK, RgbColor(228, 60, 42))
        val library = LibraryOrganization(
            categories = listOf(category),
            assignments = contacts.associate { it.id to category.id },
        )
        compose.setContent {
            Row(Modifier.size(width = 320.dp, height = 125.dp).testTag("gallery")) {
                Box(Modifier.fillMaxHeight().width(96.dp).background(Color.Green))
                LibraryCoverFlow(
                    contacts, library, rememberPagerState(initialPage = 2) { contacts.size }, landscape = true,
                    onOpenCard = {}, onOpenContact = {}, onFavorite = { _, _ -> }, onOrganize = {}, onCentered = {},
                    modifier = Modifier.weight(1f), visible = false,
                )
            }
        }
        val pixels = compose.onNodeWithTag("gallery").captureToImage().toPixelMap()
        val railEdge = pixels.width * 96 / 320
        for (y in 0 until pixels.height) {
            val rail = pixels[railEdge - 3, y]
            assertTrue("Card drawn over rail at y=$y: $rail", rail.green > .98f && rail.red < .02f)
        }
    }

    @Test
    fun bothCategoryColoursContinueIntoADarkTintedFloor() {
        compose.setContent {
            Box(Modifier.size(220.dp, 150.dp).cardStageBackground(Color.Red, Color.Blue).testTag("backdrop"))
        }
        val pixels = compose.onNodeWithTag("backdrop").captureToImage().toPixelMap()
        val topLeft = pixels[2, 1]
        val topRight = pixels[pixels.width - 3, 1]
        val midLeft = pixels[2, pixels.height / 2]
        val floorLeft = pixels[2, pixels.height - 2]
        val floorRight = pixels[pixels.width - 3, pixels.height - 2]
        assertTrue(topLeft.red > .94f && topRight.blue > .94f)
        assertTrue(midLeft.red in 0.05f..0.85f)
        assertTrue(floorLeft.red in 0.06f..0.1f && floorLeft.green < .01f && floorLeft.blue < .01f)
        assertTrue(floorRight.blue in 0.06f..0.1f && floorRight.red < .01f && floorRight.green < .01f)
    }
}
