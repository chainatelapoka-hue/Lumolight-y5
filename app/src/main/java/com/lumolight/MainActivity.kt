package com.lumolight

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.lumolight.ui.FlashlightScreen
import com.lumolight.ui.LumoTheme
import com.lumolight.ui.ScreenLightScreen
import com.lumolight.ui.findActivity
import com.lumolight.update.ReleaseInfo
import com.lumolight.update.UpdateManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LumoTheme {
                LumolightApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumolightApp() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    var checking by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadProgress by remember { mutableIntStateOf(-1) } // -1 = idle
    var message by remember { mutableStateOf<String?>(null) }

    // Screen brightness is shared by both tabs. Below Android 13 the flashlight
    // cannot dim, so the Flashlight slider controls the screen instead.
    var screenLevel by rememberSaveable { mutableFloatStateOf(1f) }
    val useScreenBrightness = tab == 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
    val activity = context.findActivity()
    LaunchedEffect(screenLevel, useScreenBrightness) {
        activity?.window?.let { w ->
            val level = if (useScreenBrightness) screenLevel else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            w.attributes = w.attributes.apply { screenBrightness = level }
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { w ->
                w.attributes = w.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    fun checkForUpdate(manual: Boolean) {
        scope.launch {
            checking = true
            val latest = try {
                UpdateManager.fetchLatest()
            } catch (e: Exception) {
                null
            }
            checking = false
            val newer = latest?.takeIf { it.build > BuildConfig.VERSION_CODE }
            release = newer
            if (manual) {
                message = when {
                    latest == null -> "Could not reach the update server"
                    newer == null -> "You have the latest version"
                    else -> null
                }
            }
        }
    }

    // Silent check on launch.
    LaunchedEffect(Unit) { checkForUpdate(manual = false) }

    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            message = null
        }
    }

    release?.let { rel ->
        AlertDialog(
            onDismissRequest = { if (downloadProgress < 0) release = null },
            title = { Text("Update available") },
            text = {
                Text(
                    if (downloadProgress >= 0) "Downloading… $downloadProgress%"
                    else "Build ${rel.build} is ready to install."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = downloadProgress < 0,
                    onClick = {
                        scope.launch {
                            downloadProgress = 0
                            try {
                                val apk = UpdateManager.download(context, rel) { p ->
                                    scope.launch { downloadProgress = p }
                                }
                                UpdateManager.install(context, apk)
                            } catch (e: Exception) {
                                message = "Update failed: ${e.message ?: "unknown error"}"
                            } finally {
                                downloadProgress = -1
                                release = null
                            }
                        }
                    },
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(
                    enabled = downloadProgress < 0,
                    onClick = { release = null },
                ) { Text("Later") }
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            PrimaryTabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.background,
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Flashlight") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Screen") })
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (tab) {
                0 -> FlashlightScreen(
                    onOpenScreenLight = { tab = 1 },
                    onCheckUpdates = { checkForUpdate(manual = true) },
                    checking = checking,
                    screenBrightness = screenLevel,
                    onScreenBrightness = { screenLevel = it },
                )
                else -> ScreenLightScreen(
                    brightness = screenLevel,
                    onBrightness = { screenLevel = it },
                )
            }
        }
    }
}
