package com.example.cardfolio.view.components

import java.net.URI
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import com.example.cardfolio.R
import com.example.cardfolio.ui.theme.*
import kotlinx.coroutines.delay

internal fun validAdminImage(value: String): Boolean {
    val source = value.trim()
    if (source.length > 2048 || !source.startsWith("https://")) return false
    val uri = runCatching { URI(source) }.getOrNull() ?: return false
    return !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.port in -1..65535
}

@Composable
internal fun AdminCardPreview(name: String, url: String) {
    val source = url.trim()
    var ready by remember { mutableStateOf(source) }
    LaunchedEffect(source) {
        if (ready != source) {
            delay(450L)
            ready = source
        }
    }
    val ratio = LocalContext.current.resources.getFraction(R.fraction.card_ratio, 1, 1)
    Box(
        Modifier.fillMaxWidth().background(Ice, RoundedCornerShape(dimensionResource(R.dimen.radius_16)))
            .padding(dimensionResource(R.dimen.space_16)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            source.isEmpty() -> Text(stringResource(R.string.admin_art_empty), color = Slate)
            !validAdminImage(source) -> Text(stringResource(R.string.admin_https_required), color = Berry)
            else -> Box(
                Modifier.width(dimensionResource(R.dimen.admin_preview_width)).aspectRatio(ratio),
                contentAlignment = Alignment.Center,
            ) {
                if (source != ready) CircularProgressIndicator(color = Tide)
                else CardArt(
                    rememberCardImage(source, source.replace("_R_EN.png", "_R_EN_SM.png").takeIf { it != source }),
                    stringResource(R.string.admin_preview, name),
                    Modifier.fillMaxSize(),
                    allowRetry = true,
                )
            }
        }
    }
}
