package es.igarciadelamo.txoka.ui.received

import es.igarciadelamo.txoka.domain.library.LibraryOrganizationSnapshot
import es.igarciadelamo.txoka.domain.received.ReceivedContact
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the last card removed from the detail screen until the library offers the undo. It lives
 * outside the detail ViewModel because that ViewModel is gone by the time the snackbar appears.
 */
@Singleton
class DeletedContactStore @Inject constructor() {
    private val _contact = MutableStateFlow<ReceivedContact?>(null)
    val contact: StateFlow<ReceivedContact?> = _contact.asStateFlow()

    var organization: LibraryOrganizationSnapshot? = null
        private set

    fun remember(contact: ReceivedContact, organization: LibraryOrganizationSnapshot? = null) {
        this.organization = organization
        _contact.value = contact
    }

    fun clear() {
        organization = null
        _contact.value = null
    }
}
