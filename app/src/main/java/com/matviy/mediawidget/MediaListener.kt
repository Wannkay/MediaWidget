package com.matviy.mediawidget

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

class MediaListener : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var watched: List<MediaController> = emptyList()

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = restartTicker()
        override fun onMetadataChanged(metadata: MediaMetadata?) = restartTicker()
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list ->
            watch(list ?: emptyList())
        }

    private val ticker = object : Runnable {
        override fun run() {
            WidgetUpdater.update(applicationContext)
            val state = WidgetUpdater.getController(applicationContext)?.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING) {
                handler.postDelayed(this, 1000)
            }
        }
    }

    private fun restartTicker() {
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    private fun watch(list: List<MediaController>) {
        watched.forEach { it.unregisterCallback(callback) }
        watched = list
        list.forEach { it.registerCallback(callback) }
        restartTicker()
    }

    override fun onListenerConnected() {
        val m = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        manager = m
        val cn = ComponentName(this, MediaListener::class.java)
        m.addOnActiveSessionsChangedListener(sessionsListener, cn)
        watch(m.getActiveSessions(cn))
    }

    override fun onListenerDisconnected() {
        manager?.removeOnActiveSessionsChangedListener(sessionsListener)
        watched.forEach { it.unregisterCallback(callback) }
        watched = emptyList()
        handler.removeCallbacks(ticker)
    }
}
