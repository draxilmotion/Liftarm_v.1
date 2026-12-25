package com.draxilmotion.liftarm.ui

import android.content.Intent
import com.draxilmotion.liftarm.R
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.draxilmotion.liftarm.data.*
import com.draxilmotion.liftarm.ui.tools.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.*

object Screen {
    const val Splash = "splash"
    const val Home = "home"
    const val RcMoc = "rc_moc"
    const val MocInternal = "moc_internal/{projectId}"
    const val Tools = "tools"
    const val About = "about"
    const val Search = "search"
    const val Collection = "collection"
    const val Projects = "projects"
    const val Settings = "settings"
}

val RebrickableColors = mapOf(
    "0" to "Black", "1" to "Blue", "2" to "Green", "3" to "Dark Turquoise", "4" to "Red",
    "5" to "Dark Pink", "6" to "Brown", "7" to "Light Gray", "8" to "Dark Gray", "9" to "Light Blue",
    "10" to "Bright Green", "11" to "Light Turquoise", "12" to "Salmon", "13" to "Pink", "14" to "Yellow",
    "15" to "White", "17" to "Light Green", "18" to "Light Yellow", "19" to "Tan", "20" to "Light Violet",
    "21" to "Glow In Dark Opaque", "22" to "Purple", "23" to "Dark Blue-Violet", "25" to "Orange",
    "26" to "Magenta", "27" to "Rust", "28" to "Dark Brown", "29" to "Bright Pink", "30" to "Medium Lavender",
    "31" to "Medium Azure", "32" to "Medium Pink", "33" to "Light Lime", "34" to "Light Orange",
    "35" to "Trans-Clear", "36" to "Trans-Red", "40" to "Trans-Black", "41" to "Trans-Light Blue",
    "42" to "Trans-Neon Green", "43" to "Trans-Neon Orange", "45" to "Trans-Pink", "46" to "Trans-Yellow",
    "47" to "Trans-Dark Blue", "52" to "Trans-Purple", "54" to "Trans-Bright Green", "57" to "Trans-Neon Yellow",
    "60" to "Trans-Very Lt Blue", "61" to "Pearl Gold", "62" to "Pearl Silver", "63" to "Pearl White",
    "64" to "Pearl Copper", "66" to "Pearl Light Gray", "67" to "Pearl Dark Gray", "68" to "Very Light Orange",
    "69" to "Light Purple", "70" to "Reddish Brown", "71" to "Light Bluish Gray", "72" to "Dark Bluish Gray",
    "73" to "Very Light Bluish Gray", "74" to "Medium Green", "77" to "Light Pink", "78" to "Light Nougat",
    "79" to "Dark Tan", "84" to "Medium Nougat", "85" to "Dark Purple", "86" to "Light Brown",
    "89" to "Royal Blue", "92" to "Nougat", "100" to "Light Salmon", "110" to "Violet",
    "112" to "Medium Bluish Green", "114" to "Glitter Trans-Dark Pink", "115" to "Medium Yellowish Green",
    "118" to "Light Bluish Green", "120" to "Light Yellowish Green", "125" to "Light Olive Green",
    "128" to "Dark Orange", "132" to "Speckle Black-Silver", "133" to "Speckle Black-Gold",
    "134" to "Speckle Black-Copper", "148" to "Dark Purple", "150" to "Medium Lavender",
    "151" to "Very Light Dark Blue", "156" to "Medium Orange", "158" to "Yellowish Green",
    "179" to "Flat Silver", "182" to "Trans-Orange", "191" to "Bright Light Orange", "212" to "Bright Light Blue",
    "216" to "Rust Orange", "226" to "Bright Light Yellow", "232" to "Sky Blue", "272" to "Dark Blue",
    "288" to "Dark Green", "297" to "Pearl Light Gold", "320" to "Dark Red", "321" to "Dark Azure",
    "322" to "Medium Azure", "323" to "Light Aqua", "326" to "Olive Green", "334" to "Medium Brown",
    "335" to "Sand Blue", "351" to "Medium Dark Pink", "366" to "Earth Orange", "373" to "Sand Red",
    "378" to "Sand Green", "383" to "Chrome Silver", "450" to "Fabuland Brown", "484" to "Dark Orange",
    "1000" to "Glow in Dark White", "1050" to "Coral", "1099" to "Glitter Trans-Pink",
    "1100" to "Glitter Trans-Clear", "1101" to "Glitter Trans-Purple", "1102" to "Trans-Neon Red"
)

