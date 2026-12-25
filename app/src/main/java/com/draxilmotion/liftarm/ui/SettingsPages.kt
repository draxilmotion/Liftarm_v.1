package com.draxilmotion.liftarm.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.BuildConfig
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LiftCard
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftarmLogo
import com.draxilmotion.liftarm.ui.design.ListDivider
import com.draxilmotion.liftarm.ui.design.ListGroup
import com.draxilmotion.liftarm.ui.design.ListRow
import com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace
import com.draxilmotion.liftarm.ui.design.PillButton
import com.draxilmotion.liftarm.ui.design.PillStyle
import com.draxilmotion.liftarm.ui.design.ScreenHeader
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.theme.LiftShapes
import com.draxilmotion.liftarm.ui.theme.LiftTheme

private const val GITHUB_URL = "https://github.com/draxilmotion/Liftarm_v.1"
private const val WEBSITE_URL = "https://draxilmotion.github.io/Liftarm_v.1/"
private const val GUIDE_FULL_URL = "$GITHUB_URL#readme"

private const val DONATE_URL = ""
private const val LICENCE_URL = "https://www.gnu.org/licenses/gpl-3.0.html"
private const val SUPPORT_EMAIL = "draxilmotion@gmail.com"

@Composable
private fun SettingsPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = LiftTheme.colors
    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader(title, onBack = onBack)
        Spacer(Modifier.height(4.dp))
        content()
        Spacer(Modifier.height(16.dp + LocalBottomBarSpace.current))
    }
}

@Composable
private fun rememberOpenOrSoon(): (String) -> Unit {
    val context = LocalContext.current
    val soon = stringResource(R.string.toast_link_soon)
    return remember(context) { { url: String -> if (url.isBlank()) com.draxilmotion.liftarm.ui.design.LiftNotice.show(soon, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING) else openUrlSafely(context, url) } }
}

private class GuideTopic(val id: String, val title: Int, val subtitle: Int, val text: Int, val icon: ImageVector)

private val GUIDE_TOPICS = listOf(
    GuideTopic("start", R.string.guide_start, R.string.guide_start_sub, R.string.guide_start_text, LiftIcons.Home),
    GuideTopic("collection", R.string.guide_collection, R.string.guide_collection_sub, R.string.guide_collection_text, LiftIcons.Collection),
    GuideTopic("tools", R.string.guide_tools, R.string.guide_tools_sub, R.string.guide_tools_text, LiftIcons.Tools),
    GuideTopic("projects", R.string.guide_projects, R.string.guide_projects_sub, R.string.guide_projects_text, LiftIcons.Projects),
    GuideTopic("rc_hubs", R.string.guide_rc_hub, R.string.guide_rc_hub_sub, R.string.guide_rc_hub_text, LiftIcons.Hub),
    GuideTopic("rc_panel", R.string.guide_rc_panel, R.string.guide_rc_panel_sub, R.string.guide_rc_panel_text, LiftIcons.Rc),
    GuideTopic("gamepad", R.string.guide_gamepad, R.string.guide_gamepad_sub, R.string.guide_gamepad_text, LiftIcons.Pad),
    GuideTopic("data", R.string.guide_data, R.string.guide_data_sub, R.string.guide_data_text, LiftIcons.Upload)
)

