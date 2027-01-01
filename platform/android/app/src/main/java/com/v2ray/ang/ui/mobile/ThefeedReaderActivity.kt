package com.v2ray.ang.ui.mobile

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.HttpAuthHandler
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.thefeed.ThefeedManager
import com.v2ray.ang.core.thefeed.ThefeedPasscode
import com.v2ray.ang.handler.AppLocaleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full Thefeed reader in a dark WebView pointed at the bundled engine's loopback server.
 * Basic auth credentials live only in memory for this launch; non-local links leave the app.
 */
class ThefeedReaderActivity : AppCompatActivity() {
    private lateinit var root: FrameLayout
    private lateinit var webView: WebView
    private lateinit var overlay: LinearLayout
    private lateinit var overlayProgress: ProgressBar
    private lateinit var overlayText: TextView
    private lateinit var overlayRetry: Button
    private lateinit var lockView: LinearLayout
    private lateinit var lockInput: EditText
    private lateinit var lockError: TextView
    private lateinit var bridge: ThefeedBridge

    @Volatile
    private var endpoint: ThefeedManager.Endpoint? = null
    private var unlockSecret: String? = null
    private var lastAuthSecret = ""
    private var pageLoaded = false
    private var destroyed = false

    private val handler = Handler(Looper.getMainLooper())
    private val retryRunnable = Runnable { loadStartPage() }

    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null
    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val callback = fileChooserCallback
        fileChooserCallback = null
        callback?.onReceiveValue(if (uri != null) arrayOf(uri) else emptyArray())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLocaleManager.onActivityCreated(this)
        destroyed = false
        applyWindowBars(DARK_BG, dark = true)

        root = FrameLayout(this).apply { setBackgroundColor(DARK_BG) }
        overlay = buildOverlay()
        lockView = buildLockView()
        bridge = ThefeedBridge(this) { endpoint }
        webView = WebView(this).apply {
            setBackgroundColor(DARK_BG)
            visibility = View.GONE
        }

