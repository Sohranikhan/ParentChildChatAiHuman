//package com.example.fullchatwithtyping
//
//import android.app.Activity.RESULT_OK
//import android.app.Notification
//import android.app.NotificationChannel
//import android.app.NotificationManager
//import android.app.Service
//import android.content.Context
//import android.content.Intent
//import android.content.ServiceConnection
//import android.content.ComponentName
//import android.media.projection.MediaProjection
//import android.media.projection.MediaProjectionManager
//import android.os.Handler
//import android.os.IBinder
//import android.os.Looper
//import android.os.Binder
//import android.os.Build
//import android.util.Log
//import androidx.core.app.NotificationCompat
//import android.content.SharedPreferences
//
//class MediaProjectionService : Service() {
//    private val TAG = "MediaProjectionService"
//    private var mediaProjection: MediaProjection? = null
//    private val NOTIFICATION_ID = 2
//    private val PERMISSION_LOST_NOTIFICATION_ID = 3
//    private val CHANNEL_ID = "MediaProjectionChannel"
//    private lateinit var prefs: SharedPreferences
//    private val mainHandler = Handler(Looper.getMainLooper())
//    private var isStopping = false
//    private var reRequestCount = 0
//    private val MAX_RE_REQUESTS = 2
////    private var screenshotService: ScreenshotService? = null
////    private var isScreenshotBound = false
//
//    inner class LocalBinder : Binder() {
//        fun getService(): MediaProjectionService = this@MediaProjectionService
//    }
//    private val binder = LocalBinder()
//
////    private val screenshotConnection = object : ServiceConnection {
////        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
////            screenshotService = (service as ScreenshotService.LocalBinder).getService()
////            isScreenshotBound = true
////            Log.d(TAG, "Bound to ScreenshotService")
////            // Set the media projection once bound
////            mediaProjection?.let {
////                ScreenshotService.setMediaProjection(this@MediaProjectionService, it)
////                Log.d(TAG, "MediaProjection set on ScreenshotService after binding")
////            }
////        }
////
////        override fun onServiceDisconnected(name: ComponentName?) {
////            isScreenshotBound = false
////            screenshotService = null
////            Log.w(TAG, "Disconnected from ScreenshotService")
////        }
////    }
//
//    override fun onBind(intent: Intent?): IBinder = binder
//
//    override fun onCreate() {
//        super.onCreate()
//        prefs = getSharedPreferences("MediaProjectionPrefs", Context.MODE_PRIVATE)
//        startForegroundService()
//        bindToScreenshotService()
//        Log.d(TAG, "MediaProjectionService created")
//    }
//
//    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
//        Log.d(TAG, "onStartCommand called with intent: $intent")
//        if (isStopping || prefs.getBoolean("serviceStopped", false)) {
//            stopSelfCleanly()
//            return START_NOT_STICKY
//        }
//
//        intent?.let {
//            val resultCode = it.getIntExtra("resultCode", -1)
//            val data = it.getParcelableExtra<Intent>("data")
//            if (resultCode == RESULT_OK && data != null) {
//                saveMediaProjectionData(resultCode, data)
//                initializeMediaProjection(resultCode, data)
//            } else {
//                Log.w(TAG, "Invalid intent data, attempting to restore")
//                restoreMediaProjection()
//            }
//        } ?: run {
//            Log.d(TAG, "No intent provided, attempting to restore")
//            restoreMediaProjection()
//        }
//
//        return START_STICKY
//    }
//
////    private fun initializeMediaProjection(resultCode: Int, data: Intent) {
////        try {
////            val mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
////            mediaProjection?.stop() // Clean up any existing projection
////            mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
////                ?: throw IllegalStateException("Failed to create MediaProjection")
////
////            mediaProjection?.registerCallback(object : MediaProjection.Callback() {
////                override fun onStop() {
////                    Log.w(TAG, "MediaProjection stopped unexpectedly")
////                    mediaProjection = null
////                    if (isScreenshotBound) {
////                        ScreenshotService.setMediaProjection(this@MediaProjectionService, null)
////                    }
////                    if (!isStopping) {
////                        mainHandler.post {
////                            Log.d(TAG, "MediaProjection stopped, triggering restoration")
////                            restoreMediaProjection()
////                        }
////                    }
////                }
////            }, mainHandler)
////
////            if (isScreenshotBound && screenshotService != null) {
////                ScreenshotService.setMediaProjection(this, mediaProjection)
////                Log.d(TAG, "MediaProjection successfully passed to ScreenshotService")
////            } else {
////                Log.w(TAG, "ScreenshotService not bound yet, will set MediaProjection on bind")
////            }
////
////            reRequestCount = 0
////            Log.d(TAG, "MediaProjection initialized successfully")
////        } catch (e: Exception) {
////            Log.e(TAG, "Error initializing MediaProjection: ${e.message}", e)
////            mediaProjection = null
////            handlePermissionLoss()
////        }
////    }
//
////    private fun saveMediaProjectionData(resultCode: Int, data: Intent) {
////        prefs.edit()
////            .putInt("resultCode", resultCode)
////            .putString("data", data.toUri(0))
////            .putBoolean("serviceStopped", false)
////            .apply()
////        Log.d(TAG, "Saved MediaProjection data: resultCode=$resultCode")
////    }
//
////    private fun restoreMediaProjection() {
////        if (reRequestCount >= MAX_RE_REQUESTS) {
////            Log.w(TAG, "Max restoration attempts reached")
////            notifyServiceStopped()
////            stopSelfCleanly()
////            return
////        }
////
////        val resultCode = prefs.getInt("resultCode", -1)
////        val dataUri = prefs.getString("data", null)
////
////        if (resultCode != RESULT_OK || dataUri == null) {
////            Log.w(TAG, "No valid saved data for restoration")
////            handlePermissionLoss()
////            return
////        }
////
////        try {
////            val data = Intent.parseUri(dataUri, 0)
////            initializeMediaProjection(resultCode, data)
////            Log.d(TAG, "MediaProjection restored from saved data")
////        } catch (e: Exception) {
////            Log.e(TAG, "Failed to restore MediaProjection: ${e.message}", e)
////            handlePermissionLoss()
////        }
////    }
//
////    private fun startForegroundService() {
////        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
////            val channel = NotificationChannel(
////                CHANNEL_ID,
////                "Media Projection Service",
////                NotificationManager.IMPORTANCE_LOW
////            ).apply { setSound(null, null) }
////            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
////                ?: run {
////                    Log.e(TAG, "Failed to create notification channel")
////                    stopSelfCleanly()
////                    return
////                }
////        }
////
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Service")
////            .setContentText("Running in the background")
////            .setSmallIcon(android.R.drawable.ic_dialog_info)
////            .setPriority(NotificationCompat.PRIORITY_LOW)
////            .setOngoing(true)
////            .build()
////
////        try {
////            startForeground(NOTIFICATION_ID, notification)
////            Log.d(TAG, "Foreground service started")
////        } catch (e: Exception) {
////            Log.e(TAG, "Failed to start foreground service: ${e.message}", e)
////            stopSelfCleanly()
////        }
////    }
//
////    private fun handlePermissionLoss() {
////        if (isStopping) return
////
////        if (reRequestCount < MAX_RE_REQUESTS) {
////            reRequestCount++
////            Log.d(TAG, "Permission lost, attempt $reRequestCount/$MAX_RE_REQUESTS")
////            notifyPermissionLost()
////            val intent = Intent(this, MainActivity::class.java).apply {
////                putExtra("reRequestMediaProjection", true)
////                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
////            }
////            startActivity(intent)
////        } else {
////            Log.w(TAG, "Max re-request attempts reached")
////            notifyServiceStopped()
////            stopSelfCleanly()
////        }
////    }
//
////    private fun notifyPermissionLost() {
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Permission Lost")
////            .setContentText("Attempt $reRequestCount/$MAX_RE_REQUESTS to restore permission")
////            .setSmallIcon(android.R.drawable.ic_dialog_alert)
////            .setPriority(NotificationCompat.PRIORITY_HIGH)
////            .setAutoCancel(true)
////            .build()
////
////        getSystemService(NotificationManager::class.java)?.notify(
////            PERMISSION_LOST_NOTIFICATION_ID,
////            notification
////        ) ?: Log.e(TAG, "NotificationManager unavailable")
////    }
//
////    private fun notifyServiceStopped() {
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Stopped")
////            .setContentText("Unable to maintain screen capture permission")
////            .setSmallIcon(android.R.drawable.ic_dialog_alert)
////            .setPriority(NotificationCompat.PRIORITY_HIGH)
////            .setAutoCancel(true)
////            .build()
////
////        getSystemService(NotificationManager::class.java)?.notify(
////            PERMISSION_LOST_NOTIFICATION_ID,
////            notification
////        ) ?: Log.e(TAG, "NotificationManager unavailable")
////    }
//
////    private fun stopSelfCleanly() {
////        if (!isStopping) {
////            isStopping = true
////            mediaProjection?.stop()
////            mediaProjection = null
////            if (isScreenshotBound) {
////                ScreenshotService.setMediaProjection(this, null)
////                Log.d(TAG, "Cleared MediaProjection in ScreenshotService")
////            }
////            stopForeground(STOP_FOREGROUND_REMOVE)
////            stopSelf()
////            prefs.edit().putBoolean("serviceStopped", true).apply()
////            Log.d(TAG, "Service stopped cleanly")
////        }
////    }
//
////    private fun bindToScreenshotService() {
////        if (!isScreenshotBound) {
////            Intent(this, ScreenshotService::class.java).also { intent ->
////                startService(intent) // Ensure ScreenshotService is running
////                bindService(intent, screenshotConnection, Context.BIND_AUTO_CREATE)
////            }
////        }
////    }
//
//    override fun onTaskRemoved(rootIntent: Intent?) {
//        Log.d(TAG, "Task removed, keeping service alive")
//    }
//
//    override fun onDestroy() {
////        stopSelfCleanly()
////        if (isScreenshotBound) {
////            unbindService(screenshotConnection)
////            isScreenshotBound = false
////        }
//        super.onDestroy()
//        Log.d(TAG, "MediaProjectionService destroyed")
//    }
//}
//
////package com.example.fullgamewithtyping
////
////import android.app.Activity.RESULT_OK
////import android.app.Notification
////import android.app.NotificationChannel
////import android.app.NotificationManager
////import android.app.Service
////import android.content.Context
////import android.content.Intent
////import android.content.ServiceConnection
////import android.content.ComponentName
////import android.media.projection.MediaProjection
////import android.media.projection.MediaProjectionManager
////import android.os.Handler
////import android.os.IBinder
////import android.os.Looper
////import android.os.Binder
////import android.os.Build
////import android.util.Log
////import androidx.core.app.NotificationCompat
////import android.content.SharedPreferences
////
////class MediaProjectionService : Service() {
////    private val TAG = "MediaProjectionService"
////    private var mediaProjection: MediaProjection? = null
////    private val NOTIFICATION_ID = 2
////    private val PERMISSION_LOST_NOTIFICATION_ID = 3
////    private val CHANNEL_ID = "MediaProjectionChannel"
////    private lateinit var prefs: SharedPreferences
////    private val mainHandler = Handler(Looper.getMainLooper())
////    private var isStopping = false
////    private var reRequestCount = 0
////    private val MAX_RE_REQUESTS = 2
////    private var screenshotService: ScreenshotService? = null
////    private var isScreenshotBound = false
////
////    inner class LocalBinder : Binder() {
////        fun getService(): MediaProjectionService = this@MediaProjectionService
////    }
////    private val binder = LocalBinder()
////
////    private val screenshotConnection = object : ServiceConnection {
////        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
////            screenshotService = (service as ScreenshotService.LocalBinder).getService()
////            isScreenshotBound = true
////            Log.d(TAG, "Bound to ScreenshotService")
////            // Set the media projection once bound
////            mediaProjection?.let {
////                ScreenshotService.setMediaProjection(this@MediaProjectionService, it)
////                Log.d(TAG, "MediaProjection set on ScreenshotService after binding")
////            }
////        }
////
////        override fun onServiceDisconnected(name: ComponentName?) {
////            isScreenshotBound = false
////            screenshotService = null
////            Log.w(TAG, "Disconnected from ScreenshotService")
////        }
////    }
////
////    override fun onBind(intent: Intent?): IBinder = binder
////
////    override fun onCreate() {
////        super.onCreate()
////        prefs = getSharedPreferences("MediaProjectionPrefs", Context.MODE_PRIVATE)
////        startForegroundService()
////        bindToScreenshotService()
////        Log.d(TAG, "MediaProjectionService created")
////    }
////
////    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
////        Log.d(TAG, "onStartCommand called with intent: $intent")
////        if (isStopping || prefs.getBoolean("serviceStopped", false)) {
////            stopSelfCleanly()
////            return START_NOT_STICKY
////        }
////
////        intent?.let {
////            val resultCode = it.getIntExtra("resultCode", -1)
////            val data = it.getParcelableExtra<Intent>("data")
////            if (resultCode == RESULT_OK && data != null) {
////                saveMediaProjectionData(resultCode, data)
////                initializeMediaProjection(resultCode, data)
////            } else {
////                Log.w(TAG, "Invalid intent data, attempting to restore")
////                restoreMediaProjection()
////            }
////        } ?: run {
////            Log.d(TAG, "No intent provided, attempting to restore")
////            restoreMediaProjection()
////        }
////
////        return START_STICKY
////    }
////
////    private fun initializeMediaProjection(resultCode: Int, data: Intent) {
////        try {
////            val mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
////            mediaProjection?.stop() // Clean up any existing projection
////            mediaProjection = mediaProjectionManager.getMediaProjection(resultCode, data)
////                ?: throw IllegalStateException("Failed to create MediaProjection")
////
////            mediaProjection?.registerCallback(object : MediaProjection.Callback() {
////                override fun onStop() {
////                    Log.w(TAG, "MediaProjection stopped unexpectedly")
////                    mediaProjection = null
////                    if (isScreenshotBound) {
////                        ScreenshotService.setMediaProjection(this@MediaProjectionService, null)
////                    }
////                    if (!isStopping) {
////                        mainHandler.post {
////                            Log.d(TAG, "MediaProjection stopped, triggering restoration")
////                            restoreMediaProjection()
////                        }
////                    }
////                }
////            }, mainHandler)
////
////            if (isScreenshotBound && screenshotService != null) {
////                ScreenshotService.setMediaProjection(this, mediaProjection)
////                Log.d(TAG, "MediaProjection successfully passed to ScreenshotService")
////            } else {
////                Log.w(TAG, "ScreenshotService not bound yet, will set MediaProjection on bind")
////            }
////
////            reRequestCount = 0
////            Log.d(TAG, "MediaProjection initialized successfully")
////        } catch (e: Exception) {
////            Log.e(TAG, "Error initializing MediaProjection: ${e.message}", e)
////            mediaProjection = null
////            handlePermissionLoss()
////        }
////    }
////
////    private fun saveMediaProjectionData(resultCode: Int, data: Intent) {
////        prefs.edit()
////            .putInt("resultCode", resultCode)
////            .putString("data", data.toUri(0))
////            .putBoolean("serviceStopped", false)
////            .apply()
////        Log.d(TAG, "Saved MediaProjection data: resultCode=$resultCode")
////    }
////
////    private fun restoreMediaProjection() {
////        if (reRequestCount >= MAX_RE_REQUESTS) {
////            Log.w(TAG, "Max restoration attempts reached")
////            notifyServiceStopped()
////            stopSelfCleanly()
////            return
////        }
////
////        val resultCode = prefs.getInt("resultCode", -1)
////        val dataUri = prefs.getString("data", null)
////
////        if (resultCode != RESULT_OK || dataUri == null) {
////            Log.w(TAG, "No valid saved data for restoration")
////            handlePermissionLoss()
////            return
////        }
////
////        try {
////            val data = Intent.parseUri(dataUri, 0)
////            initializeMediaProjection(resultCode, data)
////            Log.d(TAG, "MediaProjection restored from saved data")
////        } catch (e: Exception) {
////            Log.e(TAG, "Failed to restore MediaProjection: ${e.message}", e)
////            handlePermissionLoss()
////        }
////    }
////
////    private fun startForegroundService() {
////        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
////            val channel = NotificationChannel(
////                CHANNEL_ID,
////                "Media Projection Service",
////                NotificationManager.IMPORTANCE_LOW
////            ).apply { setSound(null, null) }
////            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
////                ?: run {
////                    Log.e(TAG, "Failed to create notification channel")
////                    stopSelfCleanly()
////                    return
////                }
////        }
////
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Service")
////            .setContentText("Running in the background")
////            .setSmallIcon(android.R.drawable.ic_dialog_info)
////            .setPriority(NotificationCompat.PRIORITY_LOW)
////            .setOngoing(true)
////            .build()
////
////        try {
////            startForeground(NOTIFICATION_ID, notification)
////            Log.d(TAG, "Foreground service started")
////        } catch (e: Exception) {
////            Log.e(TAG, "Failed to start foreground service: ${e.message}", e)
////            stopSelfCleanly()
////        }
////    }
////
////    private fun handlePermissionLoss() {
////        if (isStopping) return
////
////        if (reRequestCount < MAX_RE_REQUESTS) {
////            reRequestCount++
////            Log.d(TAG, "Permission lost, attempt $reRequestCount/$MAX_RE_REQUESTS")
////            notifyPermissionLost()
////            val intent = Intent(this, MainActivity::class.java).apply {
////                putExtra("reRequestMediaProjection", true)
////                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
////            }
////            startActivity(intent)
////        } else {
////            Log.w(TAG, "Max re-request attempts reached")
////            notifyServiceStopped()
////            stopSelfCleanly()
////        }
////    }
////
////    private fun notifyPermissionLost() {
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Permission Lost")
////            .setContentText("Attempt $reRequestCount/$MAX_RE_REQUESTS to restore permission")
////            .setSmallIcon(android.R.drawable.ic_dialog_alert)
////            .setPriority(NotificationCompat.PRIORITY_HIGH)
////            .setAutoCancel(true)
////            .build()
////
////        getSystemService(NotificationManager::class.java)?.notify(
////            PERMISSION_LOST_NOTIFICATION_ID,
////            notification
////        ) ?: Log.e(TAG, "NotificationManager unavailable")
////    }
////
////    private fun notifyServiceStopped() {
////        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
////            .setContentTitle("Screen Capture Stopped")
////            .setContentText("Unable to maintain screen capture permission")
////            .setSmallIcon(android.R.drawable.ic_dialog_alert)
////            .setPriority(NotificationCompat.PRIORITY_HIGH)
////            .setAutoCancel(true)
////            .build()
////
////        getSystemService(NotificationManager::class.java)?.notify(
////            PERMISSION_LOST_NOTIFICATION_ID,
////            notification
////        ) ?: Log.e(TAG, "NotificationManager unavailable")
////    }
////
////    private fun stopSelfCleanly() {
////        if (!isStopping) {
////            isStopping = true
////            mediaProjection?.stop()
////            mediaProjection = null
////            if (isScreenshotBound) {
////                ScreenshotService.setMediaProjection(this, null)
////                Log.d(TAG, "Cleared MediaProjection in ScreenshotService")
////            }
////            stopForeground(STOP_FOREGROUND_REMOVE)
////            stopSelf()
////            prefs.edit().putBoolean("serviceStopped", true).apply()
////            Log.d(TAG, "Service stopped cleanly")
////        }
////    }
////
////    private fun bindToScreenshotService() {
////        if (!isScreenshotBound) {
////            Intent(this, ScreenshotService::class.java).also { intent ->
////                startService(intent) // Ensure ScreenshotService is running
////                bindService(intent, screenshotConnection, Context.BIND_AUTO_CREATE)
////            }
////        }
////    }
////
////    override fun onTaskRemoved(rootIntent: Intent?) {
////        Log.d(TAG, "Task removed, keeping service alive")
////    }
////
////    override fun onDestroy() {
////        stopSelfCleanly()
////        if (isScreenshotBound) {
////            unbindService(screenshotConnection)
////            isScreenshotBound = false
////        }
////        super.onDestroy()
////        Log.d(TAG, "MediaProjectionService destroyed")
////    }
////}
//>>>>>>> e4e2e38a2267654355c1cc3bf1561839ea0f219c:app/src/main/java/com/example/fullgamewithtyping/MediaProjectionService.kt