@Composable
fun QuickGuideScreen(onBack: () -> Unit, onOpenTopic: (String) -> Unit) {
    val openOrSoon = rememberOpenOrSoon()
    SettingsPage(stringResource(R.string.settings_guide), onBack) {
        ListGroup {
            GUIDE_TOPICS.forEachIndexed { i, t ->
                if (i > 0) ListDivider()
                ListRow(stringResource(t.title), subtitle = stringResource(t.subtitle), icon = t.icon, onClick = { onOpenTopic(t.id) })
            }
        }
        Row(
            Modifier.fillMaxWidth().height(52.dp).clip(LiftShapes.pill).border(1.5.dp, LiftTheme.accent.copy(alpha = 0.7f), LiftShapes.pill)
                .clickable { openOrSoon(GUIDE_FULL_URL) },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(LiftIcons.Globe, null, tint = LiftTheme.accentInk, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.guide_full), style = LiftTheme.type.button, color = LiftTheme.accentInk, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
fun GuideTopicScreen(id: String, onBack: () -> Unit) {
    val topic = GUIDE_TOPICS.firstOrNull { it.id == id } ?: GUIDE_TOPICS.first()
    SettingsPage(stringResource(topic.title), onBack) {
        DocText(stringResource(topic.text))
    }
}

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val noEmail = stringResource(R.string.toast_no_email)
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf("") }
    val kinds = listOf(
        Triple(LiftIcons.Bug, R.string.support_bug, R.string.support_bug_hint),
        Triple(LiftIcons.Bulb, R.string.support_idea, R.string.support_idea_hint),
        Triple(LiftIcons.Chat, R.string.support_question, R.string.support_question_hint)
    )
    SettingsPage(stringResource(R.string.settings_support), onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            kinds.forEachIndexed { i, (icon, label, _) -> KindTile(icon, stringResource(label), kind == i, Modifier.weight(1f)) { kind = i } }
        }
        SectionLabel(stringResource(R.string.support_message), Modifier.padding(top = 8.dp))
        BasicTextField(
            value = message, onValueChange = { message = it },
            textStyle = LiftTheme.type.body.copy(color = c.text), cursorBrush = SolidColor(LiftTheme.accent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 180.dp).clip(LiftShapes.card).background(c.card)
                        .border(1.dp, c.rim, LiftShapes.card).padding(16.dp)
                ) {
                    if (message.isEmpty()) Text(stringResource(kinds[kind].third), style = LiftTheme.type.body, color = c.muted)
                    inner()
                }
            }
        )
        val kindName = stringResource(kinds[kind].second)
        PillButton(stringResource(R.string.support_send), {
            val subject = "Liftarm ${BuildConfig.VERSION_NAME} · $kindName"
            val body = "$message\n\n—\nLiftarm ${BuildConfig.VERSION_NAME}\nAndroid ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
            try {
                context.startActivity(Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
                })
            } catch (e: Exception) {
                com.draxilmotion.liftarm.ui.design.LiftNotice.show(noEmail, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING)
            }
        }, icon = LiftIcons.Send, modifier = Modifier.fillMaxWidth(), height = 52.dp)
        Text(stringResource(R.string.support_note), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun KindTile(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Column(
        modifier.height(84.dp).clip(LiftShapes.card)
            .background(if (selected) LiftTheme.accent.copy(alpha = 0.16f) else c.card)
            .border(1.dp, if (selected) LiftTheme.accent.copy(alpha = 0.7f) else c.rim, LiftShapes.card)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
    ) {
        Icon(icon, null, tint = if (selected) LiftTheme.accentInk else c.text, modifier = Modifier.size(22.dp))
        Text(label, style = LiftTheme.type.caption.copy(fontWeight = FontWeight.SemiBold), color = if (selected) LiftTheme.accentInk else c.text)
    }
}

@Composable
fun RateAppScreen(onBack: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val noStore = stringResource(R.string.toast_no_store)
    var stars by rememberSaveable { mutableIntStateOf(0) }
    SettingsPage(stringResource(R.string.settings_rate), onBack) {
        Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LiftarmLogo(size = 96.dp)
            Text(stringResource(R.string.rate_title), style = LiftTheme.type.screenTitle, color = c.text, textAlign = TextAlign.Center)
            Text(stringResource(R.string.rate_text), style = LiftTheme.type.body, color = c.muted, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                for (i in 1..5) {
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable { stars = i }, contentAlignment = Alignment.Center) {
                        Icon(
                            LiftIcons.Star, contentDescription = stringResource(R.string.rate_star, i),
                            tint = if (i <= stars) LiftTheme.accent else c.muted.copy(alpha = 0.5f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }
            PillButton(stringResource(R.string.rate_button), {
                val id = context.packageName
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")))
                } catch (e: Exception) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")))
                    } catch (e2: Exception) {
                        com.draxilmotion.liftarm.ui.design.LiftNotice.show(noStore, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING)
                    }
                }
            }, modifier = Modifier.fillMaxWidth(), height = 52.dp)
        }
    }
}

