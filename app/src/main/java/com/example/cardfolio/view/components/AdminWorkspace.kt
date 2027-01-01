package com.example.cardfolio.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.cardfolio.R
import com.example.cardfolio.ui.theme.Ink

@Composable
internal fun AdminWorkspace(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val margin = dimensionResource(R.dimen.screen_margin)
    val gap = dimensionResource(R.dimen.space_12)
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = colorResource(R.color.panel)) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val width = Modifier.widthIn(max = dimensionResource(R.dimen.admin_editor_width))
                    .fillMaxWidth().padding(horizontal = margin)
                Text(title, width.padding(vertical = gap), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = Ink, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Box(width.weight(1f)) { content() }
                HorizontalDivider()
                Row(width.padding(vertical = dimensionResource(R.dimen.space_8)),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    dismissButton()
                    confirmButton()
                }
            }
        }
    }
}
