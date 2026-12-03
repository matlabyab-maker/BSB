package com.bsb

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.app.DownloadManager
import android.os.Environment
import android.widget.*
import android.text.InputType
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import org.json.JSONTokener

class MainActivity : Activity() {
    private data class Engine(val name: String, val region: String, val url: String)
    private val engines = listOf(
        Engine("Baidu", "East Asia · China", "https://www.baidu.com/s?wd="),
        Engine("360 Search", "East Asia · China", "https://www.so.com/s?q="),
        Engine("Sogou", "East Asia · China", "https://www.sogou.com/web?query="),
        Engine("Shenma", "East Asia · China", "https://m.sm.cn/s?q="),
        Engine("Naver", "East Asia · South Korea", "https://search.naver.com/search.naver?query="),
        Engine("Daum", "East Asia · South Korea", "https://search.daum.net/search?q="),
        Engine("Yahoo Japan", "East Asia · Japan", "https://search.yahoo.co.jp/search?p="),
        Engine("Goo", "East Asia · Japan", "https://search.goo.ne.jp/web.jsp?MT="),
        Engine("Yahoo Taiwan", "East Asia · Taiwan", "https://tw.search.yahoo.com/search?p="),
        Engine("Google", "America · USA", "https://www.google.com/search?q="),
        Engine("Bing", "America · USA", "https://www.bing.com/search?q="),
        Engine("DuckDuckGo", "America · USA", "https://duckduckgo.com/?q="),
        Engine("Brave Search", "America · USA", "https://search.brave.com/search?q="),
        Engine("Yahoo", "America · USA", "https://search.yahoo.com/search?p="),
        Engine("Yandex English", "Europe · Russia", "https://yandex.com/search/?text="),
        Engine("Qwant", "Europe · France", "https://www.qwant.com/?q="),
        Engine("Ecosia", "Europe · Germany", "https://www.ecosia.org/search?q="),
        Engine("Mojeek", "Europe · UK", "https://www.mojeek.com/search?q="),
        Engine("Seznam", "Europe · Czechia", "https://search.seznam.cz/?q="),
        Engine("Swisscows", "Europe · Switzerland", "https://swisscows.com/en/web?query="),
        Engine("Google Australia", "Australia", "https://www.google.com.au/search?q="),
        Engine("Bing Australia", "Australia", "https://www.bing.com/?cc=au&q="),
        Engine("Yahoo Australia", "Australia", "https://au.search.yahoo.com/search?p="),
        Engine("Gerdoo", "Iran", "https://gerdoo.me/search?q="),
        Engine("Zarebin", "Iran", "https://zarebin.ir/search?q="),
        Engine("Shadbin", "Iran", "https://shadbin.ir/search?q=")
    )

    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var engineSpinner: Spinner
    private lateinit var tabsBar: LinearLayout
    private lateinit var root: LinearLayout
    private lateinit var toolbar1: LinearLayout
    private lateinit var toolbar2: LinearLayout
    private val pages = mutableListOf<WebView>()
    private val pageTitles = mutableListOf<String>()
    private var activeTab = 0
    private var selectedEngine = 10
    private var textScale = 100
    private var pageEditable = false
    private var desktopMode = false
    private var fullscreen = false
    private var imagesEnabled = true
    private var jsEnabled = true
    private var savedUa: String? = null
    private var pageZoom = 100
    private var uploadCallback: ValueCallback<Array<Uri>>? = null