@Composable
fun LiftAboutScreen(onBack: () -> Unit, onOpenDoc: (String) -> Unit) {
    val c = LiftTheme.colors
    val openOrSoon = rememberOpenOrSoon()
    val website = if (LocalConfiguration.current.locales[0].language == "ru") "${WEBSITE_URL}index-ru.html" else WEBSITE_URL
    SettingsPage(stringResource(R.string.settings_about), onBack) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LiftarmLogo(size = 64.dp)
            Column {
                Text("Liftarm", style = LiftTheme.type.screenTitle, color = c.text)

                Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), style = LiftTheme.type.caption, color = c.muted)
            }
        }
        Text(stringResource(R.string.about_text), style = LiftTheme.type.body, color = c.muted)
        SectionLabel(stringResource(R.string.about_creators), Modifier.padding(top = 4.dp))
        LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            CreditRow("Draxil Motion", stringResource(R.string.about_role_draxil))
            ListDivider()
            CreditRow("Claude", stringResource(R.string.about_role_code))
            ListDivider()
            CreditRow("Gemini", stringResource(R.string.about_role_code))
        }
        SectionLabel(stringResource(R.string.about_sources), Modifier.padding(top = 4.dp))
        LiftCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            CreditRow("Rebrickable API", stringResource(R.string.about_src_rebrickable))
            ListDivider()
            CreditRow("LDraw", stringResource(R.string.about_src_ldraw))
            ListDivider()
            CreditRow("BrickLink Studio", stringResource(R.string.about_src_studio))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            PillButton(stringResource(R.string.about_donate), { openOrSoon(DONATE_URL) }, icon = LiftIcons.Heart, modifier = Modifier.weight(1f))
            PillButton(stringResource(R.string.about_licence), { openOrSoon(LICENCE_URL) }, icon = LiftIcons.Code, style = PillStyle.Secondary, modifier = Modifier.weight(1f))
        }
        ListGroup {
            ListRow(stringResource(R.string.about_website), subtitle = stringResource(R.string.about_website_sub), icon = LiftIcons.Globe, onClick = { openOrSoon(website) })
            ListDivider()
            ListRow("GitHub", subtitle = stringResource(R.string.about_github_sub), icon = LiftIcons.Code, onClick = { openOrSoon(GITHUB_URL) })
            ListDivider()
            ListRow(stringResource(R.string.about_terms), icon = LiftIcons.Doc, onClick = { onOpenDoc(DOC_TERMS) })
            ListDivider()
            ListRow(stringResource(R.string.about_privacy), icon = LiftIcons.Shield, onClick = { onOpenDoc(DOC_PRIVACY) })
            ListDivider()
            ListRow(stringResource(R.string.about_release_notes), subtitle = stringResource(R.string.about_release_notes_sub), icon = LiftIcons.Rocket, onClick = { onOpenDoc(DOC_RELEASE_NOTES) })
        }
        Text(stringResource(R.string.about_trademarks), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        Text(stringResource(R.string.settings_footer, BuildConfig.VERSION_NAME), style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

private class AppLang(val tag: String, val name: Int)

private val APP_LANGUAGES = listOf(
    AppLang("en", R.string.lang_en),
    AppLang("ru", R.string.lang_ru),
    AppLang("fr", R.string.lang_fr),
    AppLang("es", R.string.lang_es),
    AppLang("pt", R.string.lang_pt),
    AppLang("de", R.string.lang_de),
    AppLang("zh-CN", R.string.lang_zh),
    AppLang("ja", R.string.lang_ja),
    AppLang("nl", R.string.lang_nl)
)

private fun effectiveLanguage(tag: String): String {
    APP_LANGUAGES.firstOrNull { it.tag == tag }?.let { return it.tag }
    val system = android.content.res.Resources.getSystem().configuration.locales[0]
    return APP_LANGUAGES.firstOrNull {
        val locale = java.util.Locale.forLanguageTag(it.tag)
        locale.language == system.language && (locale.country.isEmpty() || locale.country == system.country)
    }?.tag ?: "en"
}

fun languageName(tag: String): Int = APP_LANGUAGES.first { it.tag == effectiveLanguage(tag) }.name

@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val current = remember { effectiveLanguage(com.draxilmotion.liftarm.util.AppLanguage.current(context)) }
    var pending by remember { mutableStateOf<AppLang?>(null) }
    SettingsPage(stringResource(R.string.settings_language), onBack) {
        ListGroup {
            APP_LANGUAGES.forEachIndexed { i, lang ->
                if (i > 0) ListDivider()
                LanguageRow(lang, current == lang.tag) {
                    if (activity != null && current != lang.tag) pending = lang
                }
            }
        }
    }
    pending?.let { lang ->
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.language_restart_title), onDismiss = { pending = null }) {
            Text(stringResource(R.string.language_restart_text, stringResource(lang.name)), style = LiftTheme.type.body, color = LiftTheme.colors.text)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { pending = null }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.language_restart), {
                    pending = null
                    activity?.let { com.draxilmotion.liftarm.util.AppLanguage.setAndRestart(it, lang.tag) }
                }, height = 40.dp)
            }
        }
    }
}

