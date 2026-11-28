package com.lumolight.torch

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class FlashlightViewModel(app: Application) : AndroidViewModel(app) {

    private val controller = TorchController(app)

    val torchAvailable: Boolean = controller.cameraId != null
    val strengthSupported: Boolean = controller.supportsStrength

    val statusText: String = when {
        !torchAvailable -> "No flash found on this device"
        strengthSupported -> "Hardware torch strength active (Android 13+)"
        else -> "Hardware torch strength requires Android 13+; using Screen/Pulse intensity fallback on this OS"
    }

    var torchOn by mutableStateOf(false)
        private set

    /** 0.05..1.0 */
    var intensity by mutableFloatStateOf(1f)
        private set

    var strobe by mutableStateOf(false)
        private set

    /** Strobe frequency in Hz. */
    var strobeHz by mutableFloatStateOf(4f)
        private set

    private var job: Job? = null

    fun requestTorch(on: Boolean) {
        torchOn = on
        restart()
    }

    fun changeIntensity(value: Float) {
        intensity = value
        if (torchOn) restart()
    }

    fun requestStrobe(on: Boolean) {
        strobe = on
        restart()
    }

    fun changeStrobeHz(hz: Float) {
        strobeHz = hz
        if (strobe && torchOn) restart()
    }

    /** Cancels the running driver and starts a new one matching current state. */
    private fun restart() {
        job?.cancel()
        if (!torchAvailable) return
        job = viewModelScope.launch(Dispatchers.IO) {
            when {
                !torchOn -> controller.setTorch(false)
                strobe -> strobeLoop()
                strengthSupported || intensity >= 0.99f -> turnOn()
                else -> pulseLoop()
            }
        }
    }

    private fun strengthLevel(): Int =
        (intensity * controller.maxStrength).roundToInt().coerceIn(1, controller.maxStrength)

    private fun turnOn() {
        if (strengthSupported) controller.setStrength(strengthLevel())
        else controller.setTorch(true)
    }

    /** Blinks at [strobeHz]. */
    private suspend fun CoroutineScope.strobeLoop() {
        val half = (500f / strobeHz).toLong().coerceAtLeast(30L)
        while (isActive) {
            turnOn()
            delay(half)
            controller.setTorch(false)
            delay(half)
        }
    }

    /**
     * Software dimmer for devices without strength control:
     * rapid on/off with duty cycle = intensity (100 ms period).
     */
    private suspend fun CoroutineScope.pulseLoop() {
        val period = 100L
        val onMs = (period * intensity).toLong().coerceIn(5L, period - 5L)
        while (isActive) {
            controller.setTorch(true)
            delay(onMs)
            controller.setTorch(false)
            delay(period - onMs)
        }
    }

    override fun onCleared() {
        job?.cancel()
        controller.setTorch(false)
        super.onCleared()
    }
}
