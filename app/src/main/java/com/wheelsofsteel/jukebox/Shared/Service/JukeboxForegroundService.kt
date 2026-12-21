package com.wheelsofsteel.jukebox.Shared.Service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import com.wheelsofsteel.jukebox.JukeboxApp
import com.wheelsofsteel.jukebox.R

/**
 * Runs [JukeboxServer] for as long as a session is active. It is a foreground service so the
 * server survives screen lock; [JukeboxApp] starts it when a session starts and stops it when it ends.
 */
class JukeboxForegroundService : Service() {
    private var server: JukeboxServer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (server == null) {
            val app = application as JukeboxApp
            server = JukeboxServer(
                app.sessionManager,
                openAsset = { runCatching { assets.open(it) }.getOrNull() },
                musicSources = app.musicSources,
                queue = app.queueManager,
                library = app.localMusicSource,
                youtube = app.youTubeLinks,
                settings = app.hostSettings,
                playback = app.playbackManager,
            )
            // A taken port is the likely failure; log and stop rather than crash the host app.
            runCatching { server?.start() }.onFailure {
                Log.e(TAG, "Could not start the web server", it)
                server = null
                stopSelf()
            }
        }
        return START_NOT_STICKY // the session lives in memory, so there is nothing to resume after a kill
    }

    override fun onDestroy() {
        server?.stop()
        server = null
    }

    /** Builds the ongoing notification, creating its channel on first use. */
    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW),
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play) // placeholder until the app icon exists
            .setContentTitle(getString(R.string.notification_title))
            .setOngoing(true)
            .build()
    }

    private companion object {
        const val TAG = "JukeboxService"
        const val CHANNEL_ID = "jukebox_server"
        const val NOTIFICATION_ID = 1
    }
}
