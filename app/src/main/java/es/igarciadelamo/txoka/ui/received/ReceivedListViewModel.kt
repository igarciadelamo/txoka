package es.igarciadelamo.txoka.ui.received

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.igarciadelamo.txoka.domain.library.LibraryCategory
import es.igarciadelamo.txoka.domain.library.LibraryOrganization
import es.igarciadelamo.txoka.domain.library.LibraryOrganizationRepository
import es.igarciadelamo.txoka.domain.library.LibraryOrganizationSnapshot
import es.igarciadelamo.txoka.domain.library.LibraryViewMode
import es.igarciadelamo.txoka.domain.library.UNCATEGORIZED_CATEGORY_ID
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.domain.received.ReceivedContactRepository
import es.igarciadelamo.txoka.domain.received.matchesSearch
import es.igarciadelamo.txoka.nfc.NfcAvailability
import es.igarciadelamo.txoka.nfc.NfcStatus
import es.igarciadelamo.txoka.ui.library.LibraryFilter
import es.igarciadelamo.txoka.ui.library.LibrarySection
import es.igarciadelamo.txoka.ui.library.librarySections
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ReceivedListUiState(
    val query: String = "",
    val contacts: List<ReceivedContact> = emptyList(),
    val items: List<ReceivedListItem> = emptyList(),
    val canReceive: Boolean = false,
    val isLoading: Boolean = true,
    val hasContacts: Boolean = false,
    val allContacts: List<ReceivedContact> = emptyList(),
    val organization: LibraryOrganization = LibraryOrganization(),
    val sections: List<LibrarySection> = emptyList(),
    val filter: LibraryFilter = LibraryFilter.ALL,
    val categoryFilterId: String? = null,
) {
    val libraryCount: Int get() = allContacts.size
}

sealed interface ReceivedListEvent {
    data object LibraryCleared : ReceivedListEvent
    data object OperationFailed : ReceivedListEvent
    data object DeleteRestoreFailed : ReceivedListEvent
    data object RestoreFailed : ReceivedListEvent
}

private data class LibrarySelection(val filter: LibraryFilter = LibraryFilter.ALL, val categoryId: String? = null)

private data class LibraryRestore(
    val contacts: List<ReceivedContact>,
    val organization: LibraryOrganizationSnapshot? = null,
    val contactsRestored: Boolean = false,
)

