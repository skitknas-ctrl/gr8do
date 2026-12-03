package com.gr8eam.gr8do

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Gr8Do: ett skal som visar https://gr8eam.com/gr8do/ i en WebView.
 *
 * Inloggningen är gr8eams gemensamma konto: sessionskakan sparas i appen (30 dagar, förlängs vid användning), så man
 * loggar in en gång. Sidor utanför Gr8Do och inloggningen öppnas i telefonens webbläsare – se [Sidor].
 * Servern kan känna igen appen på tillägget "Gr8DoApp/<version>" i User-Agent.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private lateinit var offline: View
    private lateinit var progress: ProgressBar
    private var failedUrl: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bakgrund = ContextCompat.getColor(this, R.color.background)
        val root = FrameLayout(this).apply { setBackgroundColor(bakgrund) }
        web = WebView(this).apply { setBackgroundColor(bakgrund) }
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        root.addView(progress, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3), Gravity.TOP))
        offline = buildOffline()
        root.addView(offline, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)

        // Android 15 ritar appar kant till kant: håll innehållet innanför statusfält, kamerautskärning,
        // navigeringsfält och tangentbord.
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true              // sidan minns vald kategori och utfällda underlistor
            allowFileAccess = false
            allowContentAccess = false
            setSupportMultipleWindows(false)      // target=_blank och window.open laddas i samma vy och sorteras nedan
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100
            userAgentString = "$userAgentString Gr8DoApp/${appVersion()}"
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (!request.isForMainFrame) return false
                return route(request.url)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                // POST-navigeringar och vissa omdirigeringar går inte via shouldOverrideUrlLoading: kolla även här
                val uri = url?.let { Uri.parse(it) }
                if (uri != null && Sidor.sort(uri) != Sidor.Slag.I_APPEN) {
                    view.stopLoading()
                    route(uri)
                    if (view.url == null || Sidor.sort(Uri.parse(view.url)) != Sidor.Slag.I_APPEN) view.loadUrl(Sidor.START)
                    return
                }
                progress.progress = 5
                progress.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView, url: String?) {
                progress.visibility = View.GONE
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                failedUrl = request.url.toString()
                offline.visibility = View.VISIBLE
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                if (newProgress >= 100) progress.visibility = View.GONE
            }
        }
        web.overScrollMode = View.OVER_SCROLL_NEVER

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (offline.visibility == View.VISIBLE) { finish(); return }
                if (web.canGoBack()) web.goBack() else finish()
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState) else web.loadUrl(Sidor.START)
    }

    /** Sant = appen tar hand om adressen själv (WebView ska inte ladda den). */
    private fun route(uri: Uri): Boolean = when (Sidor.sort(uri)) {
        Sidor.Slag.I_APPEN -> false
        Sidor.Slag.ANNAN_SIDA, Sidor.Slag.UTANFOR -> { openOutside(uri); true }
        Sidor.Slag.OKAND -> true
    }

    private fun openOutside(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun appVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "0"
    } catch (_: Exception) {
        "0"
    }

    private fun dp(v: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    /** Visas när sidan inte går att nå (inget nät). */
    private fun buildOffline(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.background))
            setPadding(dp(32), dp(32), dp(32), dp(32))
            visibility = View.GONE
            isClickable = true
        }
        box.addView(TextView(this).apply {
            setText(R.string.offline_title)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            gravity = Gravity.CENTER
        })
        box.addView(TextView(this).apply {
            setText(R.string.offline_text)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_weak))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(22))
        })
        box.addView(Button(this).apply {
            setText(R.string.offline_retry)
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.on_accent))
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.accent))
            setPadding(dp(28), dp(12), dp(28), dp(12))
            setOnClickListener {
                box.visibility = View.GONE
                web.loadUrl(failedUrl ?: Sidor.START)
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return box
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onPause() {
        super.onPause()
        web.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onResume() {
        super.onResume()
        web.onResume()
    }

    override fun onDestroy() {
        web.destroy()
        super.onDestroy()
    }
}