        root.addView(webView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(overlay, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        root.addView(lockView, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        setContentView(root)

        configureWebView()
        registerBackHandler()

        if (ThefeedPasscode.hasPasscode(this)) {
            overlay.visibility = View.GONE
            webView.visibility = View.GONE
            lockView.visibility = View.VISIBLE
        } else {
            startEngine(null)
        }
    }

    // region engine lifecycle

    private fun startEngine(unlockPassword: String?) {
        if (destroyed || isFinishing) return
        lockView.visibility = View.GONE
        showOverlay(getString(R.string.thefeed_connecting), retry = false)
        lifecycleScope.launch {
            try {
                val ep = withContext(Dispatchers.IO) { ThefeedManager.ensureStarted(applicationContext) }
                if (destroyed || isFinishing) return@launch
                endpoint = ep
                lastAuthSecret = ""
                if (unlockPassword != null) {
                    withContext(Dispatchers.IO) { bridge.telUnlock(unlockPassword) }
                }
                if (destroyed || isFinishing) return@launch
                webView.visibility = View.VISIBLE
                webView.loadUrl(ep.loadedUrl)
            } catch (e: Exception) {
                if (destroyed || isFinishing) return@launch
                endpoint = null
                val detail = e.message?.takeIf { it.isNotBlank() }
                val message = getString(R.string.thefeed_start_failed) +
                    if (detail != null) "\n$detail" else ""
                showOverlay(message, retry = true)
            }
        }
    }

    private fun loadStartPage() {
        if (destroyed || isFinishing) return
        startEngine(unlockSecret)
    }

    private fun showOverlay(message: String, retry: Boolean) {
        overlayText.text = message
        overlayProgress.visibility = if (retry) View.GONE else View.VISIBLE
        overlayRetry.visibility = if (retry) View.VISIBLE else View.GONE
        overlay.visibility = View.VISIBLE
    }

    // endregion

    // region web view

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.webViewClient = object : WebViewClient() {
            override fun onReceivedHttpAuthRequest(
                view: WebView?,
                handler: HttpAuthHandler?,
                host: String?,
                realm: String?,
            ) {
                val secret = endpoint?.password.orEmpty()
                if (handler == null) return
                // Only our loopback engine, and never retry the same secret after a refusal.
                val refused = !handler.useHttpAuthUsernamePassword() && secret == lastAuthSecret
                if (secret.isEmpty() || host != "127.0.0.1" || refused) {
                    handler.cancel()
                    return
                }
                lastAuthSecret = secret
                handler.proceed("thefeed", secret)
            }

            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url ?: return false
                val host = url.host
                if (host == "127.0.0.1" && url.port == endpoint?.port) return false
                // Anything else opens outside the app; never let the document leave the engine.
                return try {
                    startActivity(Intent(Intent.ACTION_VIEW, url))
                    true
                } catch (_: ActivityNotFoundException) {
                    true
                } catch (_: Exception) {
                    true
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                if (url != null && url.startsWith("http://127.0.0.1")) {
                    pageLoaded = true
                    overlay.visibility = View.GONE
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    pageLoaded = false
                    showOverlay(getString(R.string.thefeed_reconnecting), retry = false)
                    handler.removeCallbacks(retryRunnable)
                    handler.postDelayed(retryRunnable, RETRY_DELAY_MS)
                }
            }

            override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                if (view === webView) {
                    handler.post { recreateWebView() }
                } else {
                    view?.destroy()
                }
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?,
            ): Boolean {
                fileChooserCallback?.onReceiveValue(emptyArray())
                fileChooserCallback = filePathCallback
                val types = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() }
                    ?.toTypedArray()
                    ?.takeIf { it.isNotEmpty() } ?: arrayOf("*/*")
                return try {
                    fileChooserLauncher.launch(types)
                    true
                } catch (_: Exception) {
                    fileChooserCallback?.onReceiveValue(emptyArray())
                    fileChooserCallback = null
                    false
                }
            }

            override fun onJsAlert(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                AlertDialog.Builder(this@ThefeedReaderActivity)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm() }
                    .setOnCancelListener { result?.cancel() }
                    .show()
                return true
            }

            override fun onJsConfirm(
                view: WebView?,
                url: String?,
                message: String?,
                result: JsResult?,
            ): Boolean {
                AlertDialog.Builder(this@ThefeedReaderActivity)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm() }
                    .setNegativeButton(android.R.string.cancel) { _, _ -> result?.cancel() }
                    .setOnCancelListener { result?.cancel() }
                    .show()
                return true
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || fullscreenView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                fullscreenView = view
                fullscreenCallback = callback
                val decor = window.decorView as ViewGroup
                decor.addView(
                    view,
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                )
                WindowCompat.getInsetsController(window, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }

