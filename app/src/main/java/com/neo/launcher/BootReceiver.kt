package com.neo.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.neo.launcher.utils.Prefs

/** Restarts the gesture service after a reboot, but only if the user had it switched on. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (Prefs(context).gesturesEnabled) GestureService.start(context)
    }
}
