package com.ibheemtech.veilbrowser

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var browser: WebView
    private lateinit var address: EditText
    private var darkMode = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        configureBrowser()
        if (savedInstanceState == null) browser.loadUrl("https://duckduckgo.com")
        else browser.restoreState(savedInstanceState)
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 18))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 8)
        }
        address = EditText(this).apply {
            hint = "Search privately or enter address"
            setSingleLine(true)
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            setBackgroundColor(Color.rgb(45, 45, 45))
            imeOptions = EditorInfo.IME_ACTION_GO
            setPadding(12, 4, 12, 4)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO) {
                    navigate(address.text.toString())
                    true
                } else false
            }
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 48, 1f))
        bar.addView(makeButton("Go") { navigate(address.text.toString()) })
        root.addView(bar)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(makeButton("Back") { if (browser.canGoBack()) browser.goBack() })
        controls.addView(makeButton("Forward") { if (browser.canGoForward()) browser.goForward() })
        controls.addView(makeButton("Reload") { browser.reload() })
        controls.addView(makeButton("Home") { browser.loadUrl("https://duckduckgo.com") })
        controls.addView(makeButton("Theme") { toggleTheme(root) })
        controls.addView(makeButton("Clear") { clearSession() })
        root.addView(controls)

        browser = WebView(this)
        root.addView(browser, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        applyTheme(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 11f
            isAllCaps = false
            setOnClickListener { action() }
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
        }
        browser.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url ?: return false
                return url.scheme != "https"
            }
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                address.setText(url ?: "")
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                address.setText(url ?: "")
            }
        }
        browser.webChromeClient = WebChromeClient()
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

    private fun toggleTheme(root: LinearLayout) {
        darkMode = !darkMode
        applyTheme(root)
    }

    private fun applyTheme(root: LinearLayout) {
        val background = if (darkMode) Color.rgb(18, 18, 18) else Color.WHITE
        root.setBackgroundColor(background)
        address.setTextColor(if (darkMode) Color.WHITE else Color.BLACK)
        address.setHintTextColor(if (darkMode) Color.LTGRAY else Color.DKGRAY)
        address.setBackgroundColor(if (darkMode) Color.rgb(45, 45, 45) else Color.rgb(240, 240, 240))
    }

    private fun clearSession() {
        browser.clearHistory()
        browser.clearCache(true)
        CookieManager.getInstance().removeAllCookies {
            CookieManager.getInstance().flush()
            Toast.makeText(this, "Browsing data cleared", Toast.LENGTH_SHORT).show()
        }
        browser.loadUrl("https://duckduckgo.com")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        browser.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    override fun onBackPressed() {
        if (::browser.isInitialized && browser.canGoBack()) browser.goBack()
        else super.onBackPressed()
    }

    override fun onDestroy() {
        if (::browser.isInitialized) browser.destroy()
        super.onDestroy()
    }
}
