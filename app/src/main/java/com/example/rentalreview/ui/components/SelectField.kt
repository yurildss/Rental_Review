package com.example.rentalreview.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.rentalreview.R
import java.text.Normalizer

private const val SEARCH_THRESHOLD = 10
private val ACCENTS = Regex("\\p{Mn}+")

/** So that "sao paulo" finds "São Paulo". */
private fun String.withoutAccents() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "")

/**
 * Read-only field that opens a list in a bottom sheet. The list is lazy and has a search box when
 * it is long, because a country can have thousands of cities.
 *
 * It is disabled while [options] is empty. Each option is tagged with its own text.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectField(
    label: String,
    options: List<T>,
    selectedText: String,
    optionText: (T) -> String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = label
) {
    val enabled = options.isNotEmpty()
    val focusManager = LocalFocusManager.current

    Box(
        modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = Role.DropdownList) {
                // Or the keyboard of the last text field would come back when the list closes
                focusManager.clearFocus()
                onExpandedChange(true)
            }
    ) {
        // Disabled so that the Box receives the click; colors follow the real state
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            enabled = false,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Default.KeyboardArrowDown, contentDescription = null) },
            shape = MaterialTheme.shapes.medium,
            colors = if (enabled) OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) else OutlinedTextFieldDefaults.colors(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        )
    }

    if (expanded) {
        ModalBottomSheet(
            onDismissRequest = { onExpandedChange(false) },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            var query by remember { mutableStateOf("") }
            val filtered = remember(query, options) {
                val text = query.trim().withoutAccents()
                options.filter { optionText(it).withoutAccents().contains(text, ignoreCase = true) }
            }

            Text(
                label,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
            if (options.size > SEARCH_THRESHOLD) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                )
            }
            LazyColumn(Modifier.imePadding()) {
                items(filtered) { option ->
                    val text = optionText(option)
                    ListItem(
                        headlineContent = { Text(text) },
                        trailingContent = {
                            if (text == selectedText) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.selected))
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .clickable {
                                onSelected(option)
                                onExpandedChange(false)
                            }
                            .padding(horizontal = 8.dp)
                            .testTag(text)
                    )
                }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.no_results, query),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            }
        }
    }
}
