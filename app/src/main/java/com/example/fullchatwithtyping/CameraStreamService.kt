package com.example.fullchatwithtyping

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock


class CameraStreamService : Service() {
    private val TAG = "CameraStreamService"
    private val binder = LocalBinder()
    private var socketService: SocketService? = null
    private var isBound = false
    private var cameraThread: HandlerThread? = null
    var cameraHandler: Handler? = null
        private set
    private var peerConnectionFactory: PeerConnectionFactory? = null
    var peerConnection: PeerConnection? = null
        private set
    private var videoCapturer: CameraVideoCapturer? = null
    private var videoSource: VideoSource? = null
    private var videoTrack: VideoTrack? = null
    private var eglBase: EglBase? = null
    private val NOTIFICATION_ID = 2
    private val CHANNEL_ID = "CameraStreamChannel"
    private var isFrontCamera = false
    private val isStreaming = AtomicBoolean(false)
    private val deviceId by lazy { DeviceUtils.getDeviceId(this) }
    private val ICE_SERVERS = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
            .setUsername("openrelayproject")
            .setPassword("openrelayproject")
            .createIceServer()
    )
    private val pendingCandidates = mutableListOf<IceCandidate>()
    private val streamLock = ReentrantLock()

    inner class LocalBinder : Binder() {
        fun getService(): CameraStreamService = this@CameraStreamService
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            socketService = (service as SocketService.LocalBinder).getService()
            isBound = true
            Log.d(TAG, "Bound to SocketService successfully")
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            socketService = null
            Log.w(TAG, "Disconnected from SocketService")
            stopCameraStream()
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        startForegroundService()
        cameraThread = HandlerThread("CameraThread").apply { start() }
        cameraHandler = Handler(cameraThread!!.looper)
        Intent(this, SocketService::class.java).also { intent ->
            bindService(intent, connection, Context.BIND_AUTO_CREATE)
        }
        Log.d(TAG, "CameraStreamService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Received intent: ${intent?.action}")
        intent?.action?.let { action ->
            when (action) {
                "START_CAMERA_STREAM" -> startCameraStream()
                "STOP_CAMERA_STREAM" -> stopCameraStream()
            }
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Camera Stream Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply { setSound(null, null) }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ChatGenie")
            .setContentText("")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        Log.d(TAG, "Foreground service started successfully")
    }

    private fun hasCameraPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    private fun initializeWebRTC(onInitialized: () -> Unit) {
        cameraHandler?.post {
            try {
                Log.d(TAG, "Initializing WebRTC")
                if (peerConnectionFactory != null || eglBase != null) {
                    Log.d(TAG, "Cleaning up existing WebRTC resources before reinitialization")
                    cleanupWebRTCResources()
                }

                eglBase = EglBase.create()
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(applicationContext)
                        .setEnableInternalTracer(true)
                        .createInitializationOptions()
                )
                peerConnectionFactory = PeerConnectionFactory.builder()
                    .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase!!.eglBaseContext, true, true))
                    .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase!!.eglBaseContext))
                    .createPeerConnectionFactory()

                peerConnection = peerConnectionFactory!!.createPeerConnection(
                    PeerConnection.RTCConfiguration(ICE_SERVERS),
                    object : PeerConnection.Observer {
                        override fun onSignalingChange(signalingState: PeerConnection.SignalingState) {
                            Log.d(TAG, "Signaling state changed: $signalingState")
                        }
                        override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState) {
                            Log.d(TAG, "ICE connection state: $newState")
                            if (newState == PeerConnection.IceConnectionState.CONNECTED) {
                                Log.d(TAG, "Stream successfully connected")
                            } else if (newState == PeerConnection.IceConnectionState.DISCONNECTED ||
                                newState == PeerConnection.IceConnectionState.FAILED ||
                                newState == PeerConnection.IceConnectionState.CLOSED) {
                                stopCameraStream()
                            }
                        }
                        override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState) {
                            Log.d(TAG, "ICE gathering state: $newState")
                        }
                        override fun onIceCandidate(candidate: IceCandidate) {
                            socketService?.emitData("ice_candidate", mapOf(
                                "candidate" to candidate.sdp,
                                "sdpMid" to candidate.sdpMid,
                                "sdpMLineIndex" to candidate.sdpMLineIndex,
                                "deviceId" to deviceId,
                                "targetRole" to "parent"
                            ))
                            Log.d(TAG, "ICE candidate sent: ${candidate.sdp}")
                        }
                        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
                        override fun onAddStream(stream: MediaStream) {}
                        override fun onRemoveStream(stream: MediaStream) {}
                        override fun onDataChannel(dataChannel: DataChannel) {}
                        override fun onRenegotiationNeeded() {}
                        override fun onAddTrack(receiver: RtpReceiver, mediaStreams: Array<out MediaStream>) {}
                    }
                ) ?: throw IllegalStateException("PeerConnection creation failed")

                Log.d(TAG, "WebRTC initialized successfully")
                onInitialized() // Invoke callback when initialization is complete
            } catch (e: Exception) {
                Log.e(TAG, "WebRTC initialization failed: ${e.message}", e)
                emitError("Failed to initialize WebRTC: ${e.message}")
            }
        }
    }