@Composable
private fun LanguageRow(lang: AppLang, selected: Boolean, onClick: () -> Unit) {
    val c = LiftTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { Flag(lang.tag) }
        Text(stringResource(lang.name), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
        LanguageMark(selected)
    }
}

@Composable
private fun LanguageMark(selected: Boolean) {
    if (selected) Icon(LiftIcons.Check, contentDescription = null, tint = LiftTheme.accentInk, modifier = Modifier.size(20.dp))
    else Spacer(Modifier.size(20.dp))
}

private fun DrawScope.flagStar(cx: Float, cy: Float, r: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) r else r * 0.382f
        val a = -Math.PI / 2 + i * Math.PI / 5
        val x = cx + (radius * kotlin.math.cos(a)).toFloat()
        val y = cy + (radius * kotlin.math.sin(a)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

@Composable
private fun Flag(tag: String) {
    val shape = RoundedCornerShape(4.dp)
    Canvas(Modifier.size(width = 30.dp, height = 20.dp).clip(shape).border(1.dp, LiftTheme.colors.rim, shape)) {
        val w = size.width
        val h = size.height
        fun bands(horizontal: Boolean, colors: List<Color>) = colors.forEachIndexed { i, col ->
            if (horizontal) drawRect(col, Offset(0f, i * h / colors.size), Size(w, h / colors.size))
            else drawRect(col, Offset(i * w / colors.size, 0f), Size(w / colors.size, h))
        }
        when (tag) {
            "en" -> {
                val red = Color(0xFFC8102E)
                drawRect(Color(0xFF012169))
                drawLine(Color.White, Offset(0f, 0f), Offset(w, h), h * 0.2f)
                drawLine(Color.White, Offset(0f, h), Offset(w, 0f), h * 0.2f)
                drawLine(red, Offset(0f, 0f), Offset(w, h), h * 0.07f)
                drawLine(red, Offset(0f, h), Offset(w, 0f), h * 0.07f)
                drawRect(Color.White, Offset(0f, h / 3f), Size(w, h / 3f))
                drawRect(Color.White, Offset(w / 2f - h / 6f, 0f), Size(h / 3f, h))
                drawRect(red, Offset(0f, h * 0.4f), Size(w, h * 0.2f))
                drawRect(red, Offset(w / 2f - h * 0.1f, 0f), Size(h * 0.2f, h))
            }
            "ru" -> bands(true, listOf(Color.White, Color(0xFF0039A6), Color(0xFFD52B1E)))
            "fr" -> bands(false, listOf(Color(0xFF002395), Color.White, Color(0xFFED2939)))
            "es" -> {
                drawRect(Color(0xFFAA151B))
                drawRect(Color(0xFFF1BF00), Offset(0f, h / 4f), Size(w, h / 2f))
            }
            "pt" -> {
                drawRect(Color(0xFF009C3B))
                val diamond = Path().apply {
                    moveTo(w * 0.085f, h / 2f)
                    lineTo(w / 2f, h * 0.12f)
                    lineTo(w * 0.915f, h / 2f)
                    lineTo(w / 2f, h * 0.88f)
                    close()
                }
                drawPath(diamond, Color(0xFFFFDF00))
                drawCircle(Color(0xFF002776), h * 0.25f)
            }
            "de" -> bands(true, listOf(Color.Black, Color(0xFFDD0000), Color(0xFFFFCE00)))
            "nl" -> bands(true, listOf(Color(0xFFAE1C28), Color.White, Color(0xFF21468B)))
            "zh-CN" -> {
                val yellow = Color(0xFFFFDE00)
                drawRect(Color(0xFFEE1C25))
                flagStar(w * 5f / 30f, h * 5f / 20f, h * 3f / 20f, yellow)
                listOf(10f to 2f, 12f to 4f, 12f to 7f, 10f to 9f).forEach { (x, y) -> flagStar(w * x / 30f, h * y / 20f, h / 20f, yellow) }
            }
            "ja" -> {
                drawRect(Color.White)
                drawCircle(Color(0xFFBC002D), h * 0.3f)
            }
        }
    }
}

const val DOC_TERMS = "terms"
const val DOC_PRIVACY = "privacy"
const val DOC_RELEASE_NOTES = "release_notes"

@Composable
fun DocumentScreen(doc: String, onBack: () -> Unit) {
    val (title, text) = when (doc) {
        DOC_TERMS -> R.string.about_terms to R.string.doc_terms
        DOC_PRIVACY -> R.string.about_privacy to R.string.doc_privacy
        else -> R.string.about_release_notes to R.string.doc_release_notes
    }
    SettingsPage(stringResource(title), onBack) {
        DocText(stringResource(text))
    }
}

@Composable
private fun DocText(text: String) {
    val c = LiftTheme.colors
    val accent = LiftTheme.accentInk
    fun styled(line: String) = androidx.compose.ui.text.buildAnnotatedString {
        val parts = line.split("**")
        parts.forEachIndexed { i, part ->
            if (i % 2 == 1) withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold, color = c.text)) { append(part) } else append(part)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Spacer(Modifier.height(4.dp))
                line.startsWith("## ") -> Text(line.removePrefix("## "), style = LiftTheme.type.heading, color = c.text, modifier = Modifier.padding(top = 8.dp))
                line.startsWith("- ") -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 9.dp).size(6.dp).clip(androidx.compose.foundation.shape.CircleShape).background(accent))
                    Text(styled(line.removePrefix("- ")), style = LiftTheme.type.body, color = c.muted, modifier = Modifier.weight(1f))
                }
                else -> Text(styled(line), style = LiftTheme.type.body, color = c.muted)
            }
        }
    }
}

