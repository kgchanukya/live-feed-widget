package com.livefeed.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvPreview: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        applySavedAppTheme()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tv_status)
        tvPreview = findViewById(R.id.tv_preview)

        val radioGroup = findViewById<RadioGroup>(R.id.rg_theme)
        when (MarketPrefs.getThemeMode(this)) {
            "light" -> findViewById<RadioButton>(R.id.rb_light).isChecked = true
            "dark" -> findViewById<RadioButton>(R.id.rb_dark).isChecked = true
            else -> findViewById<RadioButton>(R.id.rb_system).isChecked = true
        }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rb_light -> "light"
                R.id.rb_dark -> "dark"
                else -> "system"
            }
            MarketPrefs.saveThemeMode(this, mode)
            applySavedAppTheme()
            LiveFeedWidgetProvider.updateAllWidgets(this)
        }

        findViewById<Button>(R.id.btn_refresh_now).setOnClickListener {
            refreshNow()
        }

        findViewById<Button>(R.id.btn_pin_widget).setOnClickListener {
            val manager = AppWidgetManager.getInstance(this)
            val provider = ComponentName(this, LiveFeedWidgetProvider::class.java)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(provider, null, null)
            } else {
                Toast.makeText(
                    this,
                    "Long-press your Home Screen -> Widgets -> Live Feed",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        LiveFeedWorker.schedulePeriodic(this)
        renderPreview(MarketPrefs.loadSnapshot(this))
        refreshNow()
    }

    private fun applySavedAppTheme() {
        val nightMode = when (MarketPrefs.getThemeMode(this)) {
            "light" -> AppCompatDelegate.MODE_NIGHT_NO
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun refreshNow() {
        tvStatus.text = "Fetching live feed..."
        lifecycleScope.launch {
            val snapshot = withContext(Dispatchers.IO) {
                MarketDataFetcher.fetchAll()
            }
            MarketPrefs.saveSnapshot(this@MainActivity, snapshot)
            LiveFeedWidgetProvider.updateAllWidgets(this@MainActivity)
            renderPreview(snapshot)
        }
    }

    private fun renderPreview(snapshot: MarketSnapshot?) {
        if (snapshot == null) {
            tvStatus.text = "Waiting for first sync..."
            tvPreview.text = "Tap Refresh Now to fetch live market prices."
            return
        }
        tvStatus.text = "Last updated: ${snapshot.updatedAt}"
        tvPreview.text = buildString {
            appendLine("SENSEX:  ${MarketDataFetcher.formatIndex(snapshot.sensex)}  (${MarketDataFetcher.formatPct(snapshot.sensex)})")
            appendLine("NIFTY 50: ${MarketDataFetcher.formatIndex(snapshot.nifty)}  (${MarketDataFetcher.formatPct(snapshot.nifty)})")
            appendLine("GOLD 10g: ${MarketDataFetcher.formatInr(snapshot.goldInr10g)}  (${MarketDataFetcher.formatPct(snapshot.goldInr10g)})")
            appendLine("SILVER 1kg: ${MarketDataFetcher.formatInr(snapshot.silverInr1kg)}  (${MarketDataFetcher.formatPct(snapshot.silverInr1kg)})")
            append("USD / INR: ${MarketDataFetcher.formatFx(snapshot.usdInr)}  (${MarketDataFetcher.formatPct(snapshot.usdInr)})")
        }
    }
}
