package com.example.cardfolio.view.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.cardfolio.ui.theme.*
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cardfolio.R
import com.example.cardfolio.viewmodel.*

private val cardLabels = linkedMapOf(
    "id" to R.string.manage_id, "name" to R.string.manage_name,
    "expansionCode" to R.string.manage_code, "cardNumber" to R.string.manage_number,
    "category" to R.string.group_category, "types" to R.string.manage_types,
    "rarity" to R.string.rarity, "imageUrl" to R.string.manage_url,
)
private val setLabels = linkedMapOf("code" to R.string.manage_code, "name" to R.string.manage_name)

@Composable
fun Administration(account: Long, binder: BinderState, refresh: () -> Unit, dashboard: Boolean = false) {
    val model: AdminViewModel = viewModel(key = "admin-$account")
    var mode by remember { mutableStateOf<Boolean?>(null) }
    var scope by remember { mutableStateOf<String?>(null) }
    if (dashboard) {
        LaunchedEffect(account) { model.load() }
        AdminDashboard(
            model = model,
            total = binder.cards.size,
            enabled = !binder.busy && !model.busy,
            sync = { model.load(); refresh() },
            open = { manageCards, code ->
                scope = code
                mode = manageCards
                if (model.error != 0) model.load()
            },
        )
    } else for (cards in listOf(true, false)) {
        OutlinedButton(enabled = !binder.busy && !model.busy, modifier = Modifier.fillMaxWidth(),
            onClick = { mode = cards; model.load() }) {
            Text(stringResource(if (cards) R.string.manage_cards else R.string.manage_sets))
        }
    }
    val cards = mode ?: return
    val labels = if (cards) cardLabels else setLabels
    var search by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<Map<String,String>?>(null) }
    var original by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val fields = draft
    val issues = remember(fields, cards) {
        fields.orEmpty().mapValues { (key, value) -> adminIssue(key, value, cards, fields.orEmpty()) }
    }
    val source = if (cards && !deleting) fields?.get("imageUrl").orEmpty().trim() else ""
    val artwork = rememberAdminArtwork(source)
    val cancel = {
        if (!model.busy) {
            model.error = 0
            if (fields == null) mode = null
            draft = null
            original = null
            deleting = false
        }
    }
    val title = if (cards) R.string.manage_cards else R.string.manage_sets
    if (deleting && fields != null) {
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text(stringResource(R.string.manage_confirm, fields.getValue("name"))) },
            text = {
                if (model.busy) LinearProgressIndicator()
                else if (model.error != 0) Text(stringResource(model.error), color = Berry)
            },
            confirmButton = {
                TextButton(enabled = !model.busy && !binder.busy, onClick = {
                    model.submit(cards, original, true, fields) {
                        deleting = false
                        draft = null
                        original = null
                        refresh()
                    }
                }) { Text(stringResource(R.string.manage_delete), color = Berry) }
            },
            dismissButton = {
                TextButton(enabled = !model.busy, onClick = cancel) { Text(stringResource(R.string.cancel)) }
            },
        )
        return
    }
    val heading = when {
        cards && fields != null ->
            stringResource(if (original == null) R.string.admin_add_card else R.string.admin_edit_card)
        scope != null -> stringResource(R.string.admin_scope, stringResource(title), scope.orEmpty())
        else -> stringResource(title)
    }
    AdminWorkspace(
        onDismissRequest = cancel,
        title = heading,
        content = {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_12))) {
                if (model.busy || binder.busy) LinearProgressIndicator()
                if (model.error != 0) Text(stringResource(model.error), color = MaterialTheme.colorScheme.error)
                if (fields == null) {
                    OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(R.string.manage_search)) })
                    val q = search.trim()
                    val matches = remember(q, binder.cards, model.sets, cards, scope) {
                        if (cards) binder.cards.filter {
                            (scope == null || it.expansionCode == scope) &&
                                (it.name.contains(q, true) || it.id.contains(q, true))
                        }
                            .map { it.id to it.name }
                        else model.sets.filter { it.name.contains(q,true) || it.code.contains(q,true) }
                            .map { it.code to it.name }
                    }
                    if (matches.isEmpty() && !model.busy) Text(stringResource(R.string.manage_empty))
                    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                        items(matches, key = { it.first }) { (id,name) ->
                            fun select(remove: Boolean) {
                                original = id
                                deleting = remove
                                draft = if (!cards) mapOf("code" to id, "name" to name)
                                else binder.cards.first { it.id == id }.let {
                                    mapOf("id" to id, "name" to name, "expansionCode" to it.expansionCode,
                                        "cardNumber" to it.cardNumber.toString(), "category" to it.category,
                                        "types" to it.types.joinToString(", "), "rarity" to it.rarity,
                                        "imageUrl" to it.imageUrl.orEmpty())
                                }
                            }
                            Spacer(Modifier.height(dimensionResource(R.dimen.space_12)))
                            Text(name, color = Ink, fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium)
                            Text(id, color = Slate, style = MaterialTheme.typography.bodySmall)
                            val count = model.sets.find { it.code == id }?.total ?: 0
                            if (!cards) Text(androidx.compose.ui.res.pluralStringResource(R.plurals.card_count, count, count))
                            Row {
                                TextButton(enabled = !model.busy && !binder.busy, onClick = { select(false) }) {
                                    Text(stringResource(R.string.manage_edit))
                                }
                                TextButton(colors = ButtonDefaults.textButtonColors(contentColor = Berry),
                                    enabled = !model.busy && !binder.busy && (cards || count == 0),
                                    onClick = { select(true) }) { Text(stringResource(R.string.manage_delete)) }
                            }
                            HorizontalDivider()
                        }
                    }
                } else Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                        .padding(vertical = dimensionResource(R.dimen.space_12)),
                    verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.space_16)),
                ) {
                    if (cards) AdminCardPreview(fields.getValue("name"), source, artwork)
                    labels.forEach { (key, label) ->
                        val section = when (key) {
                            "id" -> R.string.admin_identity
                            "category" -> R.string.admin_attributes
                            "imageUrl" -> R.string.admin_art
                            else -> null
                        }
                        if (section != null) {
                            Text(stringResource(section), color = Tide,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        val issue = issues[key]?.takeIf {
                            fields.getValue(key).isNotEmpty() || key == "types" || key == "imageUrl"
                        }
                        val choices = adminChoices[key]
                        if (choices != null) {
                            AdminChoiceField(
                                label = label,
                                choices = choices,
                                value = fields.getValue(key),
                                multiple = key == "types",
                                enabled = !model.busy,
                                issue = issue,
                                onChange = { draft = fields + (key to it) },
                            )
                        } else if (key == "expansionCode") {
                            var show by remember { mutableStateOf(false) }
                            Box {
                                OutlinedButton(onClick = { show = true }, modifier = Modifier.fillMaxWidth(), enabled = !model.busy) {
                                    Text(fields.getValue(key).ifBlank { stringResource(R.string.manage_choose) })
                                }
                                DropdownMenu(expanded = show, onDismissRequest = { show = false }) {
                                    model.sets.forEach { set ->
                                        DropdownMenuItem(text = { Text(set.code + " · " + set.name) },
                                            onClick = { draft = fields + (key to set.code); show = false })
                                    }
                                }
                            }
                        } else OutlinedTextField(fields.getValue(key), {
                            draft = fields + (key to if (key == "imageUrl") it.trim() else it)
                        },
                            isError = issue != null || (key == "imageUrl" && artwork.failed),
                            supportingText = if (issue == null) null else ({
                                val limit = issue.limit
                                Text(if (limit == null) stringResource(issue.message)
                                    else stringResource(issue.message, limit))
                            }),
                            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(label)) },
                            enabled = !model.busy && (original == null || key !in listOf("id","code")))
                        if (key == "imageUrl" && issue == null) {
                            val status = when {
                                artwork.failed -> R.string.admin_image_failed
                                artwork.bitmap != null -> R.string.admin_image_ready
                                else -> R.string.admin_image_wait
                            }
                            Text(stringResource(status), color = if (artwork.failed) Berry else Tide)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (fields == null) Button(enabled = !model.busy && !binder.busy, onClick = {
                if (model.error != 0) model.load() else draft = labels.keys.associateWith {
                    if (it == "expansionCode") scope.orEmpty() else ""
                }
            }) { Text(stringResource(if (model.error == 0) R.string.manage_add else R.string.manage_retry)) }
            else Button(enabled = !model.busy && !binder.busy && issues.values.all { it == null } &&
                (!cards || artwork.bitmap != null), onClick = {
                if (draft != fields || (cards && artwork.bitmap == null)) return@Button
                model.submit(cards, original, false, fields) {
                    draft = null
                    original = null
                    deleting = false
                    refresh()
                }
            }) { Text(stringResource(R.string.save_changes)) }
        },
        dismissButton = {
            TextButton(onClick = cancel, enabled = !model.busy) {
                Text(stringResource(if (fields == null) R.string.manage_close else R.string.cancel))
            }
        },
    )
}
