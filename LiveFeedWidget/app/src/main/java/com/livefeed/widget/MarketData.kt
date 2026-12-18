package com.livefeed.widget

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class QuoteItem(
    val price: Double,
    val changePct: Double
) {
    val isUp: Boolean get() = changePct >= 0.0
}

data class MarketSnapshot(
    val sensex: QuoteItem?,
    val nifty: QuoteItem?,
    val goldInr10g: QuoteItem?,
    val silverInr1kg: QuoteItem?,
    val usdInr: QuoteItem?,
    val updatedAt: String
)

object MarketDataFetcher {
    private const val TROY_OUNCE_GRAMS = 31.1034768

    private fun fetchYahooChart(symbol: String): QuoteItem? {
        val urlStr = "https://query1.finance.yahoo.com/v8/finance/chart/$symbol?interval=1d&range=2d"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 15; SM-S938B)")
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val meta = JSONObject(body)
                .getJSONObject("chart")
                .getJSONArray("result")
                .getJSONObject(0)
                .getJSONObject("meta")

            val price = meta.optDouble("regularMarketPrice", Double.NaN)
            val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", Double.NaN))
            if (price.isNaN()) return null

            val pct = if (!prevClose.isNaN() && prevClose != 0.0) {
                ((price - prevClose) / prevClose) * 100.0
            } else {
                0.0
            }
            QuoteItem(price = price, changePct = pct)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun fetchAll(): MarketSnapshot {
        val sensex = fetchYahooChart("%5EBSESN")
        val nifty = fetchYahooChart("%5ENSEI")
        val usdInr = fetchYahooChart("INR%3DX")
        val goldUsdOz = fetchYahooChart("GC%3DF")
        val silverUsdOz = fetchYahooChart("SI%3DF")

        val fx = usdInr?.price ?: 85.0

        // Convert COMEX USD/troy oz spot futures to INR per 10g (Gold) and INR per 1kg (Silver)
        val goldInr10g = goldUsdOz?.let {
            val inr10g = (it.price / TROY_OUNCE_GRAMS) * 10.0 * fx
            QuoteItem(price = inr10g, changePct = it.changePct)
        }

        val silverInr1kg = silverUsdOz?.let {
            val inr1kg = (it.price / TROY_OUNCE_GRAMS) * 1000.0 * fx
            QuoteItem(price = inr1kg, changePct = it.changePct)
        }

        val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        return MarketSnapshot(
            sensex = sensex,
            nifty = nifty,
            goldInr10g = goldInr10g,
            silverInr1kg = silverInr1kg,
            usdInr = usdInr,
            updatedAt = timeStr
        )
    }

    fun formatIndex(item: QuoteItem?): String {
        if (item == null) return "--"
        return DecimalFormat("#,##0.00").format(item.price)
    }

    fun formatInr(item: QuoteItem?): String {
        if (item == null) return "--"
        return "₹" + DecimalFormat("#,##0").format(item.price)
    }

    fun formatFx(item: QuoteItem?): String {
        if (item == null) return "--"
        return "₹" + DecimalFormat("#0.00").format(item.price)
    }

    fun formatPct(item: QuoteItem?): String {
        if (item == null) return "--"
        val sign = if (item.changePct >= 0) "+" else ""
        return "$sign${DecimalFormat("0.00").format(item.changePct)}%"
    }
}