@HiltViewModel
class ReceivedListViewModel @Inject constructor(
    private val repository: ReceivedContactRepository,
    private val organizationRepository: LibraryOrganizationRepository,
    private val deletedContacts: DeletedContactStore,
    nfcAvailability: NfcAvailability,
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filters = MutableStateFlow(LibrarySelection())
    private var pendingRestores = emptyList<LibraryRestore>()
    private var singleRestore: LibraryRestore? = null
    private val operationMutex = Mutex()
    private val _events = MutableSharedFlow<ReceivedListEvent>(extraBufferCapacity = 1)

    val events: SharedFlow<ReceivedListEvent> = _events.asSharedFlow()

    val pendingDelete: StateFlow<ReceivedContact?> = deletedContacts.contact

    val state: StateFlow<ReceivedListUiState> = combine(
        repository.contacts,
        query,
        organizationRepository.organization,
        filters,
        nfcAvailability.stateChanges(),
    ) { contacts, search, organization, selection, nfc ->
        val categoryId = selection.categoryId?.takeIf { id ->
            id == UNCATEGORIZED_CATEGORY_ID || organization.categories.any { it.id == id }
        }
        val matches = contacts.filter { contact ->
            contact.matchesSearch(search) &&
                (selection.filter != LibraryFilter.FAVORITES || contact.id in organization.favorites)
        }
        val sections = librarySections(matches, organization).filter { section ->
            categoryId == null || (section.category?.id ?: UNCATEGORIZED_CATEGORY_ID) == categoryId
        }.map { section ->
            if (selection.filter == LibraryFilter.RECENT) {
                section.copy(contacts = section.contacts.sortedByDescending(ReceivedContact::receivedAt))
            } else {
                section
            }
        }
        val ordered = sections.flatMap { it.contacts }.let {
            if (selection.filter == LibraryFilter.RECENT) it.sortedByDescending(ReceivedContact::receivedAt) else it
        }
        ReceivedListUiState(
            query = search,
            contacts = ordered,
            items = ordered.toLibraryItems(LocalDate.now(), ZoneId.systemDefault()),
            canReceive = nfc == NfcStatus.Enabled,
            isLoading = false,
            hasContacts = contacts.isNotEmpty(),
            allContacts = contacts,
            organization = organization,
            sections = sections,
            filter = selection.filter,
            categoryFilterId = categoryId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ReceivedListUiState())

    init {
        updateLibrary { organizationRepository.prune(repository.contacts.first().map { it.id }.toSet()) }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: LibraryFilter) {
        filters.update { it.copy(filter = value) }
    }

    fun onCategoryFilterChange(id: String?) {
        filters.update { it.copy(categoryId = id) }
    }

    fun onViewModeChange(mode: LibraryViewMode) {
        updateLibrary { organizationRepository.setViewMode(mode) }
    }

    fun onSaveCategory(category: LibraryCategory) {
        updateLibrary { organizationRepository.saveCategory(category) }
    }

    fun onDeleteCategory(id: String) {
        updateLibrary {
            organizationRepository.deleteCategory(id)
            filters.update { if (it.categoryId == id) it.copy(categoryId = null) else it }
        }
    }

    fun onReorderCategories(ids: List<String>) {
        updateLibrary { organizationRepository.reorderCategories(ids) }
    }

    fun onMoveCard(id: Long, categoryId: String?) {
        updateLibrary { organizationRepository.assign(id, categoryId) }
    }

    fun onReorderCards(categoryId: String?, ids: List<Long>) {
        updateLibrary { organizationRepository.reorderCards(categoryId, ids) }
    }

    fun onFavorite(id: Long, favorite: Boolean) {
        updateLibrary { organizationRepository.setFavorite(id, favorite) }
    }

    fun clearLibrary() {
        updateLibrary {
            deletedContacts.clear()
            val removed = repository.deleteAll()
            if (removed.isEmpty()) return@updateLibrary
            var snapshot = LibraryOrganizationSnapshot()
            val metadataRemoved = attemptLibraryUpdate {
                snapshot = organizationRepository.removeContacts(removed.map { it.id }.toSet())
            }
            if (metadataRemoved) {
                pendingRestores = listOf(LibraryRestore(removed, snapshot))
                _events.tryEmit(ReceivedListEvent.LibraryCleared)
            } else if (attemptLibraryUpdate { repository.restore(removed) }) {
                _events.tryEmit(ReceivedListEvent.OperationFailed)
            } else {
                pendingRestores = listOf(LibraryRestore(removed)) + pendingRestores
                _events.tryEmit(ReceivedListEvent.RestoreFailed)
            }
        }
    }

    fun undoClear() {
        updateLibrary {
            while (pendingRestores.isNotEmpty()) {
                val remaining = restore(pendingRestores.first())
                if (remaining != null) {
                    pendingRestores = listOf(remaining) + pendingRestores.drop(1)
                    _events.tryEmit(ReceivedListEvent.RestoreFailed)
                    return@updateLibrary
                }
                pendingRestores = pendingRestores.drop(1)
            }
        }
    }

    fun undoDelete() {
        updateLibrary {
            deletedContacts.contact.value?.let { contact ->
                singleRestore = LibraryRestore(listOf(contact), deletedContacts.organization)
                deletedContacts.clear()
            }
            val request = singleRestore ?: return@updateLibrary
            singleRestore = restore(request)
            if (singleRestore != null) _events.tryEmit(ReceivedListEvent.DeleteRestoreFailed)
        }
    }

    fun discardDelete() = deletedContacts.clear()

    /** Returns the unfinished part so a metadata retry never inserts the same Room ids twice. */
    private suspend fun restore(request: LibraryRestore): LibraryRestore? {
        if (!request.contactsRestored && !attemptLibraryUpdate { repository.restore(request.contacts) }) return request
        val snapshot = request.organization
        if (snapshot != null && !attemptLibraryUpdate { organizationRepository.restoreContacts(snapshot) }) {
            return request.copy(contactsRestored = true)
        }
        return null
    }

    private fun updateLibrary(action: suspend () -> Unit) {
        viewModelScope.launch {
            operationMutex.withLock {
                if (!attemptLibraryUpdate(action)) _events.tryEmit(ReceivedListEvent.OperationFailed)
            }
        }
    }

    private suspend fun attemptLibraryUpdate(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (_: IOException) {
        false
    } catch (_: SQLiteException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
