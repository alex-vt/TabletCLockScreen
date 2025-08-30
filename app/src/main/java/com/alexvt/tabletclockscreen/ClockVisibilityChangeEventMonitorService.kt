package com.alexvt.tabletclockscreen

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.IBinder
import android.util.Log

class ClockVisibilityChangeEventMonitorService : Service() {
    private val visibilityChangeEventReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                Log.d("ClockVisibilityChangeEventMonitorService", "onReceive: ${intent.action}")
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> checkAndShowClock()
                    Intent.ACTION_USER_PRESENT -> hideClock()
                    Intent.ACTION_POWER_CONNECTED -> checkAndShowClock()
                    Intent.ACTION_POWER_DISCONNECTED -> hideClock()
                    App.ACTION_WATCHDOG_ALARM -> checkAndShowClock()
                }
            }
        }

    override fun onCreate() {
        super.onCreate()
        Log.d("ClockVisibilityChangeEventMonitorService", "onCreate")

        createNotificationChannel()
        startForeground(1, createNotification())

        val filter =
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(App.ACTION_WATCHDOG_ALARM)
            }
        registerReceiver(visibilityChangeEventReceiver, filter, RECEIVER_EXPORTED)

        checkAndShowClock() // could be eligible to
    }

    private fun createNotificationChannel() {
        val channel =
            NotificationChannel(
                "clock_screen",
                "CLock Screen",
                NotificationManager.IMPORTANCE_LOW,
            )
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification(): Notification =
        Notification
            .Builder(this, "clock_screen")
            .setContentTitle("CLock Screen")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

    private fun hideClock() {
        setClockVisibility(false)
    }

    private fun checkAndShowClock() {
        if (isDeviceLocked() && isPowerConnected()) {
            setClockVisibility(true)
        }
    }

    private fun setClockVisibility(isVisibilityToShow: Boolean) {
        Log.d("ClockVisibilityChangeEventMonitorService", "setClockVisibility $isVisibilityToShow")
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                // Deliver finish signal to existing instance without recreating it
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("finish", !isVisibilityToShow)
            },
        )
    }

    private fun isDeviceLocked(): Boolean = (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).isKeyguardLocked

    private fun isPowerConnected(): Boolean {
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val pluggedState = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        return pluggedState in
            listOf(
                BatteryManager.BATTERY_PLUGGED_AC,
                BatteryManager.BATTERY_PLUGGED_DOCK,
                BatteryManager.BATTERY_PLUGGED_USB,
                BatteryManager.BATTERY_PLUGGED_WIRELESS,
            )
    }

    override fun onDestroy() {
        unregisterReceiver(visibilityChangeEventReceiver)
        Log.d("ClockVisibilityChangeEventMonitorService", "onDestroy")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
