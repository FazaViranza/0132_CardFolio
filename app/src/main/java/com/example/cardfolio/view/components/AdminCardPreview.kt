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
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

internal fun validAdminImage(value: String): Boolean {
    val source = value.trim()
    if (source.length > 2048 || !source.startsWith("https://")) return false
    val uri = runCatching { URI(source) }.getOrNull() ?: return false
    return !uri.host.isNullOrBlank() && uri.rawUserInfo == null && uri.port in -1..65535
}

@Composable
internal fun rememberAdminArtwork(source: String): CardImageState {
    val context = LocalContext.current.applicationContext
    val image = remember(source) { CardImageState() }
    LaunchedEffect(image, image.attempt) {
        if (!validAdminImage(source)) return@LaunchedEffect
        image.failed = false
        delay(450L)
        try {
            image.bitmap = withTimeoutOrNull(12_000L) {
                val request = ImageRequest.Builder(context).data(source).build()
                val result = context.imageLoader.execute(request) as? SuccessResult
                result?.drawable?.toBitmap()?.asImageBitmap()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            image.bitmap = null
        }
        image.failed = image.bitmap == null
    }
    return image
}

@Composable
internal fun AdminCardPreview(name: String, url: String, image: CardImageState = rememberAdminArtwork(url.trim())) {
    val source = url.trim()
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
                CardArt(
                    image,
                    stringResource(R.string.admin_preview, name),
                    Modifier.fillMaxSize(),
                    allowRetry = true,
                )
            }
        }
    }
}