@Composable
fun catalogSummary(info: com.draxilmotion.liftarm.util.CatalogManager.Info): String {
    val kind = stringResource(if (info.kind == com.draxilmotion.liftarm.util.CatalogManager.Kind.FULL) R.string.catalog_full else R.string.catalog_lite)
    val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(info.updatedAt))
    return stringResource(R.string.catalog_summary, kind, date)
}

@Composable
fun CatalogScreen(onBack: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val catalog = com.draxilmotion.liftarm.util.CatalogManager
    val progress by catalog.progress.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val info = remember(progress == null, refresh) { catalog.info(context) }
    val deleted = stringResource(R.string.catalog_deleted)
    val sizes by androidx.compose.runtime.produceState<Map<com.draxilmotion.liftarm.util.CatalogManager.Kind, Long>?>(null) { value = catalog.downloadSizes() }
    var choice by rememberSaveable { mutableStateOf(info?.kind ?: com.draxilmotion.liftarm.util.CatalogManager.Kind.LITE) }
    var confirmDelete by remember { mutableStateOf(false) }
    val noNetwork = stringResource(R.string.catalog_no_network)
    fun size(bytes: Long): String = android.text.format.Formatter.formatShortFileSize(context, bytes)
    fun start(kind: com.draxilmotion.liftarm.util.CatalogManager.Kind) {
        if (catalog.networkReady(context)) catalog.start(context, kind)
        else com.draxilmotion.liftarm.ui.design.LiftNotice.show(noNetwork, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING, long = true)
    }

    SettingsPage(stringResource(R.string.settings_catalog), onBack) {
        Text(stringResource(R.string.catalog_intro), style = LiftTheme.type.body, color = c.muted)
        ListGroup {
            ListRow(
                stringResource(R.string.catalog_status),
                subtitle = info?.let { catalogSummary(it) + " · " + size(it.bytes) } ?: stringResource(R.string.catalog_none),
                icon = LiftIcons.Collection
            )
        }
        val running = progress
        if (running != null) {
            LiftCard(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.catalog_downloading, running.percent), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text)
                Box(Modifier.fillMaxWidth().padding(top = 10.dp).height(8.dp).clip(LiftShapes.pill).background(c.card2)) {
                    Box(Modifier.fillMaxWidth(running.percent / 100f).height(8.dp).clip(LiftShapes.pill).background(LiftTheme.accent))
                }
                PillButton(stringResource(R.string.common_cancel), { catalog.cancel() }, style = PillStyle.Secondary, height = 40.dp, modifier = Modifier.padding(top = 12.dp))
            }
        } else {
            SectionLabel(stringResource(R.string.catalog_choose))
            listOf(com.draxilmotion.liftarm.util.CatalogManager.Kind.LITE, com.draxilmotion.liftarm.util.CatalogManager.Kind.FULL).forEach { kind ->
                val selected = choice == kind
                val full = kind == com.draxilmotion.liftarm.util.CatalogManager.Kind.FULL
                LiftCard(
                    Modifier.fillMaxWidth().border(1.5.dp, if (selected) LiftTheme.accent else androidx.compose.ui.graphics.Color.Transparent, LiftShapes.card),
                    onClick = { choice = kind }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(if (full) R.string.catalog_full else R.string.catalog_lite), style = LiftTheme.type.heading, color = c.text, modifier = Modifier.weight(1f))
                        sizes?.get(kind)?.takeIf { it > 0 }?.let { Text(stringResource(R.string.catalog_download_size, size(it)), style = LiftTheme.type.caption, color = c.muted) }
                    }
                    Text(stringResource(if (full) R.string.catalog_full_sub else R.string.catalog_lite_sub), style = LiftTheme.type.bodySmall, color = c.muted, modifier = Modifier.padding(top = 4.dp))
                }
            }
            PillButton(
                stringResource(if (info == null) R.string.catalog_download else if (info.kind == choice) R.string.catalog_update_now else R.string.catalog_switch),
                { start(choice) },
                icon = LiftIcons.Download,
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            )
            if (info != null) {
                PillButton(stringResource(R.string.catalog_delete), { confirmDelete = true }, icon = LiftIcons.Trash, style = PillStyle.Danger, modifier = Modifier.fillMaxWidth())
            }
        }
        Text(stringResource(R.string.catalog_footer), style = LiftTheme.type.caption, color = c.muted)
    }

    if (confirmDelete) {
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.catalog_delete_title), onDismiss = { confirmDelete = false }) {
            Text(stringResource(R.string.catalog_delete_text), style = LiftTheme.type.body, color = c.muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { confirmDelete = false }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.catalog_delete), {
                    catalog.delete(context)
                    confirmDelete = false
                    refresh++
                    com.draxilmotion.liftarm.ui.design.LiftNotice.show(deleted, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                }, style = PillStyle.Danger, height = 40.dp)
            }
        }
    }
}

