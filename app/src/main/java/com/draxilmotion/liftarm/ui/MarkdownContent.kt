package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.RemoteImage
import com.draxilmotion.liftarm.ui.theme.LiftTheme

private fun boldSpans(line: String): AnnotatedString = buildAnnotatedString {
    var currentIndex = 0
    Regex("\\*\\*(.*?)\\*\\*").findAll(line).forEach { match ->
        append(line.substring(currentIndex, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(match.groupValues[1]) }
        currentIndex = match.range.last + 1
    }
    append(line.substring(currentIndex))
}

@Composable
fun MarkdownContent(content: String) {
    val c = LiftTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content.lines().forEachIndexed { i, raw ->
            val line = raw.trimEnd()
            val sectionTop = Modifier.padding(top = if (i == 0) 0.dp else 12.dp)
            val boldOnly = Regex("^\\*\\*([^*]+)\\*\\*:?$").find(line.trim())?.groupValues?.get(1)
            when {
                line.startsWith("# ") -> Text(line.removePrefix("# "), style = LiftTheme.type.heading, color = c.text, modifier = sectionTop)
                line.startsWith("## ") -> Text(line.removePrefix("## ").uppercase(), style = LiftTheme.type.label, color = LiftTheme.accentInk, modifier = sectionTop)
                boldOnly != null -> Text(boldOnly.uppercase(), style = LiftTheme.type.label, color = LiftTheme.accentInk, modifier = sectionTop)
                line.startsWith("### ") -> Text(line.removePrefix("### "), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text, modifier = Modifier.padding(top = 4.dp))
                line.startsWith("- ") || line.startsWith("* ") -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 9.dp).size(6.dp).clip(CircleShape).background(LiftTheme.accent))
                    Text(boldSpans(line.substring(2).trim()), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
                }
                line.trim().startsWith("![") && line.contains("](") && line.contains(")") -> {
                    val altText = line.substringAfter("![").substringBefore("]")
                    val rawUrl = line.substringAfter("](").substringBeforeLast(")").trim().replace("https://pollinations.ai/", "https://image.pollinations.ai/").replace(" ", "%20")
                    RemoteImage(
                        url = rawUrl,
                        contentDescription = altText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(c.card2),
                        contentScale = ContentScale.Fit,
                        loadingText = if (rawUrl.contains("pollinations.ai")) stringResource(R.string.ai_image_loading) else null
                    )
                }
                line.isNotBlank() -> Text(boldSpans(line), style = LiftTheme.type.body, color = c.text)
            }
        }
    }
}
