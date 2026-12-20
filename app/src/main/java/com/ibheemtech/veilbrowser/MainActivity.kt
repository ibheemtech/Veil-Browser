package com.ibheemtech.veilbrowser

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var browser: WebView
    private lateinit var address: EditText
    private lateinit var progress: ProgressBar
    private lateinit var pageArea: LinearLayout
    private lateinit var navHome: TextView
    private lateinit var navTabs: TextView
    private lateinit var navPrivacy: TextView
    private lateinit var navSettings: TextView
    private var darkMode = true
    private var accent = Color.rgb(67, 142, 255)
    private val tabs = mutableListOf<WebView>()
    private var activeTabIndex = 0
    private val prefs by lazy { getSharedPreferences("veil_preferences", MODE_PRIVATE) }

    private val background get() = if (darkMode) Color.rgb(12, 17, 27) else Color.rgb(246, 248, 252)
    private val surface get() = if (darkMode) Color.rgb(24, 32, 46) else Color.WHITE
    private val textMain get() = if (darkMode) Color.rgb(240, 244, 250) else Color.rgb(25, 34, 48)
    private val textMuted get() = if (darkMode) Color.rgb(151, 164, 183) else Color.rgb(105, 119, 139)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        darkMode = prefs.getBoolean("dark_mode", true)
        accent = prefs.getInt("accent", Color.rgb(67, 142, 255))
        buildInterface()
        configureBrowser()
        tabs.add(browser)
        if (savedInstanceState == null) browser.loadUrl("https://duckduckgo.com")
        else browser.restoreState(savedInstanceState)
    }

    private fun buildInterface() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(4), 0, dp(14))
        }
        val logo = TextView(this).apply {
            text = "V"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = rounded(accent, 16)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(44), dp(44)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }
        brand.addView(label("VEIL", 18f, textMain, true))
        brand.addView(label("PRIVATE BROWSING", 9f, textMuted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("●  PRIVATE", 10f, accent, true))
        root.addView(header)

        val addressShell = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
            background = rounded(surface, 20)
            setPadding(dp(12), 0, dp(8), 0)
        }
        addressShell.addView(label("⌕", 24f, textMuted, true))
        address = EditText(this).apply {
            hint = "Search or enter website"
            setSingleLine(true)
            textSize = 14f
            setTextColor(textMain)
            setHintTextColor(textMuted)
            setBackgroundColor(Color.TRANSPARENT)
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(dp(10), 0, dp(6), 0)
            setSelectAllOnFocus(false)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO) { navigate(text.toString()); true } else false
            }
        }
        addressShell.addView(address, LinearLayout.LayoutParams(0, dp(52), 1f))
        val go = label("GO", 11f, accent, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(10), dp(10), dp(10))
            setOnClickListener { navigate(address.text.toString()) }
        }
        addressShell.addView(go)
        root.addView(addressShell)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(surface)
        }
        root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))

        pageArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(pageArea, LinearLayout.LayoutParams(-1, 0, 1f))
        browser = WebView(this)
        pageArea.addView(browser, LinearLayout.LayoutParams(-1, -1))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(surface, 22)
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }
        navHome = navItem("⌂", "Home") { browser.loadUrl("https://duckduckgo.com") }
        navTabs = navItem("▢", "Tabs") { showTabs() }
        navPrivacy = navItem("◈", "Privacy") { showPrivacy() }
        navSettings = navItem("⚙", "Settings") { showSettings() }
        listOf(navHome, navTabs, navPrivacy, navSettings).forEach {
            bottom.addView(it, LinearLayout.LayoutParams(0, dp(54), 1f))
        }
        root.addView(bottom, LinearLayout.LayoutParams(-1, dp(70)))
        setContentView(root)
        applyTheme()
    }

    private fun configureBrowser() {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(browser, false)
        browser.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            safeBrowsingEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                forceDark = if (darkMode) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
                forceDarkStrategy = WebSettings.FORCE_DARK_STRATEGY_USER_AGENT_DARKENING_ONLY
            }
        }
        browser.setBackgroundColor(if (darkMode) Color.rgb(18, 23, 32) else Color.WHITE)
        browser.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                return uri.scheme != "https"
            }
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                address.setText(url ?: "")
                progress.visibility = View.VISIBLE
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url ?: "")
                progress.visibility = View.GONE
                applyWebPageTheme()
            }
        }
        browser.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress >= 100) View.GONE else View.VISIBLE
            }
        }
    }

    private fun navigate(input: String) {
        val value = input.trim()
        if (value.isEmpty()) return
        val url = when {
            value.startsWith("https://") -> value
            value.startsWith("http://") -> "https://" + value.removePrefix("http://")
            value.contains(" ") || !value.contains(".") ->
                "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(value, "UTF-8")
            else -> "https://$value"
        }
        browser.loadUrl(url)
    }

    private fun navItem(symbol: String, caption: String, action: () -> Unit): TextView =
        TextView(this).apply {
            text = "$symbol\n$caption"
            textSize = 11f
            gravity = Gravity.CENTER
            setLineSpacing(dp(3).toFloat(), 1f)
            setOnClickListener { action() }
        }

    private fun showTabs() {
        if (tabs.isEmpty()) createNewTab()
        val labels = tabs.mapIndexed { index, tab ->
            val title = tab.title?.takeIf { it.isNotBlank() } ?: tab.url ?: "New tab"
            (if (index == activeTabIndex) "✓ " else "") + title.take(42)
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Open tabs (${tabs.size})")
            .setItems(labels) { _, which -> switchToTab(which) }
            .setPositiveButton("New tab") { _, _ -> createNewTab() }
            .setNeutralButton("Close current tab") { _, _ -> closeCurrentTab() }
            .setNegativeButton("Done", null)
            .show()
    }

    private fun createNewTab() {
        val newBrowser = WebView(this)
        browser = newBrowser
        configureBrowser()
        tabs.add(newBrowser)
        activeTabIndex = tabs.lastIndex
        pageArea.removeAllViews()
        pageArea.addView(browser, LinearLayout.LayoutParams(-1, -1))
        browser.loadUrl("https://duckduckgo.com")
    }

    private fun switchToTab(index: Int) {
        if (index !in tabs.indices) return
        activeTabIndex = index
        browser = tabs[index]
        pageArea.removeAllViews()
        pageArea.addView(browser, LinearLayout.LayoutParams(-1, -1))
        address.setText(browser.url ?: "")
    }

    private fun closeCurrentTab() {
        if (tabs.isEmpty()) return
        val closing = tabs.removeAt(activeTabIndex)
        pageArea.removeView(closing)
        closing.stopLoading()
        closing.loadUrl("about:blank")
        closing.destroy()
        if (tabs.isEmpty()) { createNewTab(); return }
        activeTabIndex = (activeTabIndex - 1).coerceAtLeast(0).coerceAtMost(tabs.lastIndex)
        switchToTab(activeTabIndex)
    }

    private fun showPrivacy() {
        AlertDialog.Builder(this)
            .setTitle("Privacy centre")
            .setMessage("Third-party cookies are blocked. File and content access are disabled. Mixed insecure content is blocked. Clear browsing data to remove local history, cache and cookies.")
            .setPositiveButton("Clear browsing data") { _, _ -> clearSession() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showSettings() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(4))
        }
        panel.addView(label("Appearance", 14f, textMain, true))
        panel.addView(label("Choose your preferred browser theme.", 12f, textMuted, false))
        val themeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val dark = actionChip("Dark") { setTheme(true) }
        val light = actionChip("Light") { setTheme(false) }
        themeRow.addView(dark, LinearLayout.LayoutParams(0, dp(46), 1f))
        themeRow.addView(light, LinearLayout.LayoutParams(0, dp(46), 1f))
        panel.addView(themeRow)
        panel.addView(label("Accent colour", 14f, textMain, true).apply { setPadding(0, dp(18), 0, dp(4)) })
        panel.addView(label("Enter any HEX colour to personalise the interface.", 12f, textMuted, false))
        val colourInput = EditText(this).apply {
            setSingleLine(true)
            hint = "#438EFF"
            setText(String.format("#%06X", 0xFFFFFF and accent))
            setTextColor(textMain)
        }
        panel.addView(colourInput)
        val presets = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        val colours = listOf("#438EFF", "#16B8A6", "#8B6CFF", "#E59A43", "#E65B79")
        colours.forEach { hex ->
            val swatch = TextView(this).apply {
                text = "●"
                textSize = 25f
                gravity = Gravity.CENTER
                setTextColor(Color.parseColor(hex))
                setOnClickListener { colourInput.setText(hex) }
            }
            presets.addView(swatch, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        panel.addView(presets)
        AlertDialog.Builder(this)
            .setTitle("Personalise Veil")
            .setView(panel)
            .setPositiveButton("Save") { _, _ ->
                val raw = colourInput.text.toString().trim()
                try {
                    accent = Color.parseColor(raw)
                    prefs.edit().putInt("accent", accent).apply()
                    applyTheme()
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(this, "Enter a valid HEX colour, e.g. #438EFF", Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun actionChip(title: String, action: () -> Unit) = label(title, 13f, accent, true).apply {
        gravity = Gravity.CENTER
        background = rounded(surface, 14)
        setOnClickListener { action() }
    }

    private fun setTheme(dark: Boolean) {
        darkMode = dark
        prefs.edit().putBoolean("dark_mode", dark).apply()
        applyTheme()
    }

    private fun applyTheme() {
        root.setBackgroundColor(background)
        address.setTextColor(textMain)
        address.setHintTextColor(textMuted)
        address.setBackgroundColor(Color.TRANSPARENT)
        progress.progressTintList = android.content.res.ColorStateList.valueOf(accent)
        listOf(navHome, navTabs, navPrivacy, navSettings).forEach { it.setTextColor(textMuted) }
        if (::browser.isInitialized) {
            tabs.forEach { tab ->
                tab.setBackgroundColor(if (darkMode) Color.rgb(18, 23, 32) else Color.WHITE)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    tab.settings.forceDark = if (darkMode) WebSettings.FORCE_DARK_ON else WebSettings.FORCE_DARK_OFF
                    tab.settings.forceDarkStrategy = WebSettings.FORCE_DARK_STRATEGY_USER_AGENT_DARKENING_ONLY
                }
                tab.reload()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun applyWebPageTheme() {
        if (!darkMode || android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) return
        val css = "(function(){var id='veil-browser-theme';var old=document.getElementById(id);if(old)old.remove();var s=document.createElement('style');s.id=id;s.textContent='html{color-scheme:dark!important;background:#121720!important}body{background-color:#121720!important;color:#e8edf5!important}';(document.head||document.documentElement).appendChild(s);})();"
        browser.evaluateJavascript(css, null)
    }

    private fun clearSession() {
        browser.clearHistory()
        browser.clearCache(true)
        CookieManager.getInstance().removeAllCookies {
            CookieManager.getInstance().flush()
            runOnUiThread {
                Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                browser.loadUrl("https://duckduckgo.com")
            }
        }
    }

    private fun label(value: String, size: Float, colour: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(colour)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(colour: Int, radius: Int) = GradientDrawable().apply {
        setColor(colour)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onSaveInstanceState(outState: Bundle) {
        browser.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::browser.isInitialized && browser.canGoBack()) browser.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::browser.isInitialized) browser.destroy()
        super.onDestroy()
    }
}