@Composable
fun StorageScreen(onBack: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var report by remember { mutableStateOf<com.draxilmotion.liftarm.util.StorageUtils.StorageReport?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var clearing by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(refreshKey) {
        report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.draxilmotion.liftarm.util.StorageUtils.storageReport(context) }
    }
    val cleared = stringResource(R.string.storage_images_cleared)
    val catalogDeleted = stringResource(R.string.catalog_deleted)
    fun size(bytes: Long?): String = bytes?.let { android.text.format.Formatter.formatShortFileSize(context, it) } ?: "…"

    SettingsPage(stringResource(R.string.storage_title), onBack) {
        Text(stringResource(R.string.storage_intro), style = LiftTheme.type.body, color = c.muted)
        ListGroup {
            ListRow(
                stringResource(R.string.storage_images),
                subtitle = stringResource(R.string.storage_images_sub),
                icon = LiftIcons.Image,
                trailing = { Text(size(report?.images), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text) }
            )
            Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                PillButton(
                    stringResource(R.string.storage_clear_images),
                    onClick = {
                        clearing = true
                        scope.launch {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.draxilmotion.liftarm.util.StorageUtils.clearPartImages(context) }
                            clearing = false
                            refreshKey++
                            com.draxilmotion.liftarm.ui.design.LiftNotice.show(cleared, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                        }
                    },
                    icon = LiftIcons.Trash,
                    style = PillStyle.Danger,
                    enabled = !clearing && (report?.images ?: 0L) > 0L,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            ListDivider()
            ListRow(
                stringResource(R.string.storage_projects),
                subtitle = stringResource(R.string.storage_projects_sub),
                icon = LiftIcons.Projects,
                trailing = { Text(size(report?.projectMedia), style = LiftTheme.type.body, color = c.text) }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.storage_rc),
                subtitle = stringResource(R.string.storage_rc_sub),
                icon = LiftIcons.Rc,
                trailing = { Text(size(report?.rc), style = LiftTheme.type.body, color = c.text) }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.storage_database),
                subtitle = stringResource(R.string.storage_database_sub),
                icon = LiftIcons.Collection,
                trailing = { Text(size(report?.database), style = LiftTheme.type.body, color = c.text) }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.settings_catalog),
                subtitle = stringResource(R.string.storage_catalog_sub),
                icon = LiftIcons.Download,
                trailing = { Text(size(report?.catalog), style = LiftTheme.type.body, color = c.text) }
            )
            if ((report?.catalog ?: 0L) > 0L) {
                Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    PillButton(
                        stringResource(R.string.catalog_delete),
                        onClick = {
                            com.draxilmotion.liftarm.util.CatalogManager.delete(context)
                            refreshKey++
                            com.draxilmotion.liftarm.ui.design.LiftNotice.show(catalogDeleted, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                        },
                        icon = LiftIcons.Trash,
                        style = PillStyle.Danger,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            ListDivider()
            ListRow(
                stringResource(R.string.storage_other),
                icon = LiftIcons.Dots,
                trailing = { Text(size(report?.other), style = LiftTheme.type.body, color = c.text) }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.storage_total),
                trailing = { Text(size(report?.total), style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.text) }
            )
        }
        Text(stringResource(R.string.storage_cache_note), style = LiftTheme.type.caption, color = c.muted)
    }
}

