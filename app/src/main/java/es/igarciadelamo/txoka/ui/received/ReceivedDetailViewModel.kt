package es.igarciadelamo.txoka.ui.received

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import es.igarciadelamo.txoka.di.ApplicationScope
import es.igarciadelamo.txoka.domain.library.LibraryOrganizationRepository
import es.igarciadelamo.txoka.domain.library.LibraryOrganizationSnapshot
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import es.igarciadelamo.txoka.domain.received.ReceivedContactRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import javax.inject.Inject

data class ReceivedDetailUiState(
    val contact: ReceivedContact? = null,
    val note: String = "",
    val deleted: Boolean = false,
)

@HiltViewModel
class ReceivedDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ReceivedContactRepository,
    private val organizationRepository: LibraryOrganizationRepository,
    @ApplicationScope private val appScope: CoroutineScope,
    private val deletedContacts: DeletedContactStore,
) : ViewModel() {
    private val contactId: Long = requireNotNull(savedStateHandle.get<Long>(ARG_ID)) { "Missing contact id" }
    private val noteDraft = MutableStateFlow<String?>(null)
    private val noteMutex = Mutex()
    private val deleted = MutableStateFlow(false)
    private val _errors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val errors = _errors.asSharedFlow()

    val state: StateFlow<ReceivedDetailUiState> = combine(
        repository.contact(contactId),
        noteDraft,
        deleted,
    ) { contact, draft, isDeleted ->
        ReceivedDetailUiState(
            contact = contact,
            note = draft ?: contact?.note.orEmpty(),
            deleted = isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ReceivedDetailUiState(),
    )

    fun onNoteChange(value: String) {
        noteDraft.value = value
    }

    fun saveNote() = persistNote(viewModelScope)

    /** Finish saving a pending edit even after navigation has cleared this ViewModel. */
    internal fun flushNote() = persistNote(appScope)

    private fun persistNote(scope: CoroutineScope) {
        updateContact(scope) {
            noteMutex.withLock {
                val draft = noteDraft.value ?: return@withLock
                val stored = repository.contact(contactId).first() ?: return@withLock
                if (stored.note != draft) repository.updateNote(contactId, draft)
            }
        }
    }

    override fun onCleared() {
        flushNote()
    }

    fun delete() {
        updateContact {
            val contact = repository.contact(contactId).first() ?: return@updateContact
            val removed = contact.copy(note = noteDraft.value ?: contact.note)
            repository.delete(contactId)
            var snapshot: LibraryOrganizationSnapshot? = null
            try {
                snapshot = organizationRepository.removeContacts(setOf(contactId))
            } finally {
                deletedContacts.remember(removed, snapshot)
                deleted.value = true
            }
        }
    }

    private fun updateContact(scope: CoroutineScope = viewModelScope, action: suspend () -> Unit) {
        scope.launch {
            try {
                action()
            } catch (_: IOException) {
                _errors.emit(Unit)
            } catch (_: SQLiteException) {
                _errors.emit(Unit)
            } catch (_: IllegalArgumentException) {
                _errors.emit(Unit)
            }
        }
    }

    private companion object {
        const val ARG_ID = "id"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