            override fun onHideCustomView() {
                hideFullscreenView()
            }
        }

        // Drop cached assets once per app update (port/version changes could otherwise mix bundles).
        if (ThefeedPasscode.shouldClearWebCache(this, BuildConfig.VERSION_CODE)) {
            webView.clearCache(true)
        }
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }
        webView.addJavascriptInterface(bridge, "Android")
    }

    private fun recreateWebView() {
        if (destroyed) return
        hideFullscreenView()
        val parent = webView.parent as? ViewGroup ?: return
        val index = parent.indexOfChild(webView)
        val params = webView.layoutParams
        parent.removeView(webView)
        webView.destroy()
        webView = WebView(this).apply {
            setBackgroundColor(DARK_BG)
            visibility = View.VISIBLE
        }
        parent.addView(webView, index, params)
        pageLoaded = false
        configureWebView()
        loadStartPage()
    }

    private fun hideFullscreenView() {
        val view = fullscreenView ?: return
        (window.decorView as? ViewGroup)?.removeView(view)
        fullscreenView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        WindowCompat.getInsetsController(window, webView).show(WindowInsetsCompat.Type.systemBars())
    }

    // endregion

    // region back handling

    private fun registerBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (fullscreenView != null) {
                    hideFullscreenView()
                    return
                }
                if (lockView.visibility == View.VISIBLE) {
                    finish()
                    return
                }
                if (pageLoaded && webView.visibility == View.VISIBLE) {
                    // The web UI unwinds open overlays itself, then offers minimize/close.
                    webView.evaluateJavascript(
                        "window.handleAndroidBack && window.handleAndroidBack();",
                        null
                    )
                } else {
                    finish()
                }
            }
        })
    }

    // endregion

    // region chrome

    private fun applyWindowBars(color: Int, dark: Boolean) {
        val window = window
        @Suppress("DEPRECATION")
        window.statusBarColor = color
        @Suppress("DEPRECATION")
        window.navigationBarColor = color
        if (::root.isInitialized) root.setBackgroundColor(color)
        findViewById<View>(android.R.id.content)?.setBackgroundColor(color)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    private fun buildOverlay(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(DARK_BG)
        setPadding(dp(28), dp(28), dp(28), dp(28))
        overlayProgress = ProgressBar(this@ThefeedReaderActivity).also {
            addView(it, LinearLayout.LayoutParams(dp(40), dp(40)))
        }
        overlayText = TextView(this@ThefeedReaderActivity).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.2f)
        }
        addView(
            overlayText,
            LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(16)
            }
        )
        overlayRetry = Button(this@ThefeedReaderActivity).apply {
            text = getString(R.string.thefeed_retry)
            visibility = View.GONE
            isAllCaps = false
            setOnClickListener { loadStartPage() }
        }
        addView(
            overlayRetry,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(16)
            }
        )
    }

    private fun buildLockView(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(DARK_BG)
        setPadding(dp(28), dp(28), dp(28), dp(28))
        visibility = View.GONE
        isClickable = true

        addView(TextView(this@ThefeedReaderActivity).apply {
            text = getString(R.string.thefeed_lock_title)
            textSize = 22f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        })
        addView(TextView(this@ThefeedReaderActivity).apply {
            text = getString(R.string.thefeed_lock_subtitle)
            textSize = 14f
            setTextColor(Color.parseColor("#A1A1AA"))
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8)
        })
        lockInput = EditText(this@ThefeedReaderActivity).apply {
            hint = getString(R.string.thefeed_lock_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#71717A"))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#17212B"))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.parseColor("#2A3947"))
            }
            setPadding(dp(14), dp(13), dp(14), dp(13))
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    tryUnlock()
                    true
                } else {
                    false
                }
            }
        }
        addView(
            lockInput,
            LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(24)
            }
        )
        lockError = TextView(this@ThefeedReaderActivity).apply {
            text = getString(R.string.thefeed_wrong_password)
            textSize = 13f
            setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        addView(
            lockError,
            LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8)
            }
        )
        addView(Button(this@ThefeedReaderActivity).apply {
            text = getString(R.string.thefeed_unlock)
            isAllCaps = false
            backgroundTintList = ColorStateList.valueOf(Color.parseColor("#4ADE80"))
            setTextColor(Color.parseColor("#052E16"))
            setOnClickListener { tryUnlock() }
        }, LinearLayout.LayoutParams(MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(14)
        })
    }

    private fun tryUnlock() {
        val password = lockInput.text.toString()
        if (password.isNotEmpty() && ThefeedPasscode.checkPasscode(this, password)) {
            unlockSecret = password
            lockError.visibility = View.GONE
            lockInput.setText("")
            lockView.visibility = View.GONE
            startEngine(password)
        } else {
            lockError.visibility = View.VISIBLE
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    // endregion

    override fun onDestroy() {
        destroyed = true
        handler.removeCallbacksAndMessages(null)
        fileChooserCallback?.onReceiveValue(emptyArray())
        fileChooserCallback = null
        if (::webView.isInitialized) {
            hideFullscreenView()
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        private const val MATCH_PARENT = ViewGroup.LayoutParams.MATCH_PARENT
        private const val RETRY_DELAY_MS = 2_000L
        private val DARK_BG: Int = Color.parseColor("#0E1621")
    }
}
