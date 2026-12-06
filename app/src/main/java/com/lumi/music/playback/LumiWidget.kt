package com.lumi.music.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.lumi.music.MainActivity
import com.lumi.music.R
import com.lumi.music.domain.Track

/** Home-screen widget that drives the real media session. */
class LumiWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { id -> render(context, manager, id) }
    }

    companion object {
        const val ACTION_TOGGLE = "com.lumi.music.widget.TOGGLE"
        const val ACTION_NEXT = "com.lumi.music.widget.NEXT"
        const val ACTION_PREVIOUS = "com.lumi.music.widget.PREVIOUS"

        @Volatile private var title: String = "Lumi Music"
        @Volatile private var artist: String = "Listo para reproducir"
        @Volatile private var isPlaying: Boolean = false

        fun update(context: Context, track: Track?, playing: Boolean) {
            title = track?.title ?: "Lumi Music"
            artist = track?.artist ?: "Listo para reproducir"
            isPlaying = playing
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LumiWidget::class.java)
            manager.getAppWidgetIds(component).forEach { id -> render(context, manager, id) }
        }

        private fun render(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_lumi)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setImageViewResource(
                R.id.widget_toggle,
                if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            views.setOnClickPendingIntent(
                R.id.widget_toggle,
                PendingIntent.getService(
                    context, 1,
                    Intent(context, LumiPlaybackService::class.java).setAction(ACTION_TOGGLE), flags
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                PendingIntent.getService(
                    context, 2,
                    Intent(context, LumiPlaybackService::class.java).setAction(ACTION_NEXT), flags
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_previous,
                PendingIntent.getService(
                    context, 3,
                    Intent(context, LumiPlaybackService::class.java).setAction(ACTION_PREVIOUS), flags
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java), flags
                )
            )
            manager.updateAppWidget(widgetId, views)
        }
    }
}
