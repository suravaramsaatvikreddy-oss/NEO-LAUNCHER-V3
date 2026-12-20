package com.neo.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.MediaStore
import android.provider.Settings
import com.neo.launcher.utils.MotionGestures
import com.neo.launcher.utils.Prefs
import com.neo.launcher.utils.QuickActions
import com.neo.launcher.utils.toast

/**
 * Optional foreground service for Moto-style gestures (chop twice, twist twice).
 * It only exists while the user has switched "Gesture service" on, and shows a persistent notification.
 */
class GestureService : Service() {

    private var sensorManager: SensorManager? = null
    private var motion: MotionGestures? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_STATUS, "Gesture service", NotificationManager.IMPORTANCE_MIN)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ACTION, "Gesture actions", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Prefs(this).gesturesEnabled = false
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        registerSensors()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterSensors()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, SettingsActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, GestureService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val turnOff = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_stat), "TURN OFF", stop
        ).build()
        val notification = Notification.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("NEO quick gestures are on")
            .setContentText("Chop or twist your phone. Tap to change.")
            .setContentIntent(open)
            .addAction(turnOff)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            // FOREGROUND_SERVICE_TYPE_SPECIAL_USE (added in API 34)
            startForeground(NOTIFICATION_ID, notification, 0x40000000)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun registerSensors() {
        unregisterSensors()
        val prefs = Prefs(this)
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sensorManager = sm

        val mg = MotionGestures({ trigger(prefs.chopAction) }, { trigger(prefs.twistAction) })
        when (prefs.gestureSensitivity) {
            0 -> {
                mg.chopThreshold = 22f
                mg.twistThreshold = 6.5f
            }
            2 -> {
                mg.chopThreshold = 13f
                mg.twistThreshold = 3.5f
            }
            else -> {
                mg.chopThreshold = 17f
                mg.twistThreshold = 4.5f
            }
        }
        mg.chopEnabled = prefs.chopAction != QuickActions.NONE
        mg.twistEnabled = prefs.twistAction != QuickActions.NONE

        val accelerometer = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (mg.chopEnabled && accelerometer != null) {
            sm.registerListener(mg, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }
        val gyroscope = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (mg.twistEnabled && gyroscope != null) {
            sm.registerListener(mg, gyroscope, SensorManager.SENSOR_DELAY_GAME)
        }
        motion = mg

        if (prefs.gestureKeepAwake) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "neo:gestures")
            lock.acquire()
            wakeLock = lock
        }
    }

    private fun unregisterSensors() {
        val mg = motion
        if (mg != null) sensorManager?.unregisterListener(mg)
        motion = null
        val lock = wakeLock
        if (lock != null && lock.isHeld) lock.release()
        wakeLock = null
    }

    private fun trigger(action: Int) {
        vibrate()
        if (action == QuickActions.CAMERA) {
            openCameraFromBackground()
        } else {
            QuickActions.perform(this, action)
        }
    }

    /**
     * Android 10+ blocks apps from starting screens from the background. With the user-granted
     * "Display over other apps" permission it works; otherwise we post a tap-to-open notification.
     */
    private fun openCameraFromBackground() {
        val canStart = Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(this)
        if (canStart) {
            if (!QuickActions.openCamera(this)) toast("No camera app found")
            return
        }
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val pending = PendingIntent.getActivity(
            this, 2, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(this, CHANNEL_ACTION)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Open camera")
            .setContentText("Tap to open. Allow \"Display over other apps\" in NEO settings to skip this.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(ACTION_NOTIFICATION_ID, n)
    }

    private fun vibrate() {
        val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        v.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    companion object {
        private const val CHANNEL_STATUS = "neo_gestures_status"
        private const val CHANNEL_ACTION = "neo_gestures_actions"
        private const val NOTIFICATION_ID = 41
        private const val ACTION_NOTIFICATION_ID = 42
        const val ACTION_STOP = "com.neo.launcher.STOP_GESTURES"

        fun start(context: Context) {
            context.startForegroundService(Intent(context, GestureService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, GestureService::class.java))
        }
    }
}
