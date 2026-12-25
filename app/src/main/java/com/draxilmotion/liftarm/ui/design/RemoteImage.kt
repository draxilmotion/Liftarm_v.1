package com.draxilmotion.liftarm.ui.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.request.ImageRequest
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlinx.coroutines.delay

private const val AUTO_RETRIES = 8
private const val RETRY_DELAY_MS = 8000L

@Composable
fun RemoteImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    loadingText: String? = null,
    sizePx: Int = 1200
) {
    val c = LiftTheme.colors
    var attempt by remember(url) { mutableIntStateOf(0) }
    var state by remember(url) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    val failed = state is AsyncImagePainter.State.Error
    val gaveUp = failed && attempt >= AUTO_RETRIES

    LaunchedEffect(url, attempt, failed) {
        if (failed && attempt < AUTO_RETRIES) {
            delay(RETRY_DELAY_MS)
            state = AsyncImagePainter.State.Empty
            attempt++
        }
    }

    Box(modifier, contentAlignment = Alignment.Center) {
        key(attempt) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(sizePx).build(),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onState = { state = it }
            )
        }
        when {
            gaveUp -> Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(LiftIcons.Image, contentDescription = null, tint = c.muted, modifier = Modifier.size(30.dp))
                Text(stringResource(R.string.image_failed), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
                PillButton(stringResource(R.string.common_retry), { attempt = 0; state = AsyncImagePainter.State.Empty }, icon = LiftIcons.Refresh, style = PillStyle.Secondary, height = 40.dp)
            }
            state is AsyncImagePainter.State.Success -> Unit
            else -> Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(Modifier.size(28.dp), color = LiftTheme.accent, strokeWidth = 2.5.dp)
                if (loadingText != null) Text(loadingText, style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center)
            }
        }
    }
}
