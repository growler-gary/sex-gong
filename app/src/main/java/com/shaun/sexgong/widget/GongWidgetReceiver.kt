package com.shaun.sexgong.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.shaun.sexgong.MainActivity
import com.shaun.sexgong.R
import com.shaun.sexgong.SexGongApp
import com.shaun.sexgong.data.GongResult
import kotlinx.coroutines.runBlocking

class GongWidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_gong)
            val intent = Intent(context, GongWidgetReceiver::class.java).apply {
                action = ACTION_GONG
            }
            val pi = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_button, pi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_GONG) return

        val app = context.applicationContext as? SexGongApp
        if (app != null) {
            runBlocking {
                val repo = app.repository
                val state = com.shaun.sexgong.data.AppDatabase.get(context).dao().getState()
                val targets = state?.lastTargetIdsCsv
                    ?.split(",")
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                val pos = state?.lastPositionId ?: "none"
                when (val result = repo.sendGong(targets, pos)) {
                    is GongResult.Success -> {
                        com.shaun.sexgong.GongPlayer.play(context)
                        val open = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_SHOW_CEREMONY, true)
                            putExtra(MainActivity.EXTRA_CEREMONY_FROM, "Widget")
                            putExtra(MainActivity.EXTRA_CEREMONY_POSITION, com.shaun.sexgong.Positions.byId(pos).label)
                        }
                        context.startActivity(open)
                    }
                    is GongResult.Cooldown -> {
                        val open = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        context.startActivity(open)
                    }
                    else -> {
                        val open = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        context.startActivity(open)
                    }
                }
            }
        } else {
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_WIDGET_GONG, true)
            }
            context.startActivity(open)
        }
    }

    companion object {
        const val ACTION_GONG = "com.shaun.sexgong.action.WIDGET_GONG"
    }
}
