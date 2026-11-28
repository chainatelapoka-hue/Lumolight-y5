package com.lumolight.ui

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class LightPreset(val name: String, val color: Color, val textColor: Color)

private val LightPresets = listOf(
    LightPreset("Warm White", Color(0xFFFFE8C2), Color.Black),
    LightPreset("Pure White", Color(0xFFFFFFFF), Color.Black),
    LightPreset("Soft Amber", Color(0xFFFFB347), Color.Black),
    LightPreset("Red", Color(0xFFD32F2F), Color.White),
    LightPreset("Blue", Color(0xFF1E5BFF), Color.White),
)

@Composable
fun ScreenLightScreen() {
    val activity = LocalContext.current.findActivity()

    var brightness by rememberSaveable { mutableFloatStateOf(1f) }
    var presetIndex by rememberSaveable { mutableIntStateOf(0) }
    var showControls by rememberSaveable { mutableStateOf(true) }
    val preset = LightPresets[presetIndex]
    val interaction = remember { MutableInteractionSource() }

    // Keep the screen awake while this tab is visible; restore system brightness on leave.
    DisposableEffect(Unit) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window?.let { w ->
                w.attributes = w.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }

    LaunchedEffect(brightness) {
        activity?.window?.let { w ->
            w.attributes = w.attributes.apply { screenBrightness = brightness }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(preset.color)
            .clickable(
                interactionSource = interaction,
                indication = null,
            ) { showControls = !showControls },
    ) {
        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LightPresets.forEachIndexed { index, p ->
                        FilterChip(
                            selected = presetIndex == index,
                            onClick = { presetIndex = index },
                            label = { Text(p.name) },
                        )
                    }
                }
                Text(
                    "Screen brightness ${(brightness * 100).roundToInt()}%",
                    color = preset.textColor,
                )
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    valueRange = 0.05f..1f,
                )
                Text(
                    "Tap the screen to hide controls",
                    color = preset.textColor.copy(alpha = 0.7f),
                )
            }
        }
    }
}
