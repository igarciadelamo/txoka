package es.igarciadelamo.txoka.ui.share

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.profile.ActivePersonalCard
import es.igarciadelamo.txoka.domain.profile.PersonalCardSlot
import es.igarciadelamo.txoka.ui.components.canShowQr

@Composable
internal fun PersonalCardMenu(
    card: ActivePersonalCard,
    select: (PersonalCardSlot) -> Unit,
    export: () -> Unit,
    importFile: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val canExport = remember(card.profile) { card.profile?.canShowQr() == true }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(card.slot.label()), maxLines = 1)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PersonalCardSlot.entries.forEach { slot ->
                val active = card.slot == slot
                DropdownMenuItem(
                    text = { Text(stringResource(slot.label())) },
                    leadingIcon = { RadioButton(selected = active, onClick = null) },
                    modifier = Modifier.semantics {
                        selected = active
                        role = Role.RadioButton
                    },
                    onClick = {
                        expanded = false
                        if (!active) select(slot)
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_qr_export_action)) },
                enabled = canExport,
                onClick = {
                    expanded = false
                    export()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.personal_qr_import_action)) },
                onClick = {
                    expanded = false
                    importFile()
                },
            )
        }
    }
}

private fun PersonalCardSlot.label(): Int = when (this) {
    PersonalCardSlot.LEISURE -> R.string.personal_slot_leisure
    PersonalCardSlot.WORK -> R.string.personal_slot_work
}
