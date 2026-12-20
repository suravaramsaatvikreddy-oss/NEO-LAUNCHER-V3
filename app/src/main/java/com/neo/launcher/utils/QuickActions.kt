package com.neo.launcher.utils

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import com.neo.launcher.SettingsActivity

/** Actions that can be assigned to gestures. Screen-level actions (drawer, search, widgets) are handled by HomeActivity. */
object QuickActions {
    const val NONE = 0
    const val FLASHLIGHT = 1
    const val CAMERA = 2
    const val PLAY_PAUSE = 3
    const val DRAWER = 4
    const val SEARCH = 5
    const val WIDGETS = 6
    const val SETTINGS = 7
    const val FOCUS = 8

    private val NAMES = arrayOf(
        "NONE", "FLASHLIGHT", "CAMERA", "PLAY / PAUSE",
        "APP DRAWER", "SEARCH APPS", "WIDGETS PAGE", "LAUNCHER SETTINGS", "TOGGLE FOCUS MODE"
    )

    /** Every action, for gestures that happen on the home screen. */
    val ALL_IDS = intArrayOf(NONE, FLASHLIGHT, CAMERA, PLAY_PAUSE, DRAWER, SEARCH, WIDGETS, SETTINGS, FOCUS)

    /** Actions that make sense from the background service (no NEO screen needed). */
    val SERVICE_IDS = intArrayOf(NONE, FLASHLIGHT, CAMERA, PLAY_PAUSE)

    fun nameOf(id: Int): String = NAMES.getOrElse(id) { "NONE" }

    fun namesFor(ids: IntArray): Array<String> = Array(ids.size) { nameOf(ids[it]) }

    fun openCamera(context: Context): Boolean {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Runs actions that need no NEO screen. Returns true when the action was handled here. */
    fun perform(context: Context, id: Int): Boolean {
        when (id) {
            FLASHLIGHT -> {
                if (!Torch.toggle(context)) context.toast("Flashlight is not available")
                return true
            }
            CAMERA -> {
                if (!openCamera(context)) context.toast("No camera app found")
                return true
            }
            PLAY_PAUSE -> {
                MediaControl.playPause(context)
                return true
            }
            SETTINGS -> {
                context.startActivity(
                    Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return true
            }
            FOCUS -> {
                val prefs = Prefs(context)
                if (Focus.isActive(prefs)) {
                    prefs.focusMode = 0
                    context.toast("Focus mode off")
                } else {
                    prefs.focusMode = 1
                    context.toast("Focus mode on")
                }
                return true
            }
        }
        return false
    }
}
