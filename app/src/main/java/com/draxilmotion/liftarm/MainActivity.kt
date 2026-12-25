package com.draxilmotion.liftarm

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.draxilmotion.liftarm.ui.ProjectViewModel
import com.draxilmotion.liftarm.ui.RebrickableViewModel
import com.draxilmotion.liftarm.ui.SetSearchScreen
import com.draxilmotion.liftarm.ui.SettingsViewModel
import com.draxilmotion.liftarm.ui.theme.LiftarmTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.draxilmotion.liftarm.util.AppLanguage.wrap(newBase))
    }

    override fun onDestroy() {
        if (isFinishing) com.draxilmotion.liftarm.util.AppLanguage.commitDefault(this)
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) takeIncomingFile(intent)

        val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        } else {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }

        requestPermissionLauncher.launch(permissions.toTypedArray())

        val appContext = applicationContext
        Thread {
            try {
                com.draxilmotion.liftarm.data.AppDatabase.getDatabase(appContext)
            } catch (e: Exception) {
                android.util.Log.e("Liftarm", "Database init failed", e)
            }
        }.start()

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel()

            LaunchedEffect(settingsViewModel.isKeepScreenOn) {
                if (settingsViewModel.isKeepScreenOn) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(Unit) {
                when (com.draxilmotion.liftarm.util.AppBackup.consumeResult()) {
                    com.draxilmotion.liftarm.util.AppBackup.Result.IMPORTED -> com.draxilmotion.liftarm.ui.design.LiftNotice.show(getString(R.string.backup_imported), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                    com.draxilmotion.liftarm.util.AppBackup.Result.ERASED -> com.draxilmotion.liftarm.ui.design.LiftNotice.show(getString(R.string.backup_erased), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                    null -> Unit
                }
            }

            LaunchedEffect(Unit) {
                com.draxilmotion.liftarm.util.CatalogManager.maybeAutoUpdate(applicationContext)
                com.draxilmotion.liftarm.util.CatalogManager.events.collect { event ->
                    when (event) {
                        com.draxilmotion.liftarm.util.CatalogManager.Event.INSTALLED -> com.draxilmotion.liftarm.ui.design.LiftNotice.show(getString(R.string.catalog_installed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                        com.draxilmotion.liftarm.util.CatalogManager.Event.UPDATED -> com.draxilmotion.liftarm.ui.design.LiftNotice.show(getString(R.string.catalog_updated), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.SUCCESS)
                        com.draxilmotion.liftarm.util.CatalogManager.Event.FAILED -> com.draxilmotion.liftarm.ui.design.LiftNotice.show(getString(R.string.catalog_failed), com.draxilmotion.liftarm.ui.design.LiftNotice.Kind.ERROR, long = true)
                    }
                }
            }

            LaunchedEffect(settingsViewModel.isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { settingsViewModel.isDarkMode },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { settingsViewModel.isDarkMode }
                )
            }

            com.draxilmotion.liftarm.ui.AppHaptics.enabled = settingsViewModel.isVibrationEnabled
            val systemHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
            val gatedHaptic = androidx.compose.runtime.remember(systemHaptic) { com.draxilmotion.liftarm.ui.GatedHapticFeedback(systemHaptic) }

            LiftarmTheme(settingsViewModel) {
                CompositionLocalProvider(
                    LocalActivityResultRegistryOwner provides this@MainActivity,
                    androidx.compose.ui.platform.LocalHapticFeedback provides gatedHaptic
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        val viewModel: RebrickableViewModel = viewModel()
                        val projectViewModel: ProjectViewModel = viewModel()

                        val pendingUri by PendingImportHandler.pendingUri
                        LaunchedEffect(pendingUri) {
                            pendingUri?.let {
                                viewModel.importFile(it, applicationContext.contentResolver)
                                PendingImportHandler.pendingUri.value = null
                            }
                        }

                        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
                            SetSearchScreen(viewModel, projectViewModel, settingsViewModel)
                            com.draxilmotion.liftarm.ui.design.LiftNoticeHost()
                        }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (GamepadInputHook.onKey?.invoke(event) == true) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        if (GamepadInputHook.onMotion?.invoke(ev) == true) return true
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeIncomingFile(intent)
    }

    private fun takeIncomingFile(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW && uri.scheme == "content") {
            PendingImportHandler.pendingUri.value = uri
        }
    }
}

object PendingImportHandler {
    val pendingUri = androidx.compose.runtime.mutableStateOf<Uri?>(null)
}

object GamepadInputHook {
    @Volatile var onKey: ((android.view.KeyEvent) -> Boolean)? = null
    @Volatile var onMotion: ((android.view.MotionEvent) -> Boolean)? = null
}
