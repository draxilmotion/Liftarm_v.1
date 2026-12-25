package com.draxilmotion.liftarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.draxilmotion.liftarm.BuildConfig
import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.design.LabeledSlider
import com.draxilmotion.liftarm.ui.design.LiftIcons
import com.draxilmotion.liftarm.ui.design.LiftSwitch
import com.draxilmotion.liftarm.ui.design.ListDivider
import com.draxilmotion.liftarm.ui.design.ListGroup
import com.draxilmotion.liftarm.ui.design.ListRow
import com.draxilmotion.liftarm.ui.design.ScreenHeader
import com.draxilmotion.liftarm.ui.design.SectionLabel
import com.draxilmotion.liftarm.ui.theme.LiftTheme
import kotlin.math.abs

private val TextSizeSteps = listOf(0.75f, 0.82f, 0.9f, 1.0f, 1.12f)
private val TextSizeNames = listOf(
    R.string.settings_text_size_1, R.string.settings_text_size_2, R.string.settings_text_size_3,
    R.string.settings_text_size_4, R.string.settings_text_size_5
)

private const val TELEGRAM_URL = ""


@Composable
fun LiftSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit, onNavigateToAbout: () -> Unit, onOpenPage: (String) -> Unit = {}) {
    val c = LiftTheme.colors
    val context = LocalContext.current
    val soon = stringResource(R.string.toast_link_soon)
    fun openOrSoon(url: String) {
        if (url.isBlank()) com.draxilmotion.liftarm.ui.design.LiftNotice.show(soon, com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.WARNING) else openUrlSafely(context, url)
    }

    val stepIndex = TextSizeSteps.indices.minBy { abs(TextSizeSteps[it] - viewModel.fontSizeMultiplier) }

    Column(
        Modifier.fillMaxSize().background(c.bg).verticalScroll(rememberScrollState())
            .statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader(title = stringResource(R.string.settings_title), onBack = onBack)
        Spacer(Modifier.height(4.dp))

        SectionLabel(stringResource(R.string.settings_group_appearance))
        ListGroup {
            ListRow(stringResource(R.string.settings_dark_theme), icon = LiftIcons.Moon,
                trailing = { LiftSwitch(viewModel.isDarkMode, { viewModel.toggleDarkMode(it) }) })
            ListDivider()
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                LabeledSlider(
                    label = stringResource(R.string.settings_text_size),
                    valueText = stringResource(TextSizeNames[stepIndex]),
                    value = stepIndex.toFloat(),
                    onValueChange = { v -> viewModel.setFontSize(TextSizeSteps[kotlin.math.round(v).toInt().coerceIn(0, TextSizeSteps.lastIndex)]) },
                    valueRange = 0f..TextSizeSteps.lastIndex.toFloat(),
                    steps = TextSizeSteps.size - 2
                )
                Text(stringResource(R.string.settings_text_size_sample), style = LiftTheme.type.body, color = c.muted)
            }
            ListDivider()
            val languageTag = androidx.compose.runtime.remember { com.draxilmotion.liftarm.util.AppLanguage.current(context) }
            ListRow(stringResource(R.string.settings_language), subtitle = stringResource(languageName(languageTag)), icon = LiftIcons.Globe,
                onClick = { onOpenPage("settings_language") })
        }

        SectionLabel(stringResource(R.string.settings_group_behaviour))
        ListGroup {
            ListRow(stringResource(R.string.settings_keep_screen_on), subtitle = stringResource(R.string.settings_keep_screen_on_sub), icon = LiftIcons.Sun,
                trailing = { LiftSwitch(viewModel.isKeepScreenOn, { viewModel.toggleKeepScreenOn(it) }) })
            ListDivider()
            ListRow(stringResource(R.string.settings_vibration), subtitle = stringResource(R.string.settings_vibration_sub), icon = LiftIcons.Vibrate,
                trailing = { LiftSwitch(viewModel.isVibrationEnabled, { viewModel.toggleVibration(it) }) })
            ListDivider()
            ListRow(stringResource(R.string.settings_offline), subtitle = stringResource(R.string.settings_offline_sub), icon = LiftIcons.Wifi,
                trailing = { LiftSwitch(viewModel.isOfflineModeEnabled, { viewModel.setOfflineMode(it) }) })
            ListDivider()
            ListRow(stringResource(R.string.settings_mobile_data), subtitle = stringResource(R.string.settings_mobile_data_sub), icon = LiftIcons.Download,
                trailing = { LiftSwitch(viewModel.isMobileDataDownloads, { viewModel.toggleMobileDataDownloads(it) }) })
        }

        SectionLabel(stringResource(R.string.settings_group_data))
        val storageTotal by androidx.compose.runtime.produceState<Long?>(null) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.draxilmotion.liftarm.util.StorageUtils.storageReport(context).total }
        }
        val catalogInfo = androidx.compose.runtime.remember { com.draxilmotion.liftarm.util.CatalogManager.info(context) }
        ListGroup {
            ListRow(
                stringResource(R.string.settings_catalog),
                subtitle = catalogInfo?.let { catalogSummary(it) } ?: stringResource(R.string.catalog_none),
                icon = LiftIcons.Collection,
                onClick = { onOpenPage("settings_catalog") }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.settings_storage),
                subtitle = storageTotal?.let { stringResource(R.string.settings_storage_sub, android.text.format.Formatter.formatShortFileSize(context, it)) },
                icon = LiftIcons.Layers,
                onClick = { onOpenPage("settings_storage") }
            )
            ListDivider()
            ListRow(
                stringResource(R.string.settings_backup),
                subtitle = stringResource(R.string.settings_backup_sub),
                icon = LiftIcons.Upload,
                onClick = { onOpenPage("settings_backup") }
            )
        }

        SectionLabel(stringResource(R.string.settings_group_support))
        ListGroup {
            ListRow(stringResource(R.string.settings_guide), subtitle = stringResource(R.string.settings_guide_sub), icon = LiftIcons.Book,
                onClick = { onOpenPage("settings_guide") })
            ListDivider()
            ListRow(stringResource(R.string.settings_support), subtitle = stringResource(R.string.settings_support_sub), icon = LiftIcons.Mail,
                onClick = { onOpenPage("settings_support") })
            ListDivider()
            ListRow(stringResource(R.string.settings_rate), icon = LiftIcons.Star,
                onClick = { onOpenPage("settings_rate") })
            ListDivider()
            ListRow(stringResource(R.string.settings_telegram), subtitle = stringResource(R.string.settings_telegram_sub), icon = LiftIcons.Tg,
                onClick = { openOrSoon(TELEGRAM_URL) })
            ListDivider()
            ListRow(stringResource(R.string.settings_about), icon = LiftIcons.Info, onClick = onNavigateToAbout)
        }

        Text(
            stringResource(R.string.settings_footer, BuildConfig.VERSION_NAME),
            style = LiftTheme.type.caption, color = c.muted, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        )
        Spacer(Modifier.height(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace.current))
    }
}
