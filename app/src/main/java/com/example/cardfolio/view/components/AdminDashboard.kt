package com.example.cardfolio.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.*
import androidx.compose.ui.text.font.FontWeight
import com.example.cardfolio.R
import com.example.cardfolio.ui.theme.*
import com.example.cardfolio.viewmodel.AdminViewModel

@Composable
internal fun AdminDashboard(
    model: AdminViewModel,
    total: Int,
    enabled: Boolean,
    sync: () -> Unit,
    open: (Boolean, String?) -> Unit,
) {
    val gap = dimensionResource(R.dimen.space_12)
    val pad = dimensionResource(R.dimen.space_18)
    val gold = colorResource(R.color.admin_gold)
    val white = colorResource(R.color.admin_light)
    var query by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val sets = remember(model.sets, query) {
        val term = query.trim()
        model.sets.filter { it.name.contains(term, true) || it.code.contains(term, true) }
    }
    LazyColumn(
        state = list,
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(dimensionResource(R.dimen.screen_margin), pad),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        item {
            Column(
                Modifier.fillMaxWidth().background(
                    Brush.linearGradient(listOf(colorResource(R.color.admin_navy), colorResource(R.color.admin_blue))),
                    RoundedCornerShape(dimensionResource(R.dimen.radius_24)),
                ).padding(pad),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.admin_workspace), Modifier.weight(1f),
                        color = white, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = sync, enabled = enabled) {
                        Text(stringResource(R.string.sync), color = gold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    listOf(R.string.admin_cards to total, R.string.admin_sets to model.sets.size)
                        .forEach { (label, value) ->
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (label == R.string.admin_sets && model.sets.isEmpty() &&
                                        (model.busy || model.error != 0)) stringResource(R.string.admin_loading)
                                    else stringResource(R.string.admin_count, value),
                                    color = gold, style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(stringResource(label), color = white)
                            }
                        }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(gap),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                for (cards in listOf(true, false)) {
                    Surface(
                        onClick = { open(cards, null) }, enabled = enabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(dimensionResource(R.dimen.radius_16)),
                        color = if (cards) Mint else Frost,
                    ) {
                        Column(Modifier.padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
                            Icon(painterResource(if (cards) R.drawable.nav_catalog else R.drawable.nav_collection),
                                contentDescription = null, tint = Tide)
                            Text(stringResource(if (cards) R.string.manage_cards else R.string.manage_sets),
                                color = Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Text(stringResource(R.string.admin_browse), color = Ink,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.admin_filter)) })
                if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Tide)
                else if (model.error != 0) {
                    Text(stringResource(model.error), color = Berry)
                    TextButton(onClick = { model.load() }) { Text(stringResource(R.string.manage_retry)) }
                } else if (sets.isEmpty()) Text(stringResource(R.string.manage_empty), color = Slate)
            }
        }
        items(sets, key = { it.code }) { set ->
            Row(
                Modifier.fillMaxWidth().background(Frost, RoundedCornerShape(dimensionResource(R.dimen.radius_16)))
                    .clickable(enabled = enabled) { open(true, set.code) }.padding(gap),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tag(set.code)
                Column(Modifier.weight(1f)) {
                    Text(set.name, color = Ink, fontWeight = FontWeight.Bold)
                    Text(pluralStringResource(R.plurals.card_count, set.total, set.total),
                        color = Slate, style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.admin_open), color = Tide, fontWeight = FontWeight.Bold)
            }
        }
    }
}
