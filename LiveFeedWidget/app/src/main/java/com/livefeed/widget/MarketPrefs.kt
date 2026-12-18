package com.livefeed.widget

import android.content.Context
import org.json.JSONObject

object MarketPrefs {
    private const val PREF_NAME = "live_feed_prefs"
    private const val KEY_SNAPSHOT = "snapshot_json"
    private const val KEY_THEME = "theme_mode" // "system", "light", "dark"

    fun saveThemeMode(context: Context, mode: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, mode)
            .apply()
    }

    fun getThemeMode(context: Context): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, "system") ?: "system"
    }

    fun saveSnapshot(context: Context, snapshot: MarketSnapshot) {
        val json = JSONObject().apply {
            put("updatedAt", snapshot.updatedAt)
            putQuote("sensex", snapshot.sensex)
            putQuote("nifty", snapshot.nifty)
            putQuote("gold", snapshot.goldInr10g)
            putQuote("silver", snapshot.silverInr1kg)
            putQuote("usdinr", snapshot.usdInr)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SNAPSHOT, json.toString())
            .apply()
    }

    fun loadSnapshot(context: Context): MarketSnapshot? {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SNAPSHOT, null) ?: return null
        return try {
            val json = JSONObject(raw)
            MarketSnapshot(
                sensex = json.optQuote("sensex"),
                nifty = json.optQuote("nifty"),
                goldInr10g = json.optQuote("gold"),
                silverInr1kg = json.optQuote("silver"),
                usdInr = json.optQuote("usdinr"),
                updatedAt = json.optString("updatedAt", "--")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun JSONObject.putQuote(key: String, item: QuoteItem?) {
        if (item == null) return
        put(key, JSONObject().apply {
            put("p", item.price)
            put("c", item.changePct)
        })
    }

    private fun JSONObject.optQuote(key: String): QuoteItem? {
        val obj = optJSONObject(key) ?: return null
        return QuoteItem(obj.optDouble("p", 0.0), obj.optDouble("c", 0.0))
    }
}
