package com.gujaratpost.app.ui.detail

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.gujaratpost.app.R
import com.gujaratpost.app.data.ArticleRepository
import com.gujaratpost.app.data.api.RetrofitClient
import com.gujaratpost.app.data.models.Article
import com.gujaratpost.app.databinding.ActivityArticleDetailBinding
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.BookmarkManager
import com.gujaratpost.app.utils.Constants
import kotlinx.coroutines.launch

class ArticleDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityArticleDetailBinding
    private lateinit var pagerAdapter: ArticlePagerAdapter
    private var articlesList: List<Article> = emptyList()
    private var currentIndex: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            RetrofitClient.initFromPreferences(this)
            binding = ActivityArticleDetailBinding.inflate(layoutInflater)
            setContentView(binding.root)

            val initialPosition = intent.getIntExtra("EXTRA_ARTICLE_POSITION", ArticleRepository.currentPosition)
            val deepLinkData = intent.data

            if (deepLinkData != null) {
                val path = deepLinkData.path.orEmpty()
                val slugFromUrl = deepLinkData.lastPathSegment.orEmpty()
                if (slugFromUrl.isNotBlank() && (path.startsWith("/news") || path.startsWith("/article"))) {
                    val deepLinkArticle = Article(
                        id = slugFromUrl,
                        slug = slugFromUrl,
                        title = "",
                        titleGu = ""
                    )
                    articlesList = listOf(deepLinkArticle)
                }
            }

            if (articlesList.isEmpty()) {
                val extraSlug = intent.getStringExtra(Constants.EXTRA_ARTICLE_SLUG).orEmpty()
                val extraId = intent.getStringExtra(Constants.EXTRA_ARTICLE_ID).orEmpty()
                val extraTitle = intent.getStringExtra(Constants.EXTRA_ARTICLE_TITLE).orEmpty()

                val repoList = ArticleRepository.currentArticles
                if (repoList.isNotEmpty() && intent.hasExtra("EXTRA_ARTICLE_POSITION")) {
                    articlesList = repoList
                } else if (extraSlug.isNotBlank() || extraId.isNotBlank()) {
                    articlesList = listOf(
                        Article(
                            id = extraId.ifBlank { extraSlug },
                            slug = extraSlug.ifBlank { extraId },
                            title = extraTitle,
                            titleGu = extraTitle
                        )
                    )
                } else {
                    articlesList = repoList
                }
            }

            setupToolbar()
            val safePos = if (articlesList.isNotEmpty()) {
                initialPosition.coerceIn(0, articlesList.size - 1)
            } else {
                0
            }
            setupViewPager(safePos)
            setupActions()
        } catch (e: Throwable) {
            android.util.Log.e("ArticleDetailActivity", "Error in onCreate", e)
        }
    }

    private fun setupToolbar() {
        binding.btnBackDetail.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
        binding.tvSwipeHint.text = AppPreferences.ui(
            "← બીજા સમાચાર માટે સ્વાઇપ કરો →",
            "← अगले समाचार के लिए स्वाइप करें →",
            "← Swipe for next story →"
        )
    }

    private fun setupViewPager(startPos: Int) {
        pagerAdapter = ArticlePagerAdapter(articlesList) { relatedArticle ->
            val intent = Intent(this, ArticleDetailActivity::class.java).apply {
                putExtra(Constants.EXTRA_ARTICLE_ID, relatedArticle.safeId)
                putExtra(Constants.EXTRA_ARTICLE_SLUG, relatedArticle.safeSlug)
                putExtra(Constants.EXTRA_ARTICLE_TITLE, relatedArticle.displayTitle)
            }
            startActivity(intent)
        }
        binding.viewPagerArticles.adapter = pagerAdapter
        binding.viewPagerArticles.offscreenPageLimit = 1
        binding.viewPagerArticles.setPageTransformer(NewspaperPageTransformer())

        binding.viewPagerArticles.clipToPadding = false
        binding.viewPagerArticles.clipChildren = false
        (binding.viewPagerArticles.getChildAt(0) as? androidx.recyclerview.widget.RecyclerView)?.apply {
            clipChildren = false
            clipToPadding = false
        }

        binding.viewPagerArticles.setCurrentItem(startPos, false)
        currentIndex = startPos

        updatePageIndicator(startPos)
        updateBookmarkIcon(startPos)

        binding.viewPagerArticles.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                currentIndex = position
                updatePageIndicator(position)
                updateBookmarkIcon(position)
                prefetchArticleDetail(position)
            }
        })

        prefetchArticleDetail(startPos)
    }

    private fun updatePageIndicator(position: Int) {
        binding.tvPageIndicator.text = "${position + 1} / ${articlesList.size}"
    }

    private fun updateBookmarkIcon(position: Int) {
        val article = articlesList.getOrNull(position) ?: return
        val isBookmarked = BookmarkManager.isBookmarked(this, article.safeId)
        val iconRes = if (isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
        binding.btnBookmark.setImageResource(iconRes)
    }

    private fun setupActions() {
        binding.btnFontSize.setOnClickListener {
            val level = AppPreferences.cycleFontLevel(this)
            val label = when (level) {
                0 -> AppPreferences.ui("ફોન્ટ: નાનું", "फ़ॉन्ट: छोटा", "Text: Small")
                2 -> AppPreferences.ui("ફોન્ટ: મોટું", "फ़ॉन्ट: बड़ा", "Text: Large")
                3 -> AppPreferences.ui("ફોન્ટ: વધુ મોટું", "फ़ॉन्ट: बहुत बड़ा", "Text: Extra Large")
                else -> AppPreferences.ui("ફોન્ટ: સામાન્ય", "फ़ॉन्ट: सामान्य", "Text: Normal")
            }
            Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
            if (::pagerAdapter.isInitialized) {
                pagerAdapter.notifyItemChanged(currentIndex, ArticlePagerAdapter.PAYLOAD_CONTENT_UPDATE)
            }
        }

        binding.btnBookmark.setOnClickListener {
            val article = articlesList.getOrNull(currentIndex) ?: return@setOnClickListener
            val isNowSaved = BookmarkManager.toggleBookmark(this, article)
            val iconRes = if (isNowSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
            binding.btnBookmark.setImageResource(iconRes)

            val toastMsg = if (isNowSaved) {
                AppPreferences.ui("સમાચાર બુકમાર્ક્સમાં સેવ કર્યા", "समाचार बुकमार्क में सेव किए गए", "Article bookmarked")
            } else {
                AppPreferences.ui("સમાચાર બુકમાર્ક્સમાંથી હટાવ્યા", "समाचार बुकमार्क से हटाए गए", "Bookmark removed")
            }
            Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show()
        }

        binding.btnShare.setOnClickListener {
            val article = articlesList.getOrNull(currentIndex) ?: return@setOnClickListener
            val baseWeb = Constants.WEB_BASE_URL.trimEnd('/')
            val shareUrl = "$baseWeb/news/${article.safeSlug}?lang=${AppPreferences.currentLanguage}&v=2"
            val readMorePrompt = AppPreferences.ui(
                "વધુ વાંચો ગુજરાત પોસ્ટ પર:",
                "गुजरात पोस्ट पर पूरा पढ़ें:",
                "Read more on Gujarat Post:"
            )
            val shareText = "${article.displayTitle}\n\n$readMorePrompt\n$shareUrl"

            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, shareText)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(
                sendIntent,
                AppPreferences.ui("સમાચાર શેર કરો:", "समाचार शेयर करें:", "Share news:")
            )
            startActivity(shareIntent)
        }
    }

    private fun prefetchArticleDetail(position: Int) {
        val article = articlesList.getOrNull(position) ?: return
        val slugOrId = article.safeSlug.ifBlank { article.safeId }
        if (slugOrId.isBlank()) return

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.apiService.getArticleDetail(slugOrId)
                var resolvedArticle = article
                if (response.isSuccessful && response.body()?.success == true) {
                    val fullArticle = response.body()?.data?.article
                    if (fullArticle != null) {
                        resolvedArticle = fullArticle
                        val updatedList = articlesList.toMutableList()
                        if (position in 0 until updatedList.size) {
                            updatedList[position] = fullArticle
                            articlesList = updatedList
                            ArticleRepository.currentArticles = updatedList
                        }
                        if (::pagerAdapter.isInitialized) {
                            pagerAdapter.updateArticleAt(position, fullArticle)
                        }
                    }
                }

                // Fetch Related Stories ("આ પણ વાંચો") for this article's category
                val catSlug = resolvedArticle.resolvedCategorySlug
                val relRes = RetrofitClient.apiService.getArticles(
                    page = 1,
                    limit = 8,
                    categorySlug = catSlug,
                    sort = "latest"
                )
                if (relRes.isSuccessful && relRes.body()?.success == true) {
                    val candidates = relRes.body()?.data?.articles.orEmpty()
                        .filter { it.safeId != resolvedArticle.safeId && it.safeSlug != resolvedArticle.safeSlug }
                        .take(5)
                    if (candidates.isNotEmpty() && ::pagerAdapter.isInitialized) {
                        pagerAdapter.updateRelatedAt(position, resolvedArticle.safeSlug.ifBlank { resolvedArticle.safeId }, candidates)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
