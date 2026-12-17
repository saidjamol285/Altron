package uz.altron.wake

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder

interface WakeWordEngine {
    fun start(onWake: () -> Unit)
    fun stop()
}

/** Architecture only: abstract, not declared in any manifest, never started. */
abstract class WakeWordService : Service() {
    private var engine: WakeWordEngine? = null
    abstract fun createEngine(): WakeWordEngine
    abstract fun onWake()
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("wake", "ALTRON", NotificationManager.IMPORTANCE_LOW))
        val note = Notification.Builder(this, "wake").setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("ALTRON tinglayapti").build()
        startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (engine == null) engine = createEngine().also { it.start { onWake() } }
        return START_NOT_STICKY
    }

    override fun onDestroy() { engine?.stop(); super.onDestroy() }
}
