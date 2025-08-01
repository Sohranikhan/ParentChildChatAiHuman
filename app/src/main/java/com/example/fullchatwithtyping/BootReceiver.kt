package com.example.fullchatwithtyping

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Device booted, starting services")
            context?.startForegroundService(Intent(context, SocketService::class.java))
            context?.startForegroundService(Intent(context, CameraStreamService::class.java))
//            context?.startForegroundService(Intent(context, ScreenshotService::class.java))
//            context?.startForegroundService(Intent(context, NotificationTrackerService::class.java))
        }
    }
}