    private val bg = Color.rgb(13, 24, 43)
    private val panel = Color.rgb(23, 42, 68)
    private val accent = Color.rgb(0, 183, 220)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        buildUi()
        val lastTabs = getPreferences(MODE_PRIVATE).getString("last_tabs", null)
        val restored = lastTabs?.split("\\n")?.filter { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
        if (restored.isNotEmpty()) {
            restored.forEach { addTab(it) }
            switchTab(0)
        } else {
            addTab("https://www.google.com")
        }
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(5, 4, 5, 4)
        }
        val topNav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        topNav.addView(makeButton("Back", 54) { if (web.canGoBack()) web.goBack() })
        topNav.addView(makeButton("Forward", 72) { if (web.canGoForward()) web.goForward() })
        val spacer = View(this)
        topNav.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
        topNav.addView(makeButton("+ Tab", 62) { addTab("https://www.google.com") })
        root.addView(topNav, LinearLayout.LayoutParams(-1, 43))

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            hint = "Enter URL or search"
            singleLine = true
            textSize = 14f
            setTextColor(white)
            setHintTextColor(Color.LTGRAY)
            setPadding(9, 0, 5, 0)
            setBackgroundColor(panel)
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setOnEditorActionListener { _, action, event ->
                if (action == EditorInfo.IME_ACTION_GO || event?.keyCode == KeyEvent.KEYCODE_ENTER) {
                    loadAddress(text.toString()); true
                } else false
            }
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, 44, 1f))
        engineSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                engines.map { "${it.name} · ${it.region}" })
            setSelection(selectedEngine)
            setBackgroundColor(panel)
            setOnItemSelectedListener(object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    selectedEngine = position
                }
            })
        }
        addressRow.addView(engineSpinner, LinearLayout.LayoutParams(0, 44, 1.05f))
        root.addView(addressRow, LinearLayout.LayoutParams(-1, 46))

        tabsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(panel)
        }
        root.addView(tabsBar, LinearLayout.LayoutParams(-1, 36))

        val webHolder = FrameLayout(this)
        root.addView(webHolder, LinearLayout.LayoutParams(-1, 0, 1f))
        web = createWebView()
        webHolder.addView(web, FrameLayout.LayoutParams(-1, -1))

        toolbar1 = makeToolbar()
        listOf(
            Triple("Send", 1) { sharePage() },
            Triple("File", 1) { openFile() },
            Triple("Past", 1) { pasteAddress() },
            Triple("Select All", 1) { web.evaluateJavascript("document.execCommand('selectAll')", null) },
            Triple("Copy", 1) { copyPageSelection() }
        ).forEach { (label, _, action) -> toolbar1.addView(makeButton(label, 0, action), LinearLayout.LayoutParams(0, 45, 1f)) }
        root.addView(toolbar1, LinearLayout.LayoutParams(-1, 45))

        toolbar2 = makeToolbar()
        listOf(
            Triple("Setup", 1) { showSetup() },
            Triple("Up", 1) { web.evaluateJavascript("window.scrollTo({top:0,behavior:'smooth'})", null) },
            Triple("Down", 1) { web.evaluateJavascript("window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'})", null) },
            Triple("Edit Page", 1) { toggleEditPage() },
            Triple("Full Screen", 1) { toggleFullscreen() }
        ).forEach { (label, _, action) -> toolbar2.addView(makeButton(label, 0, action), LinearLayout.LayoutParams(0, 45, 1f)) }
        root.addView(toolbar2, LinearLayout.LayoutParams(-1, 45))
        setContentView(root)
        refreshTabs()
    }

    private fun makeToolbar() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        setBackgroundColor(bg)
    }

    private fun makeButton(label: String, width: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = false
            setTextColor(white)
            setTypeface(typeface, Typeface.BOLD)
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(panel))
            setPadding(1, 0, 1, 0)
            minWidth = 0
            minimumWidth = 0
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(if (width == 0) 0 else width.dp(), 45)
        }
    }

    private fun createWebView(): WebView {
        return WebView(this).apply {
            setBackgroundColor(Color.WHITE)
            settings.javaScriptEnabled = jsEnabled
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = imagesEnabled
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.setSupportZoom(true)
            settings.textZoom = textScale
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url ?: return false
                    val scheme = target.scheme?.lowercase() ?: return false
                    if (scheme == "http" || scheme == "https" || scheme == "file" || scheme == "about") return false
                    return try {
                        val action = when (scheme) {
                            "tel" -> Intent(Intent.ACTION_DIAL, target)
                            "sms", "smsto" -> Intent(Intent.ACTION_SENDTO, target)
                            "mailto" -> Intent(Intent.ACTION_SENDTO, target)
                            else -> Intent(Intent.ACTION_VIEW, target)
                        }
                        startActivity(action)
                        true
                    } catch (_: Exception) { true }
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    if (view === web) {
                        address.setText(url ?: "")
                        updateTabTitle()
                    }
                }
            }
            setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                try {
                    val request = DownloadManager.Request(Uri.parse(url))
                    request.setMimeType(mimeType)
                    request.addRequestHeader("User-Agent", userAgent)
                    request.setTitle(URLUtil.guessFileName(url, contentDisposition, mimeType))
                    request.setDescription("Downloading with BSB")
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    request.setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        URLUtil.guessFileName(url, contentDisposition, mimeType)
                    )
                    (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                    Toast.makeText(this@MainActivity, "Download started", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                    Toast.makeText(this@MainActivity, "Unable to start download", Toast.LENGTH_LONG).show()
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    uploadCallback?.onReceiveValue(null)
                    uploadCallback = filePathCallback
                    val chooser = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
                    return try {
                        startActivityForResult(chooser, 502)
                        true
                    } catch (_: Exception) {
                        uploadCallback?.onReceiveValue(null)
                        uploadCallback = null
                        false
                    }
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    val i = pages.indexOf(this@apply)
                    if (i >= 0) { pageTitles[i] = title ?: "Tab ${i+1}"; refreshTabs() }
                }
            }
            setOnTouchListener { _, event ->
                if (event.pointerCount >= 2) {
                    // Native WebView pinch zoom remains enabled; this listener intentionally does not consume touch.
                }
                false
            }
        }
    }

    private fun addTab(url: String) {
        val w = createWebView()
        pages.add(w); pageTitles.add("New tab")
        activeTab = pages.lastIndex
        val holder = root.getChildAt(3) as? FrameLayout
        holder?.removeAllViews()
        web = w
        holder?.addView(web, FrameLayout.LayoutParams(-1, -1))
        refreshTabs()
        web.loadUrl(url)
    }

    private fun switchTab(index: Int) {
        if (index !in pages.indices) return
        activeTab = index
        val holder = root.getChildAt(3) as? FrameLayout ?: return
        holder.removeAllViews()
        web = pages[index]
        holder.addView(web, FrameLayout.LayoutParams(-1, -1))
        address.setText(web.url ?: "")
        refreshTabs()
    }

    private fun refreshTabs() {
        if (!::tabsBar.isInitialized) return
        tabsBar.removeAllViews()
        pages.forEachIndexed { i, _ ->
            val b = TextView(this).apply {
                text = (if (i == activeTab) "● " else "") + (pageTitles[i].take(12))
                textSize = 11f
                setTextColor(white)
                gravity = Gravity.CENTER
                setPadding(8, 0, 8, 0)
                setBackgroundColor(if (i == activeTab) accent else panel)
                setOnClickListener { switchTab(i) }
                setOnLongClickListener {
                    if (pages.size > 1) {
                        val old = pages.removeAt(i); pageTitles.removeAt(i); old.destroy()
                        activeTab = activeTab.coerceAtMost(pages.lastIndex)
                        switchTab(activeTab)
                    }
                    true
                }
            }
            tabsBar.addView(b, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun loadAddress(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val url = when {
            q.startsWith("https://") || q.startsWith("http://") || q.startsWith("file://") -> q
            q.contains(".") && !q.contains(" ") -> "https://$q"
            else -> engines[selectedEngine].url + Uri.encode(q)
        }
        web.loadUrl(url)
        address.clearFocus()
    }

    private fun updateTabTitle() {
        val i = activeTab
        if (i in pageTitles.indices) {
            pageTitles[i] = web.title?.take(16) ?: "Tab ${i+1}"
            refreshTabs()
        }
    }

    private fun sharePage() {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, web.url ?: "")
        }
        startActivity(Intent.createChooser(i, "Send page"))
    }

    private fun openFile() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "*/*" }
        startActivityForResult(intent, 501)
    }

    private fun pasteAddress() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        address.setText(cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString() ?: "")
        address.setSelection(address.text.length)
    }

    private fun copyPageSelection() {
        web.evaluateJavascript("window.getSelection().toString()") { result ->
            val selected = try { JSONTokener(result).nextValue() as? String ?: "" } catch (_: Exception) { "" }
            val textToCopy = selected.ifBlank { web.url ?: "" }
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("BSB", textToCopy))
            Toast.makeText(this, if (selected.isBlank()) "Page address copied" else "Selected text copied", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleEditPage() {
        pageEditable = !pageEditable
        web.evaluateJavascript("document.body.contentEditable='${if (pageEditable) "true" else "false"}'", null)
        Toast.makeText(this, if (pageEditable) "Edit Page mode" else "Normal Page mode", Toast.LENGTH_SHORT).show()
    }

    private fun toggleFullscreen() {
        fullscreen = !fullscreen
        window.decorView.systemUiVisibility = if (fullscreen)
            (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        else View.SYSTEM_UI_FLAG_VISIBLE
    }

    private fun showSetup() {
        val options = arrayOf(
            "Text Size: $textScale%",
            "Page Zoom: 50%–100% (pinch supported)",
            "Reset Zoom",
            "Desktop / Mobile layout",
            "User Agent presets",
            "JavaScript: ${if (jsEnabled) "ON" else "OFF"}",
            "Images: ${if (imagesEnabled) "ON" else "OFF"}",
            "Custom User Agent",
            "Search Engine",
            "Download settings",
            "Restore last tabs"
        )
        AlertDialog.Builder(this).setTitle("BSB Setup").setItems(options) { _, which ->
            when (which) {
                0 -> chooseTextSize()
                1 -> chooseZoom()
                2 -> { pageZoom = 100; web.settings.textZoom = textScale; web.evaluateJavascript("document.documentElement.style.zoom='1'", null) }
                3 -> toggleDesktop()
                4 -> chooseUserAgentPreset()
                5 -> { jsEnabled = !jsEnabled; web.settings.javaScriptEnabled = jsEnabled; showSetup() }
                6 -> { imagesEnabled = !imagesEnabled; web.settings.loadsImagesAutomatically = imagesEnabled; showSetup() }
                7 -> customUserAgent()
                8 -> chooseEngine()
                9 -> Toast.makeText(this, "Downloads are saved to the Android Downloads folder.", Toast.LENGTH_LONG).show()
                10 -> restoreLastTabs()
            }
        }.setNegativeButton("Close", null).show()
    }

    private fun chooseTextSize() {
        val values = arrayOf("75%", "85%", "100%", "110%", "125%", "150%", "175%", "200%")
        AlertDialog.Builder(this).setTitle("Text Size").setItems(values) { _, which ->
            textScale = values[which].replace("%","").toInt()
            web.settings.textZoom = textScale
        }.show()
    }

    private fun chooseZoom() {
        val values = arrayOf("50%", "60%", "70%", "80%", "90%", "100%")
        AlertDialog.Builder(this).setTitle("Page Zoom").setItems(values) { _, which ->
            val scale = values[which].replace("%","").toInt()
            pageZoom = scale
            web.evaluateJavascript("document.documentElement.style.zoom='${scale/100.0}'", null)
        }.show()
    }

    private fun toggleDesktop() {
        desktopMode = !desktopMode
        web.settings.useWideViewPort = desktopMode
        web.settings.loadWithOverviewMode = desktopMode
        web.settings.userAgentString = if (desktopMode) DESKTOP_UA else savedUa
        web.reload()
    }

    private fun chooseUserAgentPreset() {
        val labels = arrayOf("Android · Mobile", "Windows · Desktop", "macOS · Desktop", "iPhone · Mobile", "iPad · Tablet", "Custom User Agent")
        AlertDialog.Builder(this).setTitle("User Agent").setItems(labels) { _, which ->
            val agents = arrayOf(
                null,
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_0) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Safari/605.1.15",
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1",
                "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
            )
            if (which == 5) customUserAgent() else {
                web.settings.userAgentString = agents[which]
                desktopMode = which == 1 || which == 2
                web.settings.useWideViewPort = desktopMode
                web.settings.loadWithOverviewMode = desktopMode
                web.reload()
            }
        }.show()
    }

    private fun customUserAgent() {
        val input = EditText(this).apply { hint = "Paste custom User Agent"; setText(web.settings.userAgentString) }
        AlertDialog.Builder(this).setTitle("Custom User Agent").setView(input)
            .setPositiveButton("Apply") { _, _ -> savedUa = input.text.toString(); web.settings.userAgentString = savedUa; web.reload() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun chooseEngine() {
        AlertDialog.Builder(this).setTitle("Search Engine").setItems(engines.map { "${it.name} · ${it.region}" }.toTypedArray()) { _, which ->
            selectedEngine = which; engineSpinner.setSelection(which)
        }.show()
    }

    private fun restoreLastTabs() {
        val lastTabs = getPreferences(MODE_PRIVATE).getString("last_tabs", null)
        val urls = lastTabs?.split("\\n")?.filter { it.startsWith("http://") || it.startsWith("https://") }.orEmpty()
        if (urls.isEmpty()) {
            Toast.makeText(this, "No saved tabs found", Toast.LENGTH_SHORT).show()
            return
        }
        pages.forEach { it.stopLoading(); it.destroy() }
        pages.clear()
        pageTitles.clear()
        urls.forEach { addTab(it) }
        switchTab(0)
    }

    override fun onPause() {
        super.onPause()
        val urls = pages.mapNotNull { it.url }.filter { it.startsWith("http://") || it.startsWith("https://") }
        getPreferences(MODE_PRIVATE).edit().putString("last_tabs", urls.joinToString("\\n")).apply()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 501 && resultCode == RESULT_OK) {
            data?.data?.let { web.loadUrl(it.toString()) }
        } else if (requestCode == 502) {
            val results = if (resultCode == RESULT_OK) {
                data?.clipData?.let { clip ->
                    Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
                } ?: data?.data?.let { arrayOf(it) }
            } else null
            uploadCallback?.onReceiveValue(results)
            uploadCallback = null
        }
    }

    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    companion object {
        private const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
