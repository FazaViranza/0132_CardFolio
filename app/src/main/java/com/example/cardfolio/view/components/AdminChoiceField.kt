package com.example.cardfolio.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.example.cardfolio.R
import com.example.cardfolio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminChoiceField(
    label: Int,
    choices: Set<String>,
    value: String,
    multiple: Boolean,
    enabled: Boolean,
    issue: AdminIssue?,
    onChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = value.split(',').map { it.trim() }.filter { it in choices }
    Column(verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_4))) {
        Box(Modifier.fillMaxWidth()) {
            OutlinedCard(
                onClick = { expanded = true },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(dimensionResource(R.dimen.space_14)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_12)),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(label), style = MaterialTheme.typography.labelMedium,
                            color = if (issue == null) Tide else Berry)
                        Text(
                            value.ifBlank {
                                stringResource(if (multiple) R.string.admin_pick_types else R.string.admin_pick_one)
                            },
                            color = if (value.isBlank()) Slate else Ink,
                        )
                    }
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                }
            }
            DropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = dimensionResource(R.dimen.menu_max_height)),
            ) {
                if (multiple) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.admin_types_done), color = Tide) },
                        onClick = { expanded = false },
                    )
                    HorizontalDivider()
                }
                choices.forEach { option ->
                    val checked = option in selected
                    DropdownMenuItem(
                        text = { Text(option) },
                        leadingIcon = {
                            if (multiple) Checkbox(checked = checked, onCheckedChange = null)
                            else RadioButton(selected = checked, onClick = null)
                        },
                        onClick = {
                            if (multiple) {
                                val next = if (checked) selected - option else selected + option
                                onChange(next.joinToString(", "))
                            } else {
                                onChange(option)
                                expanded = false
                            }
                        },
                    )
                }
            }
        }
        if (issue != null) Text(stringResource(issue.message), color = Berry,
            style = MaterialTheme.typography.bodySmall)
    }
}