val RebrickableColorRGBs = mapOf(
    "0" to "05131D", "1" to "0055BF", "2" to "237841", "3" to "008F9B", "4" to "C91A09",
    "5" to "C870A0", "6" to "583927", "7" to "9BA19D", "8" to "6D6E5C", "9" to "B4D2E3",
    "10" to "4B9F4A", "11" to "55A5AF", "12" to "F2705E", "13" to "FC97AC", "14" to "F2CD37",
    "15" to "FFFFFF", "17" to "C2DAB8", "18" to "FBE890", "19" to "E4CD9E", "20" to "C9CAE2",
    "21" to "D4D5C9", "22" to "81007B", "23" to "2032B0", "25" to "FE8A18", "26" to "923978",
    "27" to "B31004", "28" to "352100", "29" to "E4ADC8", "30" to "A06EB9", "31" to "36AEBF",
    "32" to "CA7A99", "33" to "D9E4A7", "34" to "F9BA61", "35" to "FCFCFC", "36" to "C91A09",
    "40" to "635F52", "41" to "AEEFEC", "42" to "F8F184", "43" to "FF800D", "45" to "E4ADC8",
    "46" to "F5CD2F", "47" to "0020A0", "52" to "A5A5CB", "54" to "D9E4A7", "57" to "B5A642",
    "60" to "C1DFF0", "61" to "AA7F2E", "62" to "D0D0D0", "63" to "F2F3F2", "64" to "764D3B",
    "66" to "9CA3A8", "67" to "575857", "68" to "F3CF9B", "69" to "CD6298", "70" to "582A12",
    "71" to "A0A5A9", "72" to "6C6E68", "73" to "E6E3E0", "74" to "73DCA1", "77" to "FECCCF",
    "78" to "F6D7B3", "79" to "958A73", "84" to "AA7D55", "85" to "3F3691", "86" to "7C503A",
    "89" to "4C61DB", "92" to "D09168", "100" to "FEBABD", "110" to "4354A3", "112" to "368E9E",
    "114" to "DF6695", "115" to "C7D23C", "118" to "B4D4F7", "120" to "C3E6B4", "125" to "A4BD46",
    "128" to "A95500", "132" to "05131D", "133" to "05131D", "134" to "05131D", "148" to "81007B",
    "150" to "A06EB9", "151" to "0020A0", "156" to "FE8A18", "158" to "DFEEA5", "179" to "898788",
    "182" to "F08F1C", "191" to "F8BB39", "212" to "9FC3E9", "216" to "872B17", "226" to "FFF03A",
    "232" to "7DBFDD", "272" to "0A3463", "288" to "184632", "297" to "D3C062", "320" to "720E0F",
    "321" to "078BC9", "322" to "36AEBF", "323" to "ADC3C0", "326" to "9B9A5A", "334" to "755945",
    "335" to "6074A1", "351" to "F785B1", "366" to "FA9C1C", "373" to "D67572", "378" to "A0BCAC",
    "383" to "E0E0E0", "450" to "B67B50", "484" to "A95500", "1000" to "D9D9D9", "1050" to "FF698F",
    "1099" to "E4ADC8", "1100" to "FFFFFF", "1101" to "A5A5CB", "1102" to "FF0040"
)

fun getLegoColorName(colorId: String): String {
    return RebrickableColors[colorId] ?: colorId
}

fun getLegoColorRgb(colorId: String): String {
    return RebrickableColorRGBs[colorId] ?: "808080"
}

