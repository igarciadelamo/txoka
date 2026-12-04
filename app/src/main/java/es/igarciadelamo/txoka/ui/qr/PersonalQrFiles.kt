package es.igarciadelamo.txoka.ui.qr

import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.CardAppearanceCodec
import es.igarciadelamo.txoka.domain.profile.CardPalette
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.domain.profile.Profile
import es.igarciadelamo.txoka.domain.profile.RgbColor
import es.igarciadelamo.txoka.domain.protocol.QrVCardCodec
import es.igarciadelamo.txoka.ui.components.CardMotion
import es.igarciadelamo.txoka.ui.components.ContactCard
import es.igarciadelamo.txoka.ui.components.canShowQr
import es.igarciadelamo.txoka.ui.theme.Spacing
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
internal fun PersonalQrFiles(
    card: ActivePersonalCard,
    onImport: suspend (PersonalCardSlot, Profile?, Profile) -> Boolean,
    content: @Composable (onExport: () -> Unit, onImportFile: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val notice: (Int) -> Unit = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    val export = rememberQrExporter(card.profile, notice)
    val import = rememberQrImporter(card, onImport, notice)
    content(export, import)
}

@Composable
private fun rememberQrExporter(profile: Profile?, notice: (Int) -> Unit): () -> Unit {
    val resolver = LocalContext.current.contentResolver
    var text by rememberSaveable { mutableStateOf<String?>(null) }
    var destination by rememberSaveable { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri == null) text = null else destination = uri
    }
    LaunchedEffect(destination) {
        val uri = destination ?: return@LaunchedEffect
        val payload = text ?: return@LaunchedEffect
        val result = try {
            writePersonalQrPng(resolver, uri, payload)
            R.string.personal_qr_saved
        } catch (_: IOException) {
            R.string.personal_qr_write_error
        } catch (_: SecurityException) {
            R.string.personal_qr_write_error
        } catch (_: IllegalArgumentException) {
            R.string.personal_qr_write_error
        }
        destination = null
        text = null
        notice(result)
    }
    return {
        if (text == null && profile != null && profile.canShowQr()) {
            text = QrVCardCodec.encode(profile)
            try {
                picker.launch("txoka-qr.png")
            } catch (_: ActivityNotFoundException) {
                text = null
                notice(R.string.personal_qr_picker_unavailable)
            }
        }
    }
}

@Composable
private fun rememberQrImporter(
    card: ActivePersonalCard,
    onImport: suspend (PersonalCardSlot, Profile?, Profile) -> Boolean,
    notice: (Int) -> Unit,
): () -> Unit {
    val resolver = LocalContext.current.contentResolver
    var slot by rememberSaveable { mutableStateOf<PersonalCardSlot?>(null) }
    var previous by rememberSaveable(stateSaver = ProfileSaver) { mutableStateOf<Profile?>(null) }
    var candidate by rememberSaveable(stateSaver = ProfileSaver) { mutableStateOf<Profile?>(null) }
    var source by rememberSaveable { mutableStateOf<Uri?>(null) }
    val clear = {
        source = null
        candidate = null
        previous = null
        slot = null
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) clear() else source = uri
    }
    LaunchedEffect(source) {
        val uri = source ?: return@LaunchedEffect
        candidate = readQrImageText(resolver, uri)?.let(::decodePersonalQr)
        source = null
        if (candidate == null) {
            clear()
            notice(R.string.personal_qr_invalid)
        }
    }
    val selected = slot
    val imported = candidate
    if (selected != null && imported != null) {
        ImportConfirmation(
            slot = selected,
            previous = previous,
            imported = imported,
            onDismiss = clear,
            onConfirm = {
                val result = try {
                    if (onImport(selected, previous, imported)) {
                        R.string.personal_qr_restored
                    } else {
                        R.string.personal_qr_stale
                    }
                } catch (_: IOException) {
                    R.string.personal_qr_import_error
                }
                notice(result)
                clear()
            },
        )
    }
    return {
        if (slot == null) {
            previous = card.profile
            slot = card.slot
            try {
                picker.launch(arrayOf("image/*"))
            } catch (_: ActivityNotFoundException) {
                clear()
                notice(R.string.personal_qr_picker_unavailable)
            }
        }
    }
}

@Composable
private fun ImportConfirmation(
    slot: PersonalCardSlot,
    previous: Profile?,
    imported: Profile,
    onDismiss: () -> Unit,
    onConfirm: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var writing by remember { mutableStateOf(false) }
    val label = stringResource(
        if (slot == PersonalCardSlot.LEISURE) R.string.personal_slot_leisure else R.string.personal_slot_work,
    )
    AlertDialog(
        onDismissRequest = { if (!writing) onDismiss() },
        title = { Text(stringResource(R.string.personal_qr_confirm_title, label)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                ContactCard(profile = imported, motion = CardMotion(), paused = true)
                Text(
                    if (previous == null) {
                        stringResource(R.string.personal_qr_add_to_slot, imported.name, label)
                    } else {
                        stringResource(R.string.personal_qr_replace_slot, previous.name, imported.name, label)
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !writing,
                onClick = {
                    writing = true
                    scope.launch { onConfirm() }
                },
            ) { Text(stringResource(R.string.personal_qr_confirm)) }
        },
        dismissButton = {
            TextButton(enabled = !writing, onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private val ProfileSaver = Saver<Profile?, Bundle>(
    save = { profile ->
        profile?.let {
            Bundle().apply {
                putString("name", it.name)
                putString("phone", it.phone)
                putString("email", it.email)
                putString("in", it.linkedin)
                putString("ig", it.instagram)
                putString("a", it.card.accent.hex)
                putString("b", it.card.accent2.hex)
                putString("style", it.card.appearance?.let(CardAppearanceCodec::encode))
            }
        }
    },
    restore = {
        Profile(
            name = requireNotNull(it.getString("name")),
            phone = it.getString("phone"),
            email = it.getString("email"),
            linkedin = it.getString("in"),
            instagram = it.getString("ig"),
            card = CardPalette(
                requireNotNull(RgbColor.parse(it.getString("a").orEmpty())),
                requireNotNull(RgbColor.parse(it.getString("b").orEmpty())),
                it.getString("style")?.let(CardAppearanceCodec::decode),
            ),
        )
    },
)