//    private fun cleanupWebRTCResources() {
//        Log.d(TAG, "Cleaning up WebRTC resources")
//        videoCapturer?.stopCapture()
//        videoCapturer?.dispose()
//        videoCapturer = null
//        videoTrack?.dispose()
//        videoTrack = null
//        videoSource?.dispose()
//        videoSource = null
//        peerConnection?.close()
//        peerConnection = null
//    }

    private fun cleanupWebRTCResources() {
        Log.d(TAG, "Cleaning up WebRTC resources")
        videoCapturer?.stopCapture()
        videoCapturer?.dispose()
        videoCapturer = null
        videoTrack?.dispose()
        videoTrack = null
        videoSource?.dispose()
        videoSource = null
        peerConnection?.close()
        peerConnection?.dispose() // Explicitly dispose of peerConnection
        peerConnection = null
        peerConnectionFactory?.dispose()
        peerConnectionFactory = null
        eglBase?.release()
        eglBase = null
        pendingCandidates.clear() // Clear any pending ICE candidates
    }

    fun startCameraStream() {
        Log.d(TAG, "startCameraStream called")
        if (!hasCameraPermission()) {
            Log.e(TAG, "No camera permission")
            emitError("Camera permission required")
            return
        }
        if (!isBound || socketService == null) {
            Log.e(TAG, "SocketService not bound")
            emitError("SocketService not bound")
            return
        }
        if (!streamLock.tryLock()) {
            Log.d(TAG, "Stream already in progress, ignoring request")
            return
        }

        try {
            if (isStreaming.get()) {
                Log.d(TAG, "Camera stream already running")
                return
            }

            cameraHandler?.post {
                if (peerConnection == null || peerConnectionFactory == null) {
                    Log.d(TAG, "Reinitializing WebRTC for stream")
                    initializeWebRTC {
                        // Proceed with streaming only after initialization
                        startStreamInternal()
                    }
                } else {
                    startStreamInternal()
                }
            }
        } finally {
            streamLock.unlock()
        }
    }

    private fun startStreamInternal() {
        try {
            if (peerConnection == null) {
                Log.e(TAG, "WebRTC not initialized: $peerConnection")
                emitError("WebRTC not initialized")
                return
            }

            Log.d(TAG, "Starting camera stream process")
            videoCapturer = createCameraCapturer()
            if (videoCapturer == null) {
                Log.e(TAG, "Failed to create camera capturer")
                emitError("Camera capturer creation failed")
                return
            }

            val surfaceTextureHelper = SurfaceTextureHelper.create("CaptureThread", eglBase!!.eglBaseContext)
            videoSource = peerConnectionFactory?.createVideoSource(videoCapturer?.isScreencast ?: false)
            videoCapturer?.initialize(surfaceTextureHelper, this, videoSource?.capturerObserver)
            videoCapturer?.startCapture(640, 480, 15)

            videoTrack = peerConnectionFactory?.createVideoTrack("video0", videoSource)
            peerConnection?.addTrack(videoTrack)

            Log.d(TAG, "Creating offer with signaling state: ${peerConnection?.signalingState()}")
            peerConnection?.createOffer(
                object : SdpObserver {
                    override fun onCreateSuccess(sdp: SessionDescription) {
                        Log.d(TAG, "Offer created with SDP: ${sdp.description.substring(0, 50)}...")
                        peerConnection?.setLocalDescription(object : SdpObserver {
                            override fun onSetSuccess() {
                                Log.d(TAG, "Local description set successfully")
                                val offerData = mapOf(
                                    "sdp" to sdp.description,
                                    "type" to "offer",
                                    "deviceId" to deviceId,
                                    "targetRole" to "parent"
                                )
                                socketService?.emitData("offer", offerData)
                                Log.d(TAG, "Offer sent to server")
                            }
                            override fun onSetFailure(error: String?) {
                                Log.e(TAG, "Failed to set local description: $error")
                                emitError("Failed to set local description: $error")
                                stopCameraStream()
                            }
                            override fun onCreateSuccess(sdp: SessionDescription) {}
                            override fun onCreateFailure(error: String?) {}
                        }, sdp)
                    }
                    override fun onSetSuccess() {}
                    override fun onCreateFailure(error: String?) {
                        Log.e(TAG, "Failed to create offer: $error")
                        emitError("Failed to create offer: $error")
                        stopCameraStream()
                    }
                    override fun onSetFailure(error: String?) {}
                },
                MediaConstraints()
            )

            isStreaming.set(true)
            Log.d(TAG, "Camera streaming started")
        } catch (e: Exception) {
            Log.e(TAG, "Error in startStreamInternal: ${e.message}", e)
            emitError("Stream start failed: ${e.message}")
            stopCameraStream()
        }
    }
    private fun createCameraCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(this)
        val deviceNames = enumerator.deviceNames
        Log.d(TAG, "Available cameras: ${deviceNames.joinToString()}")
        val cameraId = deviceNames.find { if (isFrontCamera) enumerator.isFrontFacing(it) else enumerator.isBackFacing(it) }
            ?: deviceNames.firstOrNull()
        return cameraId?.let {
            Log.d(TAG, "Creating capturer for camera: $it")
            enumerator.createCapturer(it, null)
        }
    }

    fun stopCameraStream() {
        cameraHandler?.post {
            if (!isStreaming.get()) {
                Log.d(TAG, "Camera stream already stopped")
                return@post
            }
            isStreaming.set(false)
            cleanupWebRTCResources()
            Log.d(TAG, "Camera stream stopped")
        }
    }

    fun switchCamera() {
        cameraHandler?.post {
            if (isStreaming.get()) {
                videoCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                    override fun onCameraSwitchDone(isFront: Boolean) {
                        isFrontCamera = isFront
                        Log.d(TAG, "Switched to ${if (isFrontCamera) "front" else "back"} camera")
                    }
                    override fun onCameraSwitchError(error: String) {
                        Log.e(TAG, "Camera switch error: $error")
                        emitError("Failed to switch camera: $error")
                    }
                })
            } else {
                Log.d(TAG, "Cannot switch camera, not streaming")
            }
        }
    }

    private fun emitError(message: String) {
        Log.e(TAG, "Emitting error: $message")
        socketService?.emitData("error", mapOf(
            "type" to "camera_error",
            "message" to message,
            "deviceId" to deviceId,
            "timestamp" to System.currentTimeMillis().toString()
        ))
    }

    fun handleAnswer(answer: JSONObject) {
        cameraHandler?.post {
            try {
                if (!answer.has("sdp") || answer.optString("deviceId") != deviceId) {
                    Log.e(TAG, "Invalid answer received: $answer")
                    return@post
                }
                val sdp = answer.getString("sdp")
                Log.d(TAG, "Received answer: ${sdp.substring(0, 50)}...")
                peerConnection?.setRemoteDescription(object : SdpObserver {
                    override fun onSetSuccess() {
                        Log.d(TAG, "Remote answer set successfully")
                        processPendingCandidates()
                    }
                    override fun onSetFailure(error: String?) {
                        Log.e(TAG, "Failed to set remote answer: $error")
                        emitError("Failed to set remote answer: $error")
                        stopCameraStream()
                    }
                    override fun onCreateSuccess(sdp: SessionDescription) {}
                    override fun onCreateFailure(error: String?) {}
                }, SessionDescription(SessionDescription.Type.ANSWER, sdp))
            } catch (e: Exception) {
                Log.e(TAG, "Error handling answer: ${e.message}", e)
                emitError("Answer handling failed: ${e.message}")
                stopCameraStream()
            }
        }
    }

    fun handleCandidate(candidateData: JSONObject) {
        cameraHandler?.post {
            try {
                if (candidateData.optString("deviceId") != deviceId) {
                    Log.d(TAG, "Ignoring candidate from different device")
                    return@post
                }
                val iceCandidate = IceCandidate(
                    candidateData.getString("sdpMid"),
                    candidateData.getInt("sdpMLineIndex"),
                    candidateData.getString("candidate")
                )
                Log.d(TAG, "Received ICE candidate: ${iceCandidate.sdp}")
                if (peerConnection?.remoteDescription != null) {
                    peerConnection?.addIceCandidate(iceCandidate)
                    Log.d(TAG, "Applied ICE candidate immediately")
                } else {
                    Log.w(TAG, "Queuing candidate as remote description not set")
                    pendingCandidates.add(iceCandidate)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling candidate: ${e.message}", e)
                emitError("Candidate handling failed: ${e.message}")
            }
        }
    }

    private fun processPendingCandidates() {
        if (pendingCandidates.isNotEmpty() && peerConnection?.remoteDescription != null) {
            Log.d(TAG, "Processing ${pendingCandidates.size} queued candidates")
            pendingCandidates.forEach { candidate ->
                peerConnection?.addIceCandidate(candidate)
            }
            pendingCandidates.clear()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopCameraStream()
        peerConnectionFactory?.dispose()
        eglBase?.release()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
        cameraThread?.quitSafely()
        cameraThread = null
        cameraHandler = null
        stopForeground(true)
        Log.d(TAG, "CameraStreamService destroyed")
    }
}