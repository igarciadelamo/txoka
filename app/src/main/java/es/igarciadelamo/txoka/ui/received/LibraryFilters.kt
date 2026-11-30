package es.igarciadelamo.txoka.ui.received

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import es.igarciadelamo.txoka.R
import es.igarciadelamo.txoka.domain.library.UNCATEGORIZED_CATEGORY_ID
import es.igarciadelamo.txoka.ui.library.LibraryFilter

@Composable
internal fun LibraryFilters(
    state: ReceivedListUiState,
    onFilterChange: (LibraryFilter) -> Unit,
    onCategoryChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filters = listOf(
        LibraryFilter.ALL to stringResource(R.string.library_filter_all),
        LibraryFilter.FAVORITES to stringResource(R.string.library_filter_favorites),
        LibraryFilter.RECENT to stringResource(R.string.library_filter_recent),
    )
    val categories = listOf(
        null to stringResource(R.string.library_filter_all_categories),
        UNCATEGORIZED_CATEGORY_ID to stringResource(R.string.library_uncategorized),
    ) + state.organization.categories.map { it.id to it.name }
    FlowRow(
        modifier.padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FilterMenu(filters, state.filter, filters.first().second, onFilterChange)
        FilterMenu(
            categories,
            state.categoryFilterId,
            stringResource(R.string.library_filter_categories),
            onCategoryChange,
        )
    }
}

@Composable
private fun <T> FilterMenu(options: List<Pair<T, String>>, selected: T, defaultLabel: String, onChange: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selection = options.firstOrNull { it.first == selected } ?: options.first()
    val active = selection != options.first()
    val label = if (active) selection.second else defaultLabel
    Box {
        FilterChip(
            selected = active,
            onClick = { expanded = true },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
            modifier = Modifier.widthIn(max = 200.dp),
        )
        DropdownMenu(expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 320.dp)) {
            options.forEach { (value, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    trailingIcon = { if (value == selected) Icon(Icons.Default.Check, null) },
                    onClick = {
                        expanded = false
                        onChange(value)
                    },
                )
            }
        }
    }
}