fun openUrlSafely(context: android.content.Context, url: String) {
    if (url.isBlank()) return
    var finalUrl = url.trim()
    if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
        finalUrl = "https://$finalUrl"
    }
    try {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(finalUrl))
        context.startActivity(intent)
    } catch (e: Exception) {
        android.util.Log.e("Liftarm", "Failed to open URL: $finalUrl", e)
        com.draxilmotion.liftarm.ui.design.LiftNotice.show(context.getString(R.string.link_open_failed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetSearchScreen(
    viewModel: RebrickableViewModel,
    projectViewModel: ProjectViewModel,
    settingsViewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    mocViewModel: MocInternalViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val isOnline by settingsViewModel.isOnline.collectAsState()
    val isOfflineModeEnabled = settingsViewModel.isOfflineModeEnabled

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    val appLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(appLifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) mocViewModel.appBackgrounded()
        }
        appLifecycle.lifecycle.addObserver(observer)
        onDispose { appLifecycle.lifecycle.removeObserver(observer) }
    }
    val currentDestination = navBackStackEntry?.destination

    val context = LocalContext.current

    val currentRoute = currentDestination?.route
    var activeProjectId by rememberSaveable { mutableStateOf<Long?>(null) }
    var splashFinished by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(splashFinished) {
        if (splashFinished && currentRoute == Screen.Splash) {
            try {
                if (navController.graph.findNode(Screen.Home) != null) {
                    navController.navigate(Screen.Home) {
                        popUpTo(Screen.Splash) { inclusive = true }
                    }
                } else {
                    android.util.Log.e("Liftarm", "Navigation graph error: Home route not found")
                }
            } catch (e: Exception) {
                android.util.Log.e("Liftarm", "Splash navigation failed", e)
            }
        }
    }

    val collectionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { fileUri ->
            viewModel.importFile(fileUri, context.contentResolver)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        uri?.let { viewModel.exportCollection(it, context, viewModel.selectedExportKind) }
    }

    val setsListState = rememberLazyListState()
    val partsListState = rememberLazyListState()
    val collectionSetsState = rememberLazyListState()
    val collectionPartsState = rememberLazyListState()

    if (viewModel.isSyncing) {
        ImportProgressDialog(
            progress = viewModel.syncProgress,
            total = viewModel.syncTotal,
            status = viewModel.syncStatusText,
            eta = viewModel.syncEta
        )
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { paddingValues ->

            val pillIndex = sectionIndexOf(currentRoute)
            val showPill = pillIndex != null && (viewModel.selectedSet == null || currentRoute == Screen.Search || currentRoute == Screen.Collection)
            val pillSpace = if (showPill) 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp
            val bottomPadding = paddingValues.calculateBottomPadding() + pillSpace

            Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Screen.Splash,
                modifier = Modifier.fillMaxSize(),

                enterTransition = {
                    when {
                        initialState.destination.route == Screen.Splash -> fadeIn(animationSpec = tween(400))
                        isTabSwitch(initialState.destination.route, targetState.destination.route) -> com.draxilmotion.liftarm.ui.design.LiftMotion.tabEnter()
                        else -> com.draxilmotion.liftarm.ui.design.LiftMotion.deeperEnter()
                    }
                },
                exitTransition = {
                    when {
                        initialState.destination.route == Screen.Splash -> fadeOut(animationSpec = tween(400))
                        isTabSwitch(initialState.destination.route, targetState.destination.route) -> com.draxilmotion.liftarm.ui.design.LiftMotion.tabExit()
                        else -> com.draxilmotion.liftarm.ui.design.LiftMotion.deeperExit()
                    }
                },
                popEnterTransition = {
                    if (isTabSwitch(initialState.destination.route, targetState.destination.route)) com.draxilmotion.liftarm.ui.design.LiftMotion.tabEnter()
                    else com.draxilmotion.liftarm.ui.design.LiftMotion.backEnter()
                },
                popExitTransition = {
                    if (isTabSwitch(initialState.destination.route, targetState.destination.route)) com.draxilmotion.liftarm.ui.design.LiftMotion.tabExit()
                    else com.draxilmotion.liftarm.ui.design.LiftMotion.backExit()
                }
            ) {
                composable(Screen.Splash) {
                    SplashScreen(onTimeout = { splashFinished = true })
                }
                composable(Screen.Home) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        HomeScreen(
                            onOpenCollection = { navigateToSection(navController, Screen.Collection, viewModel) },
                            onOpenTools = { navigateToSection(navController, Screen.Tools, viewModel) },
                            onOpenProjects = { navigateToSection(navController, Screen.Projects, viewModel) },
                            onOpenRc = { navigateToSection(navController, Screen.RcMoc, viewModel) },
                            onOpenSettings = { if (navController.currentDestination?.route != Screen.Settings) navController.navigate(Screen.Settings) }
                        ) }
                    }
                }
                composable(Screen.RcMoc) {
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                        RcMocScreen(
                            onSelectSection = { i -> navigateToSection(navController, SectionRoutes[i], viewModel) },
                            onLaunchController = { profile ->
                                navController.navigate("moc_internal/${profile.id}")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
                composable(Screen.MocInternal) { backStackEntry ->
                    val projectId = backStackEntry.arguments?.getString("projectId")?.toLongOrNull() ?: -1L
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding)) {
                        MocInternalScreen(
                            projectId = projectId,
                            onBack = { navController.popBackStack() },
                            viewModel = mocViewModel
                        )
                    }
                }
                composable(Screen.Tools) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        ToolsScreen(onNavigateToTool = { route -> navController.navigate(route) })
                    } }
                }
                composable("tools_gears") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { GearsToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_motors") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { MotorsToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_angles") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { AnglesToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_wheels") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { WheelsToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_colors") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { ColorsToolScreen(viewModel, onBack = { navController.popBackStack() }) } } }
                composable("tools_shocks") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { ShocksToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_gear_catalog") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { GearCatalogScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_pneumatics") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { PneumaticsToolScreen(onBack = { navController.popBackStack() }) } } }
                composable("tools_ai") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { AiIdeasToolScreen(viewModel, projectViewModel, onBack = { navController.popBackStack() }) } } }
                composable(
                    "tools_mechanisms?id={id}",
                    arguments = listOf(androidx.navigation.navArgument("id") { type = androidx.navigation.NavType.StringType; nullable = true; defaultValue = null })
                ) { entry -> Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { MechanismsToolScreen(onBack = { navController.popBackStack() }, projectViewModel = projectViewModel, initialMechanismId = entry.arguments?.getString("id")) } } }
                composable(Screen.About) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        LiftAboutScreen(onBack = { navController.popBackStack() }, onOpenDoc = { navController.navigate("settings_doc/$it") })
                    } }
                }
                composable("settings_guide") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { QuickGuideScreen(onBack = { navController.popBackStack() }, onOpenTopic = { navController.navigate("settings_guide/$it") }) } } }
                composable("settings_guide/{topic}") { entry -> Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { GuideTopicScreen(entry.arguments?.getString("topic").orEmpty(), onBack = { navController.popBackStack() }) } } }
                composable("settings_support") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { SupportScreen(onBack = { navController.popBackStack() }) } } }
                composable("settings_storage") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { StorageScreen(onBack = { navController.popBackStack() }) } } }
                composable("settings_backup") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { BackupScreen(onBack = { navController.popBackStack() }) } } }
                composable("settings_doc/{doc}") { entry -> Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { DocumentScreen(entry.arguments?.getString("doc").orEmpty(), onBack = { navController.popBackStack() }) } } }
                composable("settings_language") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { LanguageScreen(onBack = { navController.popBackStack() }) } } }
                composable("settings_catalog") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { CatalogScreen(onBack = { navController.popBackStack() }) } } }
                composable("settings_rate") { Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) { RateAppScreen(onBack = { navController.popBackStack() }) } } }

                composable(Screen.Search) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        val listState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        androidx.compose.animation.AnimatedContent(
                            targetState = viewModel.selectedSet != null,
                            transitionSpec = {
                                if (targetState) com.draxilmotion.liftarm.ui.design.LiftMotion.deeperEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.deeperExit()
                                else com.draxilmotion.liftarm.ui.design.LiftMotion.backEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.backExit()
                            },
                            label = "searchSetPage"
                        ) { showSet ->
                            if (showSet) SetPageScreen(viewModel, projectViewModel)
                            else listState.SaveableStateProvider("findOnline") { FindOnlineScreen(viewModel, projectViewModel, setsListState, partsListState, onBack = { navigateToSection(navController, Screen.Collection, viewModel) }) }
                        } }
                    }
                }
                composable(Screen.Collection) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        val listState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        androidx.compose.animation.AnimatedContent(
                            targetState = viewModel.selectedSet != null,
                            transitionSpec = {
                                if (targetState) com.draxilmotion.liftarm.ui.design.LiftMotion.deeperEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.deeperExit()
                                else com.draxilmotion.liftarm.ui.design.LiftMotion.backEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.backExit()
                            },
                            label = "collectionSetPage"
                        ) { showSet ->
                            if (showSet) SetPageScreen(viewModel, projectViewModel)
                            else listState.SaveableStateProvider("collection") { CollectionScreen(
                                viewModel = viewModel,
                                projectViewModel = projectViewModel,
                                setsListState = collectionSetsState,
                                partsListState = collectionPartsState,
                                onImportClick = { collectionPicker.launch("*/*") },
                                onExportClick = { viewModel.showExportOptionsDialog = true },
                                onOpenSearch = { navigateToSection(navController, Screen.Search, viewModel) }
                            ) }
                        } }
                    }
                }
                composable(Screen.Projects) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        val projects by projectViewModel.allProjects.collectAsState()
                        val openProject = projects.find { it.id == activeProjectId }
                        val listState = androidx.compose.runtime.saveable.rememberSaveableStateHolder()

                        androidx.compose.animation.AnimatedContent(
                            targetState = openProject,
                            contentKey = { it?.id },
                            transitionSpec = {
                                if (targetState != null) com.draxilmotion.liftarm.ui.design.LiftMotion.deeperEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.deeperExit()
                                else com.draxilmotion.liftarm.ui.design.LiftMotion.backEnter() togetherWith com.draxilmotion.liftarm.ui.design.LiftMotion.backExit()
                            },
                            label = "projectPage"
                        ) { project ->
                            if (project != null) ProjectPageScreen(project, projectViewModel, onBack = { activeProjectId = null }, onOpenMechanism = { navController.navigate("tools_mechanisms?id=$it") })
                            else listState.SaveableStateProvider("projectsLobby") { ProjectsLobbyScreen(projectViewModel, onOpenProject = { activeProjectId = it }) }
                        } }
                    }
                }
                composable(Screen.Settings) {
                    Box(modifier = Modifier.fillMaxSize()) { androidx.compose.runtime.CompositionLocalProvider(com.draxilmotion.liftarm.ui.design.LocalBottomBarSpace provides pillSpace + paddingValues.calculateBottomPadding()) {
                        LiftSettingsScreen(
                            viewModel = settingsViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToAbout = { navController.navigate(Screen.About) },
                            onOpenPage = { route -> navController.navigate(route) }
                        ) }
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showPill,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val items = listOf(
                    com.draxilmotion.liftarm.ui.design.NavItem(stringResource(com.draxilmotion.liftarm.R.string.nav_home), com.draxilmotion.liftarm.ui.design.LiftIcons.Home, com.draxilmotion.liftarm.ui.theme.LiftSection.Home),
                    com.draxilmotion.liftarm.ui.design.NavItem(stringResource(com.draxilmotion.liftarm.R.string.nav_collection), com.draxilmotion.liftarm.ui.design.LiftIcons.Collection, com.draxilmotion.liftarm.ui.theme.LiftSection.Collection),
                    com.draxilmotion.liftarm.ui.design.NavItem(stringResource(com.draxilmotion.liftarm.R.string.nav_tools), com.draxilmotion.liftarm.ui.design.LiftIcons.Tools, com.draxilmotion.liftarm.ui.theme.LiftSection.Tools),
                    com.draxilmotion.liftarm.ui.design.NavItem(stringResource(com.draxilmotion.liftarm.R.string.nav_projects), com.draxilmotion.liftarm.ui.design.LiftIcons.Projects, com.draxilmotion.liftarm.ui.theme.LiftSection.Projects),
                    com.draxilmotion.liftarm.ui.design.NavItem(stringResource(com.draxilmotion.liftarm.R.string.nav_rc), com.draxilmotion.liftarm.ui.design.LiftIcons.Rc, com.draxilmotion.liftarm.ui.theme.LiftSection.Rc)
                )
                com.draxilmotion.liftarm.ui.design.BottomNavPill(
                    items = items,
                    selectedIndex = pillIndex ?: 0,

                    onSelect = { i -> activeProjectId = null; navigateToSection(navController, SectionRoutes[i], viewModel) },
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            }
        }
    }

    if (!isOnline && !isOfflineModeEnabled) {
        com.draxilmotion.liftarm.ui.design.LiftDialog(title = stringResource(R.string.offline_title), onDismiss = { }, dismissible = false) {
            val offlineColors = com.draxilmotion.liftarm.ui.theme.LiftTheme.colors
            val offlineType = com.draxilmotion.liftarm.ui.theme.LiftTheme.type
            Text(stringResource(R.string.offline_text), style = offlineType.body, color = offlineColors.muted)
            Text(stringResource(R.string.offline_list_title), style = offlineType.bodySmall, fontWeight = FontWeight.SemiBold, color = offlineColors.text)
            val catalogKind = remember { com.draxilmotion.liftarm.util.CatalogManager.info(context)?.kind }
            val offlineItems = when (catalogKind) {
                com.draxilmotion.liftarm.util.CatalogManager.Kind.FULL -> listOf(R.string.offline_item_pictures, R.string.offline_item_ai)
                com.draxilmotion.liftarm.util.CatalogManager.Kind.LITE -> listOf(R.string.offline_item_add_sets, R.string.offline_item_pictures, R.string.offline_item_ai)
                null -> listOf(R.string.offline_item_search, R.string.offline_item_pictures, R.string.offline_item_ai)
            }
            offlineItems.forEach { item ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(com.draxilmotion.liftarm.ui.theme.LiftTheme.accent))
                    Text(stringResource(item), style = offlineType.bodySmall, color = offlineColors.text, modifier = Modifier.weight(1f))
                }
            }
            Text(stringResource(R.string.offline_works), style = offlineType.bodySmall, color = offlineColors.muted)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                com.draxilmotion.liftarm.ui.design.PillButton(
                    stringResource(R.string.offline_enable),
                    { settingsViewModel.setOfflineMode(true) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 44.dp
                )
                com.draxilmotion.liftarm.ui.design.PillButton(
                    stringResource(R.string.offline_settings),
                    {
                        try {
                            context.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS))
                        } catch (e: Exception) {
                            context.startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = com.draxilmotion.liftarm.ui.design.PillStyle.Secondary,
                    height = 44.dp
                )
            }
        }
    }

    if (viewModel.showUnsupportedFileDialog) {
        UnsupportedFileDialog(fileName = viewModel.unsupportedFileName, onDismiss = { viewModel.showUnsupportedFileDialog = false })
    }

    viewModel.pendingImport?.let { parsed ->
        ImportConfirmDialog(parsed, onCancel = { viewModel.pendingImport = null }, onConfirm = { viewModel.confirmImport(it) })
    }
    viewModel.importReport?.let { ImportReportDialog(it) { viewModel.importReport = null } }
    viewModel.importError?.let { ImportErrorDialog(it) { viewModel.importError = null } }

    if (viewModel.showExportStatusDialog) {
        ExportStatusDialog(message = viewModel.exportStatusMessage, onDismiss = { viewModel.showExportStatusDialog = false })
    }

    if (viewModel.showExportOptionsDialog) {
        CollectionExportDialog(
            onDismiss = { viewModel.showExportOptionsDialog = false },
            onExport = { kind ->
                viewModel.selectedExportKind = kind
                viewModel.showExportOptionsDialog = false
                exportLauncher.launch(kind.fileName)
            }
        )
    }
}

