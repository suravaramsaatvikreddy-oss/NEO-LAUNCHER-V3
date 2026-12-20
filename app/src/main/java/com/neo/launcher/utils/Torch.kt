package com.neo.launcher.utils

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

/** Flashlight control. Toggling the torch does not need the CAMERA permission. */
object Torch {
    private var cameraId: String? = null
    private var on = false
    private var registered = false

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) on = enabled
        }
    }

    private fun manager(context: Context): CameraManager? {
        val cm = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return null
        if (cameraId == null) {
            cameraId = try {
                cm.cameraIdList.firstOrNull { id ->
                    val c = cm.getCameraCharacteristics(id)
                    c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                        c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                }
            } catch (e: Exception) {
                null
            }
        }
        if (!registered && cameraId != null) {
            cm.registerTorchCallback(callback, null)
            registered = true
        }
        return cm
    }

    fun isAvailable(context: Context): Boolean {
        manager(context)
        return cameraId != null
    }

    fun toggle(context: Context): Boolean {
        val cm = manager(context) ?: return false
        val id = cameraId ?: return false
        return try {
            cm.setTorchMode(id, !on)
            on = !on
            true
        } catch (e: Exception) {
            false
        }
    }
}
