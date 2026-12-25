package com.draxilmotion.liftarm.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

@Composable
fun PartPicture(imageRes: Int?, imageUrls: List<String>, description: String, size: Dp, fallback: @Composable () -> Unit) {
    var attempt by remember(imageUrls) { mutableIntStateOf(0) }
    Box(Modifier.size(size).clip(LiftShapes.small).background(LiftTheme.colors.picturePlate), contentAlignment = Alignment.Center) {
        when {
            imageRes != null -> Image(painterResource(imageRes), contentDescription = description, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp))
            else -> {
                fallback()
                val url = imageUrls.getOrNull(attempt)
                if (url != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).size(240, 240).build(),
                        onError = { attempt++ },
                        contentDescription = description,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColourDots(rgbs: List<String>) {
    if (rgbs.isEmpty()) return
    val c = LiftTheme.colors
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.parts_colours), style = LiftTheme.type.caption, color = c.muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 2.dp)) {
            rgbs.forEach { hex ->
                val color = hex.toLongOrNull(16)?.let { Color(0xFF000000 or it) } ?: Color.Gray
                Box(Modifier.size(14.dp).clip(CircleShape).background(color).border(1.dp, c.muted.copy(alpha = 0.5f), CircleShape))
            }
        }
    }
}

@Composable
fun VersionsLine(variants: List<String>) {
    if (variants.isEmpty()) return
    Text(stringResource(R.string.parts_versions, variants.joinToString(", ")), style = LiftTheme.type.caption, color = LiftTheme.colors.muted)
}

@Composable
fun SchemePicture(name: String, description: String) {
    val c = LiftTheme.colors
    val res = PartRenders.named[name]
    Box(Modifier.fillMaxWidth().height(170.dp).clip(LiftShapes.small).background(c.picturePlate), contentAlignment = Alignment.Center) {
        if (res != null) {
            Image(painterResource(res), contentDescription = description, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(LiftIcons.Image, contentDescription = null, tint = c.muted, modifier = Modifier.size(28.dp))
                Text(stringResource(R.string.scheme_soon), style = LiftTheme.type.caption, color = c.muted)
            }
        }
    }
}
