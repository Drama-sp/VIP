package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PrivacyConfig
import com.example.data.PrivacyMaskMode
import com.example.data.PrivacyPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PrivacyOverlayService : Service() {

    companion object {
        const val CHANNEL_ID = "escudo_tilt_overlay_channel"
        const val NOTIFICATION_ID = 4091

        const val ACTION_START = "com.example.action.START_SHIELD"
        const val ACTION_STOP = "com.example.action.STOP_SHIELD"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE"
        const val ACTION_TOGGLE_BLACKOUT = "com.example.action.TOGGLE_BLACKOUT"
        const val ACTION_CALIBRATE = "com.example.action.CALIBRATE"

        fun start(context: Context) {
            val intent = Intent(context, PrivacyOverlayService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PrivacyOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var sensorManager: TiltPrivacySensorManager
    private lateinit var preferencesRepository: PrivacyPreferencesRepository

    private var filterView: PrivacyFilterView? = null
    private var filterLayoutParams: WindowManager.LayoutParams? = null
    private var floatingController: FloatingControlController? = null
    private var lastKeepAwakeFlag: Boolean? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        sensorManager = TiltPrivacySensorManager(this)
        preferencesRepository = PrivacyPreferencesRepository(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelfAndCleanUp()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                PrivacyStateHolder.updateConfig { it.copy(isPaused = !it.isPaused) }
                updateNotification()
                return START_STICKY
            }
            ACTION_TOGGLE_BLACKOUT -> {
                PrivacyStateHolder.updateConfig {
                    it.copy(manualBlackoutActive = !it.manualBlackoutActive, isPaused = false)
                }
                updateNotification()
                return START_STICKY
            }
            ACTION_CALIBRATE -> {
                sensorManager.calibrateZero()
                return START_STICKY
            }
        }

        startForegroundNotification()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            PrivacyStateHolder.setServiceRunning(false)
            stopSelf()
            return START_NOT_STICKY
        }

        attachOverlaysIfNeeded()
        sensorManager.start()
        PrivacyStateHolder.setServiceRunning(true)

        observeStateFlows()
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val notification = buildNotification(PrivacyStateHolder.config.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlaysIfNeeded() {
        if (filterView == null) {
            val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

            val keepAwake = if (PrivacyStateHolder.config.value.keepScreenAwake) {
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            } else {
                0
            }
            lastKeepAwakeFlag = PrivacyStateHolder.config.value.keepScreenAwake

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                windowType,
                baseFlags or keepAwake,
                PixelFormat.TRANSLUCENT
            )

            val view = PrivacyFilterView(this)
            filterView = view
            filterLayoutParams = params
            windowManager.addView(view, params)
        }

        if (floatingController == null) {
            floatingController = FloatingControlController(
                context = this,
                windowManager = windowManager,
                onCalibrate = { sensorManager.calibrateZero() },
                onTogglePause = {
                    PrivacyStateHolder.updateConfig { it.copy(isPaused = !it.isPaused) }
                    updateNotification()
                },
                onToggleBlackout = {
                    PrivacyStateHolder.updateConfig {
                        it.copy(manualBlackoutActive = !it.manualBlackoutActive, isPaused = false)
                    }
                    updateNotification()
                },
                onCycleMode = {
                    val modes = PrivacyMaskMode.entries
                    PrivacyStateHolder.updateConfig { cfg ->
                        val nextIdx = (modes.indexOf(cfg.maskMode) + 1) % modes.size
                        val nextCfg = cfg.copy(maskMode = modes[nextIdx])
                        serviceScope.launch { preferencesRepository.saveConfig(nextCfg) }
                        nextCfg
                    }
                },
                onStopService = { stopSelfAndCleanUp() }
            ).also { it.attach() }
        }
    }

    private fun observeStateFlows() {
        serviceScope.launch {
            sensorManager.reading.collectLatest { reading ->
                PrivacyStateHolder.updateTiltReading(reading)
                renderOverlayFrame()
            }
        }
        serviceScope.launch {
            PrivacyStateHolder.config.collectLatest { config ->
                syncKeepScreenAwakeFlag(config)
                renderOverlayFrame()
                updateNotification()
            }
        }
        serviceScope.launch {
            PrivacyStateHolder.calibrateTriggerCount.collectLatest { count ->
                if (count > 0) {
                    sensorManager.calibrateZero()
                }
            }
        }
        serviceScope.launch {
            PrivacyStateHolder.simulatedTiltDeg.collectLatest {
                renderOverlayFrame()
            }
        }
    }

    private fun syncKeepScreenAwakeFlag(config: PrivacyConfig) {
        val view = filterView ?: return
        val params = filterLayoutParams ?: return
        val shouldKeepAwake = config.keepScreenAwake && !config.isPaused
        if (lastKeepAwakeFlag == shouldKeepAwake) return
        lastKeepAwakeFlag = shouldKeepAwake

        if (shouldKeepAwake) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON.inv()
        }
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun renderOverlayFrame() {
        val cfg = PrivacyStateHolder.config.value
        val status = PrivacyStateHolder.status.value
        val activeTilt = PrivacyStateHolder.simulatedTiltDeg.value ?: status.tiltReading.effectiveTiltDeg
        val isBlackout = status.isAutoBlackoutTriggered || cfg.manualBlackoutActive

        filterView?.updateFilterState(
            config = cfg,
            intensity = status.currentIntensity,
            isBlackout = isBlackout,
            directionalBias = status.tiltReading.directionalBias
        )
        floatingController?.updateState(
            tiltDeg = activeTilt,
            isPaused = cfg.isPaused,
            isBlackout = isBlackout,
            intensity = status.currentIntensity,
            mode = cfg.maskMode
        )
    }

    private fun stopSelfAndCleanUp() {
        PrivacyStateHolder.setServiceRunning(false)
        sensorManager.stop()
        filterView?.let { runCatching { windowManager.removeView(it) } }
        filterView = null
        floatingController?.detach()
        floatingController = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        PrivacyStateHolder.setServiceRunning(false)
        sensorManager.stop()
        filterView?.let { runCatching { windowManager.removeView(it) } }
        filterView = null
        floatingController?.detach()
        floatingController = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(PrivacyStateHolder.config.value))
    }

    private fun buildNotification(config: PrivacyConfig): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PrivacyOverlayService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val blackoutIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, PrivacyOverlayService::class.java).setAction(ACTION_TOGGLE_BLACKOUT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            3,
            Intent(this, PrivacyOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (config.isPaused) {
            getString(R.string.notification_text_paused)
        } else {
            getString(R.string.notification_text_active, config.triggerAngleDeg)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(bodyText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.action_toggle_pause), pauseIntent)
            .addAction(0, getString(R.string.action_blackout), blackoutIntent)
            .addAction(0, getString(R.string.action_stop), stopIntent)
            .build()
    }
}
