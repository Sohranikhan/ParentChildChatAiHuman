//<<<<<<< HEAD:app/src/main/java/com/example/fullchatwithtyping/NotificationTrackerService.kt
package com.example.fullchatwithtyping

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class NotificationTrackerService : NotificationListenerService() {
    private var socketService: SocketService? = null
    private var isBound = false
    private val TAG = "NotificationTracker"

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as SocketService.LocalBinder
            socketService = binder.getService()
            isBound = true
            Log.d(TAG, "Bound to SocketService")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            socketService = null
            Log.w(TAG, "Disconnected from SocketService")
        }
    }

    override fun onCreate() {
        super.onCreate()
        Intent(this, SocketService::class.java).also { intent ->
            bindService(intent, connection, Context.BIND_AUTO_CREATE)
        }
        Log.d(TAG, "NotificationTrackerService created")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn?.let { notification ->
            val packageName = notification.packageName
            val extras = notification.notification.extras
            val title = extras.getString(Notification.EXTRA_TITLE) ?: "No Title"
            val text = extras.getString(Notification.EXTRA_TEXT) ?: "No Text"
            val timestamp = notification.postTime
            val notificationId = notification.id.toString() // Unique per notification instance

            val notificationData = mapOf(
                "id" to "$packageName-$notificationId-$timestamp", // Unique ID
                "packageName" to packageName,
                "title" to title,
                "text" to text,
                "timestamp" to timestamp.toString()
            )


            if (isBound && socketService != null) {
                socketService?.emitData("notification_data", notificationData)
                Log.d(TAG, "Emitted notification: $title from $packageName")
            } else {
                Log.e(TAG, "SocketService not bound, isBound=$isBound")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
        Log.d(TAG, "NotificationTrackerService destroyed")
    }
}
//package com.example.fullgamewithtyping
//
//import android.app.Notification
//import android.content.ComponentName
//import android.content.Context
//import android.content.Intent
//import android.content.ServiceConnection
//import android.os.IBinder
//import android.service.notification.NotificationListenerService
//import android.service.notification.StatusBarNotification
//import android.util.Log
//
//class NotificationTrackerService : NotificationListenerService() {
//    private var socketService: SocketService? = null
//    private var isBound = false
//    private val TAG = "NotificationTracker"
//
//    private val connection = object : ServiceConnection {
//        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
//            val binder = service as SocketService.LocalBinder
//            socketService = binder.getService()
//            isBound = true
//            Log.d(TAG, "Bound to SocketService")
//        }
//
//        override fun onServiceDisconnected(name: ComponentName?) {
//            isBound = false
//            socketService = null
//            Log.w(TAG, "Disconnected from SocketService")
//        }
//    }
//
//    override fun onCreate() {
//        super.onCreate()
//        Intent(this, SocketService::class.java).also { intent ->
//            bindService(intent, connection, Context.BIND_AUTO_CREATE)
//        }
//        Log.d(TAG, "NotificationTrackerService created")
//    }
//
//    override fun onNotificationPosted(sbn: StatusBarNotification?) {
//        super.onNotificationPosted(sbn)
//        sbn?.let { notification ->
//            val packageName = notification.packageName
//            val extras = notification.notification.extras
//            val title = extras.getString(Notification.EXTRA_TITLE) ?: "No Title"
//            val text = extras.getString(Notification.EXTRA_TEXT) ?: "No Text"
//            val timestamp = notification.postTime
//            val notificationId = notification.id.toString() // Unique per notification instance
//
//            val notificationData = mapOf(
//                "id" to "$packageName-$notificationId-$timestamp", // Unique ID
//                "packageName" to packageName,
//                "title" to title,
//                "text" to text,
//                "timestamp" to timestamp.toString()
//            )
//
//
//            if (isBound && socketService != null) {
//                socketService?.emitData("notification_data", notificationData)
//                Log.d(TAG, "Emitted notification: $title from $packageName")
//            } else {
//                Log.e(TAG, "SocketService not bound, isBound=$isBound")
//            }
//        }
//    }
//
//    override fun onDestroy() {
//        super.onDestroy()
//        if (isBound) {
//            unbindService(connection)
//            isBound = false
//        }
//        Log.d(TAG, "NotificationTrackerService destroyed")
//    }
//}
