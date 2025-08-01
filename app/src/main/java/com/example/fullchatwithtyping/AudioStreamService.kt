package com.example.fullchatwithtyping

import android.Manifest
import android.app.*
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.*
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import org.webrtc.*
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock

class AudioStreamService : Service() {
    private val TAG = "AudioStreamService"
    private val binder = LocalBinder()
    private var socketService: SocketService? = null
    private var isBound = false
    private var audioThread: HandlerThread? = null
    var audioHandler: Handler? = null
        private set
    private var peerConnectionFactory: PeerConnectionFactory? = null
    var peerConnection: PeerConnection? = null
        private set
    private var audioSource: AudioSource? = null
    private var audioTrack: AudioTrack? = null
    private val NOTIFICATION_ID = 3
    private val CHANNEL_ID = "AudioStreamChannel"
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
        fun getService(): AudioStreamService = this@AudioStreamService
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            socketService = (service as SocketService.LocalBinder).getService()
            isBound = true
            Log.d(TAG, "Bound to SocketService successfully")
            initializeWebRTC {}
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            socketService = null
            Log.w(TAG, "Disconnected from SocketService")
            stopAudioStream()
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        startForegroundService()
        audioThread = HandlerThread("AudioThread").apply { start() }
        audioHandler = Handler(audioThread!!.looper)
        Intent(this, SocketService::class.java).also { intent ->
            bindService(intent, connection, Context.BIND_AUTO_CREATE)
        }
        Log.d(TAG, "AudioStreamService created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Received intent: ${intent?.action}")
        intent?.action?.let { action ->
            when (action) {
                "START_AUDIO_STREAM" -> startAudioStream()
                "STOP_AUDIO_STREAM" -> stopAudioStream()
            }
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Audio Stream Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply { setSound(null, null) }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ChatGenie")
            .setContentText("")
            .setSmallIcon(android.R.drawable.ic_media_ff)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        Log.d(TAG, "Foreground service started successfully")
    }

