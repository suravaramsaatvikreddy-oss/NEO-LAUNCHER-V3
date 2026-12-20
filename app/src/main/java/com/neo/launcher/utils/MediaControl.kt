package com.neo.launcher.utils

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

object MediaControl {
    /** Sends a play/pause key press to whichever media app is active. Needs no permission. */
    fun playPause(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
    }
}