private val BackupMimeTypes = arrayOf("application/zip", "application/x-zip-compressed", "application/x-zip", "application/octet-stream")

@Composable
fun BackupScreen(onBack: () -> Unit) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var confirmUri by remember { mutableStateOf<Uri?>(null) }
    var failed by remember { mutableStateOf(false) }
    var confirmErase by remember { mutableStateOf(false) }
    val eraseFailed = stringResource(R.string.backup_erase_failed)
    val exported = stringResource(R.string.backup_exported)
    val exportFailed = stringResource(R.string.backup_export_failed)
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val out = context.contentResolver.openOutputStream(uri) ?: error("no stream")
                    out.use { com.draxilmotion.liftarm.util.AppBackup.export(context, it) }
                }.isSuccess
            }
            busy = false
            com.draxilmotion.liftarm.ui.design.LiftNotice.show(
                if (ok) exported else exportFailed,
                if (ok) com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS else com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR
            )
        }
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirmUri = uri
    }

    SettingsPage(stringResource(R.string.backup_title), onBack) {
        Text(stringResource(R.string.backup_intro), style = LiftTheme.type.body, color = c.muted)
        ListGroup {
            ListRow(
                stringResource(R.string.backup_export), subtitle = stringResource(R.string.backup_export_sub), icon = LiftIcons.Share,
                onClick = {
                    if (!busy) exportLauncher.launch("Liftarm_backup_${java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())}.zip")
                }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.backup_import), subtitle = stringResource(R.string.backup_import_sub), icon = LiftIcons.Upload,
                onClick = { if (!busy) importLauncher.launch(BackupMimeTypes) }
            )
        }
        ListGroup {
            ListRow(
                stringResource(R.string.backup_erase), subtitle = stringResource(R.string.backup_erase_sub), icon = LiftIcons.Trash, iconTint = c.error,
                onClick = { if (!busy) confirmErase = true }
            )
        }
        if (busy) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), color = LiftTheme.accent, strokeWidth = 2.dp)
                Text(stringResource(R.string.backup_working), style = LiftTheme.type.caption, color = c.muted)
            }
        }
        Text(stringResource(R.string.backup_android_note), style = LiftTheme.type.caption, color = c.muted)
    }

    confirmUri?.let { uri ->
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.backup_confirm_title), onDismiss = { confirmUri = null }) {
            Text(stringResource(R.string.backup_confirm_text), style = LiftTheme.type.body, color = c.text)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { confirmUri = null }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.backup_confirm_button), {
                    confirmUri = null
                    busy = true
                    scope.launch {
                        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.use { com.draxilmotion.liftarm.util.AppBackup.stageImport(context, it) } ?: false
                            }.getOrDefault(false)
                        }
                        busy = false
                        if (ok && activity != null) com.draxilmotion.liftarm.util.AppBackup.restart(activity) else failed = true
                    }
                }, style = PillStyle.Danger, height = 40.dp)
            }
        }
    }

    if (confirmErase) {
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.backup_erase_title), onDismiss = { confirmErase = false }) {
            Text(stringResource(R.string.backup_erase_text), style = LiftTheme.type.body, color = c.text)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End)) {
                PillButton(stringResource(R.string.common_cancel), { confirmErase = false }, style = PillStyle.Secondary, height = 40.dp)
                PillButton(stringResource(R.string.backup_erase_button), {
                    confirmErase = false
                    if (activity != null) com.draxilmotion.liftarm.util.AppBackup.requestErase(activity)
                    else com.draxilmotion.liftarm.ui.design.LiftNotice.show(eraseFailed, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
                }, style = PillStyle.Danger, height = 40.dp)
            }
        }
    }

    if (failed) {
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.backup_failed_title), onDismiss = { failed = false }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(c.error.copy(alpha = 0.14f)).border(1.5.dp, c.error, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                    Text("!", style = LiftTheme.type.title.copy(fontWeight = FontWeight.Bold), color = c.error)
                }
                Text(stringResource(R.string.backup_failed), style = LiftTheme.type.body, color = c.text, modifier = Modifier.weight(1f))
            }
            PillButton(stringResource(R.string.common_ok), { failed = false }, height = 40.dp, modifier = Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun CreditRow(name: String, role: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = LiftTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = LiftTheme.colors.text, modifier = Modifier.weight(1f))
        Text(role, style = LiftTheme.type.caption, color = LiftTheme.colors.muted, textAlign = TextAlign.End)
    }
}
