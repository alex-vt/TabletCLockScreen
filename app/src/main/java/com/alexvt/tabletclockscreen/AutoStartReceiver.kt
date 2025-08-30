package com.alexvt.tabletclockscreen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class AutoStartReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        Log.d("AutoStartReceiver", "onReceive: ${intent.action}")

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            App.ACTION_WATCHDOG_ALARM,
            -> {
                context.startForegroundService(
                    Intent(context, ClockVisibilityChangeEventMonitorService::class.java),
                )
            }
        }
    }
}
