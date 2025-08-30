package com.alexvt.tabletclockscreen

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log

class App : Application() {
    override fun onCreate() {
        super.onCreate()

        setOrUpdateWatchdogAlarm(this)
    }

    private fun setOrUpdateWatchdogAlarm(context: Context) {
        val watchdogIntent =
            Intent(context, AutoStartReceiver::class.java).apply {
                action = ACTION_WATCHDOG_ALARM
            }

        val pendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                watchdogIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + WATCHDOG_INTERVAL_MILLIS,
            pendingIntent,
        )
        Log.d("App", "setOrUpdateWatchdogAlarm")
    }

    companion object {
        const val ACTION_WATCHDOG_ALARM = "com.alexvt.tabletclockscreen.WATCHDOG_ALARM"
        private const val WATCHDOG_INTERVAL_MILLIS = 60 * 1000L // 1 minute
        private const val REQUEST_CODE = 0
    }
}
