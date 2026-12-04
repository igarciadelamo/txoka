package es.igarciadelamo.txoka.ui.received

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.library.LibraryCategory
import es.igarciadelamo.txoka.domain.library.LibraryCategoryIcon
import es.igarciadelamo.txoka.domain.library.LibraryOrganization
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.ui.theme.TxokaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryCategoryPagerTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val cards = (1L..7L).map { ReceivedContact(id = it, name = "Card $it") }
    private val friends = cards.subList(2, 4)
    private val category = LibraryCategory("friends", "Friends", LibraryCategoryIcon.FRIENDS, RgbColor(80, 70, 180))
    private val initial = ReceivedListUiState(
        contacts = cards,
        allContacts = cards,
        hasContacts = true,
        isLoading = false,
        organization = LibraryOrganization(
            categories = listOf(category),
            assignments = friends.associate { it.id to category.id },
        ),
    )

    @Test
    fun categoryFilterShrinksAndExpandsWithoutLosingTheCenteredCard() {
        var state by mutableStateOf(initial)
        showLibrary({ state }) { id ->
            state = state.copy(categoryFilterId = id, contacts = if (id == category.id) friends else cards)
        }
        repeat(2) { compose.onNodeWithContentDescription(context.getString(R.string.library_next)).performClick() }
        assertPosition(3, 7)
        repeat(4) {
            compose.onNodeWithText(context.getString(R.string.library_filter_categories)).performClick()
            compose.onNode(hasText(category.name) and hasClickAction()).performClick()
            assertPosition(1, 2)
            compose.onNode(hasText(category.name) and hasClickAction()).performClick()
            compose.onNodeWithText(context.getString(R.string.library_filter_all_categories)).performClick()
            assertPosition(3, 7)
        }
        compose.onNodeWithContentDescription(context.getString(R.string.library_open_card, "Card 3")).performClick()
        compose.onNode(hasText("Card 3") and hasAnyAncestor(isDialog()), useUnmergedTree = true).assertExists()
    }

    @Test
    fun reorderingAndRemovingContactsKeepsPagerAndActionsConsistent() {
        var state by mutableStateOf(initial)
        showLibrary({ state }) {}
        repeat(5) { compose.onNodeWithContentDescription(context.getString(R.string.library_next)).performClick() }
        assertPosition(6, 7)
        compose.runOnIdle { state = state.copy(contacts = cards.reversed()) }
        assertPosition(2, 7)
        compose.runOnIdle { state = state.copy(contacts = cards.take(2), allContacts = cards.take(2)) }
        assertPosition(1, 2)
        compose.runOnIdle { state = state.copy(contacts = emptyList()) }
        compose.onNodeWithContentDescription(context.getString(R.string.library_next)).assertDoesNotExist()
        compose.runOnIdle { state = initial }
        assertPosition(1, 7)
        compose.onNodeWithContentDescription(context.getString(R.string.library_open_card, "Card 1")).performClick()
        compose.onNode(hasText("Card 1") and hasAnyAncestor(isDialog()), useUnmergedTree = true).assertExists()
    }

    private fun showLibrary(state: () -> ReceivedListUiState, onCategoryChange: (String?) -> Unit) {
        compose.setContent {
            TxokaTheme {
                ReceivedScreen(
                    state = state(),
                    snackbarHostState = remember { SnackbarHostState() },
                    onQueryChange = {},
                    onOpenContact = {},
                    onClearLibrary = {},
                    onReceive = {},
                    onBack = {},
                    onCategoryFilterChange = onCategoryChange,
                )
            }
        }
    }

    private fun assertPosition(position: Int, total: Int) {
        compose.onNodeWithText(context.getString(R.string.library_position, position, total)).assertExists()
    }
}
