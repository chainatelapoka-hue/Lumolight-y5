package com.lumolight.torch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Thin wrapper around the rear camera LED torch.
 * Works on API 24+. Strength control is used only on API 33+.
 */
class TorchController(context: Context) {

    private val manager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    val cameraId: String? = findBackFlashCamera()

    /** Highest strength level the torch supports (API 33+ only, otherwise 1). */
    val maxStrength: Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) readMaxStrength() else 1

    val supportsStrength: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxStrength > 1

    private fun findBackFlashCamera(): String? = try {
        manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    } catch (e: Exception) {
        null
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun readMaxStrength(): Int = try {
        cameraId?.let {
            manager.getCameraCharacteristics(it)
                .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
        } ?: 1
    } catch (e: Exception) {
        1
    }

    /** Plain on/off. Works on every supported API level. */
    fun setTorch(on: Boolean): Boolean {
        val id = cameraId ?: return false
        return try {
            manager.setTorchMode(id, on)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Sets torch brightness level. Falls back to plain on/off below API 33. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun setStrength(level: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return setTorch(true)
        val id = cameraId ?: return false
        return try {
            manager.turnOnTorchWithStrengthLevel(id, level.coerceIn(1, maxStrength))
            true
        } catch (e: Exception) {
            false
        }
    }
}
