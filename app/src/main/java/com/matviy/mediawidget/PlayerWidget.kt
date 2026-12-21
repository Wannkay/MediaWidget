package com.matviy.mediawidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState

class PlayerWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.update(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val controller = WidgetUpdater.getController(context) ?: return
        val controls = controller.transportControls
        when (intent.action) {
            WidgetUpdater.ACTION_PLAY_PAUSE -> {
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    controls.pause()
                } else {
                    controls.play()
                }
            }
            WidgetUpdater.ACTION_NEXT -> controls.skipToNext()
            WidgetUpdater.ACTION_PREV -> controls.skipToPrevious()
        }
    }
}
