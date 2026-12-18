package com.livefeed.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

class LiveFeedWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        LiveFeedWorker.schedulePeriodic(context)
        LiveFeedWorker.triggerImmediate(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        LiveFeedWorker.schedulePeriodic(context)
        for (widgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, widgetId)
        }
        LiveFeedWorker.triggerImmediate(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        renderWidget(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            LiveFeedWorker.triggerImmediate(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.livefeed.widget.ACTION_REFRESH"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LiveFeedWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val layoutId = when (MarketPrefs.getThemeMode(context)) {
                "light" -> R.layout.widget_live_feed_light
                "dark" -> R.layout.widget_live_feed_dark
                else -> R.layout.widget_live_feed
            }

            val views = RemoteViews(context.packageName, layoutId)
            val snapshot = MarketPrefs.loadSnapshot(context)

            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val showPct = minWidth >= 200

            views.setTextViewText(
                R.id.tv_updated,
                snapshot?.let { "Updated ${it.updatedAt}" } ?: "Tap ↻ to load"
            )

            bindRow(
                views,
                R.id.tv_sensex_val,
                R.id.tv_sensex_pct,
                MarketDataFetcher.formatIndex(snapshot?.sensex),
                snapshot?.sensex,
                showPct
            )
            bindRow(
                views,
                R.id.tv_nifty_val,
                R.id.tv_nifty_pct,
                MarketDataFetcher.formatIndex(snapshot?.nifty),
                snapshot?.nifty,
                showPct
            )
            bindRow(
                views,
                R.id.tv_gold_val,
                R.id.tv_gold_pct,
                MarketDataFetcher.formatInr(snapshot?.goldInr10g),
                snapshot?.goldInr10g,
                showPct
            )
            bindRow(
                views,
                R.id.tv_silver_val,
                R.id.tv_silver_pct,
                MarketDataFetcher.formatInr(snapshot?.silverInr1kg),
                snapshot?.silverInr1kg,
                showPct
            )
            bindRow(
                views,
                R.id.tv_usdinr_val,
                R.id.tv_usdinr_pct,
                MarketDataFetcher.formatFx(snapshot?.usdInr),
                snapshot?.usdInr,
                showPct
            )

            val refreshIntent = Intent(context, LiveFeedWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1001,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPendingIntent)

            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1002,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tv_title, openAppPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun bindRow(
            views: RemoteViews,
            valId: Int,
            pctId: Int,
            formattedValue: String,
            quote: QuoteItem?,
            showPct: Boolean
        ) {
            views.setTextViewText(valId, formattedValue)
            views.setViewVisibility(pctId, if (showPct) View.VISIBLE else View.GONE)
            views.setTextViewText(pctId, MarketDataFetcher.formatPct(quote))
            val color = when {
                quote == null -> Color.parseColor("#888888")
                quote.isUp -> Color.parseColor("#16A34A")
                else -> Color.parseColor("#DC2626")
            }
            views.setTextColor(pctId, color)
        }
    }
}
