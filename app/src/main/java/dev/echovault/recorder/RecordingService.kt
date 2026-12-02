package dev.echovault.recorder

import android.app.*
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.io.File

class RecordingService : Service() {
    private var recorder: MediaRecorder? = null
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }
    private fun startRecording() {
        if (recorder != null) return
        val channel = "echovault_recording"
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(channel, "Recording", NotificationManager.IMPORTANCE_LOW))
        val stop = Intent(this, RecordingService::class.java).setAction(ACTION_STOP)
        val pending = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("EchoVault is recording")
            .setContentText("Tap Stop when you are finished")
            .setOngoing(true).addAction(android.R.drawable.ic_media_pause, "Stop", pending).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(7, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(7, notification)
        try {
            val dir = File(getExternalFilesDir(null), "Recordings").apply { mkdirs() }
            val out = File(dir, "EchoVault_${System.currentTimeMillis()}.m4a")
            recorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
            recorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(48000)
                setAudioEncodingBitRate(192000)
                setOutputFile(out.absolutePath)
                prepare(); start()
            }
            isRecording = true
        } catch (_: Exception) { stopRecording() }
    }
    private fun stopRecording() {
        runCatching { recorder?.stop() }
        recorder?.release(); recorder = null; isRecording = false
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }
    override fun onDestroy() { if (recorder != null) stopRecording(); super.onDestroy() }
    companion object {
        const val ACTION_START = "dev.echovault.START"
        const val ACTION_STOP = "dev.echovault.STOP"
        @Volatile var isRecording = false
    }
}