@Composable
fun FullScreenImageViewer(imagePath: String, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset += pan
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = imagePath,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    ),
                contentScale = ContentScale.Fit
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(24.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(com.draxilmotion.liftarm.ui.design.LiftIcons.X, contentDescription = stringResource(R.string.action_close), tint = Color.White)
            }
            if (scale > 1f) {
                TextButton(
                    onClick = { scale = 1f; offset = Offset.Zero },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(24.dp).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                ) {
                    Text(stringResource(R.string.image_reset_zoom), color = Color.White)
                }
            }
        }
    }
}

@Composable
fun FullScreenVideoPlayer(videoPath: String, onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            androidx.compose.ui.viewinterop.AndroidView(
                factory = { ctx ->
                    android.widget.VideoView(ctx).apply {
                        try {
                            val file = java.io.File(videoPath)
                            if (file.exists()) {
                                setVideoPath(file.absolutePath)
                            } else {
                                setVideoURI(Uri.parse(videoPath))
                            }
                            val mediaController = android.widget.MediaController(ctx)
                            mediaController.setAnchorView(this)
                            setMediaController(mediaController)
                            setOnErrorListener { _, what, extra ->
                                com.draxilmotion.liftarm.ui.design.LiftNotice.show(ctx.getString(R.string.video_error, "$what,$extra"), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR, long = true)
                                true
                            }
                            start()
                        } catch (e: Exception) {
                            com.draxilmotion.liftarm.ui.design.LiftNotice.show(ctx.getString(R.string.video_error, e.message ?: ""), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR, long = true)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(24.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) { Icon(com.draxilmotion.liftarm.ui.design.LiftIcons.X, contentDescription = stringResource(R.string.action_close), tint = Color.White) }
        }
    }
}

@Composable
fun VideoThumbnail(videoUrl: String, modifier: Modifier = Modifier) {
    var bitmap by remember(videoUrl) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(videoUrl) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val retriever = android.media.MediaMetadataRetriever()
                if (videoUrl.startsWith("content://") || videoUrl.startsWith("http")) {
                    retriever.setDataSource(videoUrl, HashMap<String, String>())
                } else {
                    retriever.setDataSource(videoUrl)
                }
                val frame = retriever.getFrameAtTime(1000000, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                frame?.let { bitmap = it.asImageBitmap() }
                retriever.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    if (bitmap != null) {
        androidx.compose.foundation.Image(
            bitmap = bitmap!!,
            contentDescription = stringResource(R.string.video_thumbnail),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color.DarkGray),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

val SectionRoutes = listOf(Screen.Home, Screen.Collection, Screen.Tools, Screen.Projects, Screen.RcMoc)

fun sectionIndexOf(route: String?): Int? = when (route) {
    Screen.Home, Screen.Settings, Screen.About, "settings_guide", "settings_support", "settings_rate", "settings_storage", "settings_backup", "settings_doc/{doc}", "settings_language", "settings_guide/{topic}", "settings_catalog" -> 0
    Screen.Collection, Screen.Search -> 1
    Screen.Tools -> 2
    Screen.Projects -> 3

    else -> if (route?.startsWith("tools_") == true) 2 else null
}

fun isTabSwitch(from: String?, to: String?): Boolean {
    val tabs = setOf(Screen.Home, Screen.Collection, Screen.Tools, Screen.Projects, Screen.RcMoc, Screen.Search)
    return from in tabs && to in tabs
}

fun navigateToSection(navController: androidx.navigation.NavHostController, route: String, viewModel: RebrickableViewModel) {
    if (route == Screen.Search || route == Screen.Collection) viewModel.clearSelection()
    if (route == Screen.Home) {
        if (!navController.popBackStack(Screen.Home, inclusive = false)) {
            navController.navigate(Screen.Home) { launchSingleTop = true }
        }
        return
    }
    if (navController.currentDestination?.route == route) return
    navController.navigate(route) {
        popUpTo(Screen.Home)
        launchSingleTop = true
    }
}
