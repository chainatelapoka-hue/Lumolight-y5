package com.lumolight.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lumolight.torch.FlashlightViewModel
import kotlin.math.roundToInt

@Composable
fun FlashlightScreen(
    onOpenScreenLight: () -> Unit,
    onCheckUpdates: () -> Unit,
    checking: Boolean,
    screenBrightness: Float,
    onScreenBrightness: (Float) -> Unit,
    vm: FlashlightViewModel = viewModel(),
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            message = null
            vm.requestTorch(true)
        } else {
            message = "Camera permission is needed to switch the flash on."
        }
    }

    fun toggle() {
        if (vm.torchOn) {
            vm.requestTorch(false)
            return
        }
        val hasCamera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasCamera) vm.requestTorch(true) else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = vm.statusText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(8.dp))

        // Large central toggle
        val buttonColor = if (vm.torchOn) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant
        val labelColor = if (vm.torchOn) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface
        Box(
            modifier = Modifier
                .size(200.dp)
                .background(buttonColor, CircleShape)
                .clickable(enabled = vm.torchAvailable) { toggle() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (vm.torchOn) "ON" else "OFF",
                color = labelColor,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(16.dp)) {
                if (vm.strengthSupported) {
                    Text("Torch brightness ${(vm.intensity * 100).roundToInt()}%")
                    Slider(
                        value = vm.intensity,
                        onValueChange = { vm.changeIntensity(it) },
                        valueRange = 0.05f..1f,
                        enabled = vm.torchAvailable,
                    )
                } else {
                    Text("Screen brightness ${(screenBrightness * 100).roundToInt()}%")
                    Slider(
                        value = screenBrightness,
                        onValueChange = onScreenBrightness,
                        valueRange = 0.05f..1f,
                    )
                    Text(
                        "এই Android-এ torch আলো কমানো যায় না, তাই স্লাইডারটি স্ক্রিনের উজ্জ্বলতা নিয়ন্ত্রণ করে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Strobe")
                    Switch(
                        checked = vm.strobe,
                        onCheckedChange = { vm.requestStrobe(it) },
                        enabled = vm.torchAvailable,
                    )
                }
                if (vm.strobe) {
                    Text("Speed ${vm.strobeHz.roundToInt()} Hz")
                    Slider(
                        value = vm.strobeHz,
                        onValueChange = { vm.changeStrobeHz(it) },
                        valueRange = 1f..10f,
                        steps = 8,
                    )
                }
            }
        }

        OutlinedButton(onClick = onOpenScreenLight, modifier = Modifier.fillMaxWidth()) {
            Text("Full-Screen Light")
        }

        TextButton(onClick = onCheckUpdates, enabled = !checking) {
            Text(if (checking) "Checking…" else "Check for updates")
        }
    }
}
