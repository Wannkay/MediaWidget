package com.matviy.mediawidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.widget.RemoteViews

object WidgetUpdater {

    const val ACTION_PLAY_PAUSE = "com.matviy.mediawidget.PLAY_PAUSE"
    const val ACTION_NEXT = "com.matviy.mediawidget.NEXT"
    const val ACTION_PREV = "com.matviy.mediawidget.PREV"

    fun getController(context: Context): MediaController? {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val cn = ComponentName(context, MediaListener::class.java)
        return try {
            val list = manager.getActiveSessions(cn)
            list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: list.firstOrNull()
        } catch (e: SecurityException) {
            null
        }
    }

    fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidget::class.java))
        if (ids.isEmpty()) return
        manager.updateAppWidget(ids, build(context))
    }

    private fun format(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format("%02d:%02d", total / 60, total % 60)
    }

    private fun blur(src: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(src, 16, 16, true)
        return Bitmap.createScaledBitmap(small, 400, 400, true)
    }

    private fun action(context: Context, name: String, code: Int): PendingIntent {
        val intent = Intent(context, PlayerWidget::class.java).setAction(name)
        return PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun build(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_player)
        views.setOnClickPendingIntent(R.id.btn_play, action(context, ACTION_PLAY_PAUSE, 1))
        views.setOnClickPendingIntent(R.id.btn_next, action(context, ACTION_NEXT, 2))
        views.setOnClickPendingIntent(R.id.btn_prev, action(context, ACTION_PREV, 3))

        val c = getController(context)
        if (c == null) {
            views.setTextViewText(R.id.source, "")
            views.setTextViewText(R.id.title, "Ничего не играет")
            views.setTextViewText(R.id.artist, "")
            views.setTextViewText(R.id.time_now, "00:00")
            views.setTextViewText(R.id.time_total, "00:00")
            views.setProgressBar(R.id.progress, 100, 0, false)
            views.setImageViewBitmap(R.id.bg, null)
            views.setImageViewResource(R.id.btn_play, R.drawable.ic_play)
            return views
        }

        val md = c.metadata
        val state = c.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        var position = state?.position ?: 0L
        if (playing && state != null) {
            position += ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
        }
        if (duration > 0) position = position.coerceAtMost(duration)

        val appName = try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString()
        } catch (e: Exception) {
            ""
        }

        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        views.setTextViewText(R.id.source, appName)
        views.setTextViewText(R.id.title, md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "")
        views.setTextViewText(R.id.artist, md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "")
        views.setTextViewText(R.id.time_now, format(position))
        views.setTextViewText(R.id.time_total, format(duration))
        views.setProgressBar(R.id.progress, (duration / 1000).toInt().coerceAtLeast(1), (position / 1000).toInt(), false)
        views.setImageViewBitmap(R.id.bg, art?.let { blur(it) })
        views.setImageViewResource(R.id.btn_play, if (playing) R.drawable.ic_pause else R.drawable.ic_play)

        val launch = context.packageManager.getLaunchIntentForPackage(c.packageName)
        if (launch != null) {
            val open = PendingIntent.getActivity(context, 4, launch, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.title, open)
            views.setOnClickPendingIntent(R.id.artist, open)
        }
        return views
    }
}package com.matviy.mediawidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.widget.RemoteViews

object WidgetUpdater {

    const val ACTION_PLAY_PAUSE = "com.matviy.mediawidget.PLAY_PAUSE"
    const val ACTION_NEXT = "com.matviy.mediawidget.NEXT"
    const val ACTION_PREV = "com.matviy.mediawidget.PREV"

    fun getController(context: Context): MediaController? {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val cn = ComponentName(context, MediaListener::class.java)
        return try {
            val list = manager.getActiveSessions(cn)
            list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: list.firstOrNull()
        } catch (e: SecurityException) {
            null
        }
    }

    fun update(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, PlayerWidget::class.java))
        if (ids.isEmpty()) return
        manager.updateAppWidget(ids, build(context))
    }

    private fun format(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return String.format("%02d:%02d", total / 60, total % 60)
    }

    private fun blur(src: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(src, 16, 16, true)
        return Bitmap.createScaledBitmap(small, 400, 400, true)
    }

    private fun action(context: Context, name: String, code: Int): PendingIntent {
        val intent = Intent(context, PlayerWidget::class.java).setAction(name)
        return PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun build(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_player)
        views.setOnClickPendingIntent(R.id.btn_play, action(context, ACTION_PLAY_PAUSE, 1))
        views.setOnClickPendingIntent(R.id.btn_next, action(context, ACTION_NEXT, 2))
        views.setOnClickPendingIntent(R.id.btn_prev, action(context, ACTION_PREV, 3))

        val c = getController(context)
        if (c == null) {
            views.setTextViewText(R.id.source, "")
            views.setTextViewText(R.id.title, "Ничего не играет")
            views.setTextViewText(R.id.artist, "")
            views.setTextViewText(R.id.time_now, "00:00")
            views.setTextViewText(R.id.time_total, "00:00")
            views.setProgressBar(R.id.progress, 100, 0, false)
            views.setImageViewBitmap(R.id.bg, null)
            views.setImageViewResource(R.id.btn_play, R.drawable.ic_play)
            return views
        }

        val md = c.metadata
        val state = c.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        var position = state?.position ?: 0L
        if (playing && state != null) {
            position += ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
        }
        if (duration > 0) position = position.coerceAtMost(duration)

        val appName = try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(c.packageName, 0)).toString()
        } catch (e: Exception) {
            ""
        }

        val art = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        views.setTextViewText(R.id.source, appName)
        views.setTextViewText(R.id.title, md?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "")
        views.setTextViewText(R.id.artist, md?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "")
        views.setTextViewText(R.id.time_now, format(position))
        views.setTextViewText(R.id.time_total, format(duration))
        views.setProgressBar(R.id.progress, (duration / 1000).toInt().coerceAtLeast(1), (position / 1000).toInt(), false)
        views.setImageViewBitmap(R.id.bg, art?.let { blur(it) })
        views.setImageViewResource(R.id.btn_play, if (playing) R.drawable.ic_pause else R.drawable.ic_play)

        val launch = context.packageManager.getLaunchIntentForPackage(c.packageName)
        if (launch != null) {
            val open = PendingIntent.getActivity(context, 4, launch, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.title, open)
            views.setOnClickPendingIntent(R.id.artist, open)
        }
        return views
    }
}