    private fun hasAudioPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }

    private fun initializeWebRTC(onInitialized: () -> Unit) {
        audioHandler?.post {
            try {
                Log.d(TAG, "Initializing WebRTC")
                if (peerConnectionFactory != null) {
                    Log.d(TAG, "Cleaning up existing WebRTC resources before reinitialization")
                    cleanupWebRTCResources()
                }

                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(applicationContext)
                        .setEnableInternalTracer(true)
                        .createInitializationOptions()
                )
                peerConnectionFactory = PeerConnectionFactory.builder()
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
                                stopAudioStream()
                            }
                        }

                        override fun onIceConnectionReceivingChange(receiving: Boolean) {
                            Log.d(TAG, "ICE connection receiving: $receiving")
                        }

                        override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState) {
                            Log.d(TAG, "ICE gathering state: $newState")
                        }

                        override fun onIceCandidate(candidate: IceCandidate) {
                            socketService?.emitData("mic_ice_candidate", mapOf(
                                "candidate" to candidate.sdp,
                                "sdpMid" to candidate.sdpMid,
                                "sdpMLineIndex" to candidate.sdpMLineIndex,
                                "deviceId" to deviceId,
                                "targetRole" to "parent"
                            ))
                            Log.d(TAG, "ICE candidate sent: ${candidate.sdp}")
                        }

                        override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>) {}
                        override fun onAddStream(stream: MediaStream) {
                            Log.d(TAG, "Stream added: ${stream.audioTracks.size} audio tracks")
                        }
                        override fun onRemoveStream(stream: MediaStream) {}
                        override fun onDataChannel(dataChannel: DataChannel) {}
                        override fun onRenegotiationNeeded() {}
                        override fun onAddTrack(receiver: RtpReceiver, mediaStreams: Array<out MediaStream>) {
                            Log.d(TAG, "Track added: ${receiver.track()?.kind()}")
                        }
                    }
                ) ?: throw IllegalStateException("PeerConnection creation failed")

                Log.d(TAG, "WebRTC initialized successfully")
                onInitialized()
            } catch (e: Exception) {
                Log.e(TAG, "WebRTC initialization failed: ${e.message}", e)
                emitError("Failed to initialize WebRTC: ${e.message}")
            }
        }
    }

    private fun cleanupWebRTCResources() {
        Log.d(TAG, "Cleaning up WebRTC resources")
        audioTrack?.dispose()
        audioTrack = null
        audioSource?.dispose()
        audioSource = null
        peerConnection?.close()
        peerConnection?.dispose()
        peerConnection = null
        peerConnectionFactory?.dispose()
        peerConnectionFactory = null
        pendingCandidates.clear()
    }

    fun startAudioStream() {
        Log.d(TAG, "startAudioStream called")
        if (!hasAudioPermission()) {
            Log.e(TAG, "No audio permission")
            emitError("Audio permission required")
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
                Log.d(TAG, "Audio stream already running")
                return
            }

            audioHandler?.post {
                if (peerConnection == null || peerConnectionFactory == null) {
                    Log.d(TAG, "Reinitializing WebRTC for stream")
                    initializeWebRTC {
                        startAudioStreamInternal()
                    }
                } else {
                    startAudioStreamInternal()
                }
            }
        } finally {
            streamLock.unlock()
        }
    }

    private fun startAudioStreamInternal() {
        try {
            if (peerConnection == null) {
                Log.e(TAG, "WebRTC not initialized: $peerConnection")
                emitError("WebRTC not initialized")
                return
            }

            Log.d(TAG, "Starting audio stream process")
            audioSource = peerConnectionFactory?.createAudioSource(createAudioConstraints())
            audioTrack = peerConnectionFactory?.createAudioTrack("audio0", audioSource)
            Log.d(TAG, "Audio track created: ${audioTrack?.id()}")

            val rtpSender = peerConnection?.addTrack(audioTrack)
            Log.d(TAG, "Audio track added to peer connection, sender: ${rtpSender?.id()}")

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
                                socketService?.emitData("mic_offer", offerData) // Use "mic_offer" for audio
                                Log.d(TAG, "Offer sent to server: $offerData")
                            }
                            override fun onSetFailure(error: String?) {
                                Log.e(TAG, "Failed to set local description: $error")
                                emitError("Failed to set local description: $error")
                                stopAudioStream()
                            }
                            override fun onCreateSuccess(sdp: SessionDescription) {}
                            override fun onCreateFailure(error: String?) {}
                        }, sdp)
                    }
                    override fun onSetSuccess() {}
                    override fun onCreateFailure(error: String?) {
                        Log.e(TAG, "Failed to create offer: $error")
                        emitError("Failed to create offer: $error")
                        stopAudioStream()
                    }
                    override fun onSetFailure(error: String?) {}
                },
                MediaConstraints()
            )

            isStreaming.set(true)
            Log.d(TAG, "Audio streaming started")
        } catch (e: Exception) {
            Log.e(TAG, "Error in startAudioStreamInternal: ${e.message}", e)
            emitError("Stream start failed: ${e.message}")
            stopAudioStream()
        }
    }

    private fun createAudioConstraints(): MediaConstraints {
        val audioConstraints = MediaConstraints()
        audioConstraints.mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
        audioConstraints.mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
        audioConstraints.mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
        audioConstraints.mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        return audioConstraints
    }

    fun stopAudioStream() {
        audioHandler?.post {
            if (!isStreaming.get()) {
                Log.d(TAG, "Audio stream already stopped")
                return@post
            }
            isStreaming.set(false)
            cleanupWebRTCResources()
            Log.d(TAG, "Audio stream stopped")
        }
    }

    private fun emitError(message: String) {
        Log.e(TAG, "Emitting error: $message")
        socketService?.emitData("error", mapOf(
            "type" to "audio_error",
            "message" to message,
            "timestamp" to System.currentTimeMillis().toString()
        ))
    }

    fun handleAnswer(answer: JSONObject) {
        audioHandler?.post {
            try {
                if (!answer.has("sdp")) {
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
                        stopAudioStream()
                    }
                    override fun onCreateSuccess(sdp: SessionDescription) {}
                    override fun onCreateFailure(error: String?) {}
                }, SessionDescription(SessionDescription.Type.ANSWER, sdp))
            } catch (e: Exception) {
                Log.e(TAG, "Error handling answer: ${e.message}", e)
                emitError("Answer handling failed: ${e.message}")
                stopAudioStream()
            }
        }
    }

    fun handleCandidate(candidateData: JSONObject) {
        audioHandler?.post {
            try {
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
        stopAudioStream()
        peerConnectionFactory?.dispose()
        if (isBound) {
            unbindService(connection)
            isBound = false
        }
        audioThread?.quitSafely()
        audioThread = null
        audioHandler = null
        stopForeground(true)
        Log.d(TAG, "AudioStreamService destroyed")
    }
}