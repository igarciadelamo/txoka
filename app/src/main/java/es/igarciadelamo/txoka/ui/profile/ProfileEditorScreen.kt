package es.igarciadelamo.txoka.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.CardBackground
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.ui.components.CountryChip
import es.igarciadelamo.txoka.ui.components.Eyebrow
import es.igarciadelamo.txoka.ui.components.PrimaryButton
import es.igarciadelamo.txoka.ui.components.TxokaAppBar
import es.igarciadelamo.txoka.ui.components.TxokaField
import es.igarciadelamo.txoka.ui.components.contentWidth
import es.igarciadelamo.txoka.ui.components.rememberCardMotionController
import es.igarciadelamo.txoka.ui.theme.ContentMaxWidth
import es.igarciadelamo.txoka.ui.theme.Spacing
import es.igarciadelamo.txoka.ui.theme.TxokaTheme

@Composable
fun ProfileEditorScreen(
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showCountryPicker by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.saved) { if (state.saved) onSaved() }
    LaunchedEffect(state.deleted) { if (state.deleted) onDeleted() }

    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TxokaAppBar(
            title = stringResource(if (state.isEditing) R.string.profile_title_edit else R.string.profile_title_create),
            onBack = onCancel,
            actions = {
                ProfileEditorMenu(visible = state.isEditing, onDeleteCard = { confirmDelete = true })
            },
        )
        EditorContent(
            state = state,
            onNameChange = viewModel::onNameChange,
            onPhoneChange = viewModel::onPhoneChange,
            onEmailChange = viewModel::onEmailChange,
            onLinkedInChange = viewModel::onLinkedInChange,
            onInstagramChange = viewModel::onInstagramChange,
            onCardChange = viewModel::onCardChange,
            onOpenCountryPicker = { showCountryPicker = true },
            modifier = Modifier.weight(1f),
        )
        if (state.cardTooLarge) {
            Text(
                text = stringResource(R.string.error_card_too_long),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.xl),
            )
        }
        BottomBar(canSave = state.canSave, onSave = viewModel::save)
    }
    if (confirmDelete) {
        DeleteCardDialog(
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
        )
    }
    if (showCountryPicker) {
        CountryPickerDialog(
            selected = state.country,
            onSelect = { country ->
                showCountryPicker = false
                viewModel.onCountrySelected(country)
            },
            onDismiss = { showCountryPicker = false },
        )
    }
}

@Composable
private fun ProfileEditorMenu(visible: Boolean, onDeleteCard: () -> Unit) {
    if (!visible) return
    var menuOpen by remember { mutableStateOf(false) }
    IconButton(onClick = { menuOpen = true }) {
        Icon(
            imageVector = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.action_more),
        )
    }
    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(R.string.action_delete_card),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                menuOpen = false
                onDeleteCard()
            },
        )
    }
}

@Composable
private fun DeleteCardDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.delete_card_dialog_title)) },
        text = { Text(text = stringResource(R.string.delete_card_dialog_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun EditorContent(
    state: ProfileEditorUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onLinkedInChange: (String) -> Unit,
    onInstagramChange: (String) -> Unit,
    onCardChange: (CardPalette) -> Unit,
    onOpenCountryPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = rememberCardMotionController()
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .contentWidth()
                .padding(horizontal = Spacing.xl, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            ScaledCardPreview(
                profile = state.toPreview().withPlaceholderName(),
                motion = motion.motion,
                maxHeight = PREVIEW_MAX_HEIGHT,
            )
            ContactFields(
                state = state,
                onNameChange = onNameChange,
                onPhoneChange = onPhoneChange,
                onEmailChange = onEmailChange,
                onLinkedInChange = onLinkedInChange,
                onInstagramChange = onInstagramChange,
                onOpenCountryPicker = onOpenCountryPicker,
            )
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Eyebrow(text = stringResource(R.string.appearance_background))
                LookGrid(
                    card = state.card,
                    selected = state.card.appearance?.background,
                    onSelect = { background: CardBackground -> onCardChange(state.card.look(background)) },
                )
            }
        }
    }
}

@Composable
private fun Profile.withPlaceholderName(): Profile =
    if (name.isBlank()) copy(name = stringResource(R.string.profile_name_placeholder)) else this

@Composable
private fun ContactFields(
    state: ProfileEditorUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onLinkedInChange: (String) -> Unit,
    onInstagramChange: (String) -> Unit,
    onOpenCountryPicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        TxokaField(
            value = state.name,
            onValueChange = onNameChange,
            label = stringResource(R.string.field_name),
            placeholder = stringResource(R.string.profile_name_placeholder),
            isError = state.nameError,
            supportingText = if (state.nameError) stringResource(R.string.error_name_required) else null,
        )
        TxokaField(
            value = state.phone,
            onValueChange = onPhoneChange,
            label = stringResource(R.string.field_phone),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            isError = state.phoneError,
            supportingText = if (state.phoneError) stringResource(R.string.error_phone_invalid) else null,
            leading = {
                CountryChip(
                    flag = state.country.flag,
                    dialCode = state.country.dialCode,
                    onClick = onOpenCountryPicker,
                    countryName = state.country.label,
                )
            },
        )
        TxokaField(
            value = state.email,
            onValueChange = onEmailChange,
            label = stringResource(R.string.field_email),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = state.emailError,
            supportingText = if (state.emailError) stringResource(R.string.error_email_invalid) else null,
        )
        TxokaField(
            value = state.linkedin,
            onValueChange = onLinkedInChange,
            label = stringResource(R.string.field_linkedin),
            placeholder = stringResource(R.string.profile_social_placeholder),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            isError = state.linkedinError,
            supportingText = if (state.linkedinError) stringResource(R.string.error_social_invalid) else null,
        )
        TxokaField(
            value = state.instagram,
            onValueChange = onInstagramChange,
            label = stringResource(R.string.field_instagram),
            placeholder = stringResource(R.string.profile_social_placeholder),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            isError = state.instagramError,
            supportingText = if (state.instagramError) stringResource(R.string.error_social_invalid) else null,
        )
        if (!state.hasContact) {
            Text(
                text = stringResource(R.string.profile_contact_required),
                modifier = Modifier.padding(start = Spacing.xs),
                style = MaterialTheme.typography.bodySmall,
                color = if (state.contactError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun BottomBar(canSave: Boolean, onSave: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.xl, vertical = Spacing.md),
        contentAlignment = Alignment.Center,
    ) {
        PrimaryButton(
            text = stringResource(R.string.action_save),
            onClick = onSave,
            enabled = canSave,
            modifier = Modifier.widthIn(max = ContentMaxWidth),
        )
    }
}

private val PREVIEW_MAX_HEIGHT = 190.dp

@Preview(showBackground = true)
@Composable
private fun ProfileEditorPreview() {
    TxokaTheme {
        EditorContent(
            state = ProfileEditorUiState(
                name = "Isidro García",
                phone = "+34 600 123 456",
                email = "isidro@example.com",
            ),
            onNameChange = {},
            onPhoneChange = {},
            onEmailChange = {},
            onLinkedInChange = {},
            onInstagramChange = {},
            onCardChange = {},
            onOpenCountryPicker = {},
        )
    }
}
