package com.gujaratpost.app.ui.portal

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.appcompat.app.AppCompatActivity
import com.gujaratpost.app.BuildConfig
import com.gujaratpost.app.databinding.ActivityWebPortalBinding
import com.gujaratpost.app.ui.detail.ArticleDetailActivity
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.Constants

class WebPortalActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebPortalBinding

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebPortalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val title = intent.getStringExtra(Constants.EXTRA_WEB_TITLE).orEmpty().ifBlank { "Gujarat Post" }
        val rawUrl = intent.getStringExtra(Constants.EXTRA_WEB_URL)
            ?: intent.data?.toString()
            ?: Constants.WEB_BASE_URL

        val targetUrl = appendLanguageParam(rawUrl)

        binding.tvPortalTitle.text = title
        binding.btnBackPortal.setOnClickListener {
            if (binding.webViewPortal.canGoBack()) {
                binding.webViewPortal.goBack()
            } else {
                finish()
            }
        }

        binding.btnSharePortal.setOnClickListener {
            val currentUrl = binding.webViewPortal.url ?: targetUrl
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                putExtra(Intent.EXTRA_TEXT, "$title\n$currentUrl")
                type = "text/plain"
            }
            startActivity(Intent.createChooser(sendIntent, AppPreferences.ui("શેર કરો", "शेयर करें", "Share")))
        }

        binding.webViewPortal.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            userAgentString = "$userAgentString GujaratPost-Android/${BuildConfig.VERSION_NAME} gujaratpost-app"
        }

        binding.webViewPortal.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.progressPortal.progress = newProgress
                binding.progressPortal.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        binding.webViewPortal.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                return handleInterceptedUrl(url)
            }
        }

        binding.webViewPortal.loadUrl(targetUrl)
    }

    private fun handleInterceptedUrl(url: String): Boolean {
        val uri = Uri.parse(url)
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") {
            return try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (_: Exception) {
                false
            }
        }
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path.orEmpty()
        if ((host == "gujaratpost.in" || host == "www.gujaratpost.in") && path.startsWith("/news/")) {
            val slug = uri.lastPathSegment.orEmpty()
            if (slug.isNotBlank()) {
                val intent = Intent(this, ArticleDetailActivity::class.java).apply {
                    putExtra(Constants.EXTRA_ARTICLE_SLUG, slug)
                }
                startActivity(intent)
                return true
            }
        }
        if (!host.contains("gujaratpost.in") && !host.contains("youtube.com") && !host.contains("youtu.be")) {
            return try {
                startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (_: Exception) {
                false
            }
        }
        return false
    }

    private fun appendLanguageParam(rawUrl: String): String {
        return try {
            val full = if (rawUrl.startsWith("/")) "${Constants.WEB_BASE_URL.trimEnd('/')}$rawUrl" else rawUrl
            val uri = Uri.parse(full)
            if (uri.getQueryParameter("lang").isNullOrBlank() && uri.host?.contains("gujaratpost.in") == true) {
                uri.buildUpon().appendQueryParameter("lang", AppPreferences.currentLanguage).build().toString()
            } else {
                full
            }
        } catch (_: Exception) {
            rawUrl
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.webViewPortal.canGoBack()) {
            binding.webViewPortal.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
