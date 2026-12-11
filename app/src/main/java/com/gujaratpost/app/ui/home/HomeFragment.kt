package com.gujaratpost.app.ui.home

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.gujaratpost.app.R
import com.gujaratpost.app.data.ArticleRepository
import com.gujaratpost.app.data.api.RetrofitClient
import com.gujaratpost.app.data.models.AdvertisementItem
import com.gujaratpost.app.data.models.Article
import com.gujaratpost.app.data.models.Category
import com.gujaratpost.app.data.models.Reel
import com.gujaratpost.app.data.models.Video
import com.gujaratpost.app.databinding.FragmentHomeBinding
import com.gujaratpost.app.ui.MainActivity
import com.gujaratpost.app.ui.category.CategoryAdapter
import com.gujaratpost.app.ui.detail.ArticleDetailActivity
import com.gujaratpost.app.ui.portal.WebPortalActivity
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.Constants
import com.gujaratpost.app.utils.NewsCacheManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var breakingHeaderAdapter: BreakingNewsHeaderAdapter
    private lateinit var heroCarouselAdapter: HeroCarouselAdapter
    private lateinit var adBannerAdapter: AdBannerAdapter
    private lateinit var topStoriesAdapter: TopStoriesHeaderAdapter
    private lateinit var reelsAdapter: ReelsHeaderAdapter
    private lateinit var mostReadAdapter: MostReadHeaderAdapter
    private lateinit var videosAdapter: VideosHeaderAdapter
    private lateinit var sectionHeaderAdapter: SectionHeaderAdapter
    private lateinit var articleAdapter: ArticleAdapter
    private lateinit var footerLoadingAdapter: FooterLoadingAdapter

    private var selectedCategorySlug: String? = null
    private var heroArticles: List<Article> = emptyList()
    private var topStoriesList: List<Article> = emptyList()
    private var mostReadList: List<Article> = emptyList()
    private var currentFeedArticles: List<Article> = emptyList()
    private var currentReelsList: List<Reel> = emptyList()
    private var currentVideosList: List<Video> = emptyList()

    private var currentPage: Int = 1
    private var isLoadingMore: Boolean = false
    private var hasMorePages: Boolean = true
    private var currentSearchQuery: String? = null

    private var breakingArticles: List<Article> = emptyList()
    private var currentBreakingIndex: Int = 0
    private var breakingRotatorJob: Job? = null
    private var heroRotatorJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        RetrofitClient.initFromPreferences(requireContext())

        setupCategoriesBar()
        setupRecyclerView()
        setupSwipeRefresh()
        setupInfiniteScroll()

        loadCachedData()
        loadData(isPullToRefresh = false)
    }

    fun reloadCurrentFeed() {
        if (_binding != null) {
            loadData(isPullToRefresh = true)
        }
    }

    fun onLanguageChanged() {
        if (_binding == null) return
        categoryAdapter.notifyDataSetChanged()
        breakingHeaderAdapter.notifyDataSetChanged()
        heroCarouselAdapter.notifyDataSetChanged()
        topStoriesAdapter.notifyDataSetChanged()
        reelsAdapter.notifyDataSetChanged()
        mostReadAdapter.notifyDataSetChanged()
        videosAdapter.notifyDataSetChanged()
        articleAdapter.notifyDataSetChanged()

        if (!currentSearchQuery.isNullOrBlank()) {
            sectionHeaderAdapter.setTitle(
                AppPreferences.ui(
                    "શોધ પરિણામો: \"$currentSearchQuery\"",
                    "खोज परिणाम: \"$currentSearchQuery\"",
                    "Search: \"$currentSearchQuery\""
                ),
                AppPreferences.ui("પરિણામ", "परिणाम", "Results")
            )
        } else if (selectedCategorySlug != null && selectedCategorySlug != "all") {
            val catName = categoryAdapter.findCategoryNameBySlug(selectedCategorySlug)
                ?: AppPreferences.ui("સમાચાર", "समाचार", "News")
            sectionHeaderAdapter.setTitle(
                AppPreferences.ui("$catName સમાચાર", "$catName समाचार", "$catName News"),
                AppPreferences.ui("કૅટેગરી", "श्रेणी", "Category")
            )
        } else {
            sectionHeaderAdapter.setTitle(
                AppPreferences.ui("તાજા સમાચાર ફિડ", "ताज़ा समाचार फ़ीड", "Latest News Feed"),
                AppPreferences.ui("નવીનતમ", "नवीनतम", "Latest")
            )
        }
    }

    private fun getDefaultCategories(): List<Category> {
        return listOf(
            Category(id = "all", name = "All", nameGu = "બધા", nameHi = "सभी", slug = "all"),
            Category(id = "cat-gujarat", name = "Gujarat", nameGu = "ગુજરાત", nameHi = "गुजरात", slug = "gujarat"),
            Category(id = "cat-ahmedabad", name = "Ahmedabad", nameGu = "અમદાવાદ", nameHi = "अहमदाबाद", slug = "ahmedabad"),
            Category(id = "cat-surat", name = "Surat", nameGu = "સુરત", nameHi = "सूरत", slug = "surat"),
            Category(id = "cat-rajkot", name = "Rajkot", nameGu = "રાજકોટ", nameHi = "राजकोट", slug = "rajkot"),
            Category(id = "cat-vadodara", name = "Vadodara", nameGu = "વડોદરા", nameHi = "वडोदरा", slug = "vadodara"),
            Category(id = "cat-gandhinagar", name = "Gandhinagar", nameGu = "ગાંધીનગર", nameHi = "गांधीनगर", slug = "gandhinagar"),
            Category(id = "cat-national", name = "India", nameGu = "ભારત", nameHi = "भारत", slug = "national"),
            Category(id = "cat-world", name = "World", nameGu = "વિશ્વ", nameHi = "विश्व", slug = "world"),
            Category(id = "cat-politics", name = "Politics", nameGu = "રાજકારણ", nameHi = "राजनीति", slug = "politics"),
            Category(id = "cat-crime", name = "Crime", nameGu = "ક્રાઇમ", nameHi = "अपराध", slug = "crime"),
            Category(id = "cat-business", name = "Business", nameGu = "બિઝનેસ", nameHi = "बिज़नेस", slug = "business"),
            Category(id = "cat-sports", name = "Sports", nameGu = "રમતગમત", nameHi = "खेल", slug = "sports"),
            Category(id = "cat-entertainment", name = "Entertainment", nameGu = "મનોરંજન", nameHi = "मनोरंजन", slug = "entertainment"),
            Category(id = "cat-fact-check", name = "Fact Check", nameGu = "ફેક્ટ ચેક", nameHi = "फैक्ट चेक", slug = "fact-check")
        )
    }

    private fun setupCategoriesBar() {
        val initialList = getDefaultCategories()
        categoryAdapter = CategoryAdapter(initialList) { category ->
            val slug = category?.slug ?: "all"
            val name = category?.displayName ?: AppPreferences.ui("બધા", "सभी", "All")
            filterByCategory(slug, name)
        }
        binding.rvCategories.apply {
            layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
            adapter = categoryAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupRecyclerView() {
        breakingHeaderAdapter = BreakingNewsHeaderAdapter { article ->
            openArticleDetail(article)
        }

        heroCarouselAdapter = HeroCarouselAdapter { article ->
            openArticleDetail(article)
        }

        adBannerAdapter = AdBannerAdapter { ad ->
            openAdLink(ad)
        }

        topStoriesAdapter = TopStoriesHeaderAdapter(
            onArticleClick = { article -> openArticleDetail(article) },
            onViewAllClick = { filterByCategory("gujarat", AppPreferences.ui("ગુજરાત", "गुजरात", "Gujarat")) }
        )

        reelsAdapter = ReelsHeaderAdapter(
            onReelClick = { reel -> openReel(reel) },
            onViewAllClick = {
                openInPortal("/instagram", AppPreferences.ui("ઇન્સ્ટાગ્રામ રીલ્સ", "इंस्टाग्राम रील्स", "Instagram Reels"))
            }
        )

        mostReadAdapter = MostReadHeaderAdapter(
            onArticleClick = { article -> openArticleDetail(article) },
            onViewAllClick = { filterByCategory("trending", AppPreferences.ui("ટ્રેન્ડિંગ", "ट्रेंडिंग", "Trending")) }
        )

        videosAdapter = VideosHeaderAdapter(
            onVideoClick = { video -> openVideo(video) },
            onViewAllClick = {
                openInPortal("/videos", AppPreferences.ui("વીડિયો ડેસ્ક", "वीडियो डेस्क", "Videos"))
            }
        )

        sectionHeaderAdapter = SectionHeaderAdapter()
        articleAdapter = ArticleAdapter { article -> openArticleDetail(article) }
        footerLoadingAdapter = FooterLoadingAdapter()

        val concatAdapter = ConcatAdapter(
            breakingHeaderAdapter,
            heroCarouselAdapter,
            adBannerAdapter,
            topStoriesAdapter,
            reelsAdapter,
            mostReadAdapter,
            videosAdapter,
            sectionHeaderAdapter,
            articleAdapter,
            footerLoadingAdapter
        )

        binding.rvArticles.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = concatAdapter
            setHasFixedSize(false)
            setItemViewCacheSize(10)
        }

        binding.btnRetry.setOnClickListener {
            binding.layoutError.visibility = View.GONE
            loadData(isPullToRefresh = false)
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        binding.swipeRefresh.setOnRefreshListener {
            loadData(isPullToRefresh = true)
        }
    }

    private fun setupInfiniteScroll() {
        binding.rvArticles.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy <= 0) return

                val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return
                val totalItemCount = layoutManager.itemCount
                val lastVisibleItem = layoutManager.findLastVisibleItemPosition()

                if (!isLoadingMore && hasMorePages && totalItemCount > 0 && lastVisibleItem >= totalItemCount - 4) {
                    loadNextPage()
                }
            }
        })
    }

    private fun loadCachedData() {
        try {
            val cached = NewsCacheManager.getCachedArticles(requireContext())
            if (cached.isNotEmpty()) {
                distributeHomeArticles(cached)
                binding.progressLoading.visibility = View.GONE
                binding.layoutError.visibility = View.GONE
                updateRepositoryArticles()
            }
        } catch (_: Exception) {
        }
    }

    fun filterByCategory(categorySlug: String?, categoryName: String? = null) {
        currentSearchQuery = null
        val targetSlug = if (categorySlug.isNullOrBlank() || categorySlug == "all") null else categorySlug
        selectedCategorySlug = targetSlug
        currentPage = 1
        hasMorePages = true
        footerLoadingAdapter.setState(loading = false, showNoMore = false)

        if (_binding != null) {
            val lookupSlug = categorySlug ?: "all"
            val pos = categoryAdapter.selectCategoryBySlug(lookupSlug)
            if (pos >= 0) {
                binding.rvCategories.smoothScrollToPosition(pos)
            }

            (activity as? MainActivity)?.highlightDrawerCategoryBySlug(lookupSlug)

            val headerText = if (!categoryName.isNullOrBlank() && lookupSlug != "all") {
                AppPreferences.ui("$categoryName સમાચાર", "$categoryName समाचार", "$categoryName News")
            } else {
                AppPreferences.ui("તાજા સમાચાર ફિડ", "ताज़ा समाचार फ़ीड", "Latest News Feed")
            }
            sectionHeaderAdapter.setTitle(headerText)

            binding.progressLoading.visibility = View.VISIBLE
            binding.layoutError.visibility = View.GONE

            lifecycleScope.launch {
                fetchArticles(selectedCategorySlug, page = 1, isAppend = false)
                binding.progressLoading.visibility = View.GONE
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }

    fun searchArticles(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            filterByCategory("all", AppPreferences.ui("બધા", "सभी", "All"))
            return
        }

        currentSearchQuery = trimmed
        selectedCategorySlug = null
        currentPage = 1
        hasMorePages = true

        heroCarouselAdapter.submitHeroArticles(emptyList())
        topStoriesAdapter.submitArticles(emptyList())
        reelsAdapter.submitReels(emptyList())
        mostReadAdapter.submitArticles(emptyList())
        videosAdapter.submitVideos(emptyList())
        footerLoadingAdapter.setState(loading = false, showNoMore = false)

        sectionHeaderAdapter.setTitle(
            AppPreferences.ui("શોધ પરિણામ: \"$trimmed\"", "खोज परिणाम: \"$trimmed\"", "Results: \"$trimmed\""),
            AppPreferences.ui("પરિણામ", "परिणाम", "Results")
        )
        binding.progressLoading.visibility = View.VISIBLE
        binding.layoutError.visibility = View.GONE

        lifecycleScope.launch {
            fetchArticles(null, page = 1, isAppend = false, query = trimmed)
            binding.progressLoading.visibility = View.GONE
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun loadData(isPullToRefresh: Boolean) {
        if (!isPullToRefresh && articleAdapter.itemCount == 0 && heroArticles.isEmpty()) {
            binding.progressLoading.visibility = View.VISIBLE
        }

        currentPage = 1
        hasMorePages = true
        footerLoadingAdapter.setState(loading = false, showNoMore = false)

        lifecycleScope.launch {
            fetchArticles(selectedCategorySlug, page = 1, isAppend = false, query = currentSearchQuery)
            binding.progressLoading.visibility = View.GONE
            binding.swipeRefresh.isRefreshing = false
        }

        lifecycleScope.launch { fetchCategories() }
        lifecycleScope.launch { fetchBreakingNews() }
        lifecycleScope.launch { fetchBannerAd() }

        if (selectedCategorySlug == null || selectedCategorySlug == "all") {
            lifecycleScope.launch { fetchVideos() }
            lifecycleScope.launch { fetchReels() }
        }
    }

    private fun loadNextPage() {
        if (isLoadingMore || !hasMorePages || binding.progressLoading.visibility == View.VISIBLE) {
            return
        }

        isLoadingMore = true
        footerLoadingAdapter.setState(loading = true, showNoMore = false)

        val nextPage = currentPage + 1
        lifecycleScope.launch {
            fetchArticles(selectedCategorySlug, page = nextPage, isAppend = true, query = currentSearchQuery)
            isLoadingMore = false
            footerLoadingAdapter.setState(loading = false, showNoMore = !hasMorePages && currentFeedArticles.isNotEmpty())
        }
    }

    private suspend fun fetchCategories() {
        try {
            val response = RetrofitClient.apiService.getCategories()
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.data?.categories.orEmpty()
                if (list.isNotEmpty()) {
                    val allCategory = Category(
                        id = "all",
                        name = "All",
                        nameGu = "બધા",
                        nameHi = "सभी",
                        slug = "all"
                    )
                    val fullList = mutableListOf(allCategory).apply { addAll(list) }
                    categoryAdapter.updateCategories(fullList, activeSlug = selectedCategorySlug ?: "all")
                }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun fetchBreakingNews() {
        try {
            val response = RetrofitClient.apiService.getBreakingArticles(isBreaking = true, limit = 6)
            if (response.isSuccessful && response.body()?.success == true) {
                val breaking = response.body()?.data?.articles.orEmpty()
                if (breaking.isNotEmpty()) {
                    breakingArticles = breaking
                    startBreakingRotator()
                } else {
                    breakingHeaderAdapter.submitBreakingArticles(emptyList())
                }
            }
        } catch (_: Exception) {
            breakingHeaderAdapter.submitBreakingArticles(emptyList())
        }
    }

    private suspend fun fetchBannerAd() {
        try {
            val response = RetrofitClient.apiService.getAds()
            if (response.isSuccessful && response.body()?.success == true) {
                val ads = response.body()?.data?.ads.orEmpty()
                val banner = ads.firstOrNull {
                    it.isActive && !it.resolvedImageUrl.isNullOrBlank()
                }
                adBannerAdapter.submitAd(banner)
            }
        } catch (_: Exception) {
            adBannerAdapter.submitAd(null)
        }
    }

    private suspend fun fetchVideos() {
        try {
            val response = RetrofitClient.apiService.getVideos(limit = 12)
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.data?.videos.orEmpty()
                if (list.isNotEmpty()) {
                    currentVideosList = list
                    videosAdapter.submitVideos(list)
                }
            }
        } catch (_: Exception) {
        }
    }

    private suspend fun fetchReels() {
        try {
            val response = RetrofitClient.apiService.getReels()
            if (response.isSuccessful && response.body()?.success == true) {
                val list = response.body()?.data?.reels.orEmpty()
                if (list.isNotEmpty()) {
                    currentReelsList = list
                    reelsAdapter.submitReels(list)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun startBreakingRotator() {
        breakingRotatorJob?.cancel()
        if (breakingArticles.isEmpty() || _binding == null) return

        currentBreakingIndex = 0
        breakingHeaderAdapter.submitBreakingArticles(breakingArticles)

        breakingRotatorJob = lifecycleScope.launch {
            while (isActive && breakingArticles.isNotEmpty()) {
                breakingHeaderAdapter.rotateIndex(currentBreakingIndex)
                delay(4500)
                currentBreakingIndex = (currentBreakingIndex + 1) % breakingArticles.size
            }
        }
    }

    private fun startHeroRotator() {
        heroRotatorJob?.cancel()
        if (heroArticles.size <= 1 || _binding == null) return

        heroRotatorJob = lifecycleScope.launch {
            while (isActive && heroArticles.size > 1) {
                delay(4500)
                heroCarouselAdapter.rotateNext()
            }
        }
    }

    private suspend fun fetchArticles(
        categorySlug: String?,
        page: Int,
        isAppend: Boolean,
        query: String? = null
    ) {
        try {
            val response = RetrofitClient.apiService.getArticles(
                page = page,
                limit = 25,
                categorySlug = if (categorySlug == "all") null else categorySlug,
                query = query,
                sort = "latest"
            )

            if (response.isSuccessful && response.body()?.success == true) {
                val newArticles = response.body()?.data?.articles.orEmpty()

                if (isAppend) {
                    if (newArticles.isNotEmpty()) {
                        currentPage = page
                        val updatedFeed = currentFeedArticles.toMutableList().apply {
                            addAll(newArticles)
                        }
                        currentFeedArticles = updatedFeed
                        articleAdapter.submitList(updatedFeed)
                        updateRepositoryArticles()
                        footerLoadingAdapter.setState(loading = false, showNoMore = false)
                    } else {
                        hasMorePages = false
                        footerLoadingAdapter.setState(loading = false, showNoMore = true)
                    }
                } else {
                    currentPage = 1
                    if (newArticles.isNotEmpty()) {
                        binding.layoutError.visibility = View.GONE

                        if (query.isNullOrBlank() && (categorySlug == null || categorySlug == "all")) {
                            context?.let { ctx -> NewsCacheManager.saveCachedArticles(ctx, newArticles) }
                            distributeHomeArticles(newArticles)
                            if (currentReelsList.isNotEmpty()) reelsAdapter.submitReels(currentReelsList)
                            if (currentVideosList.isNotEmpty()) videosAdapter.submitVideos(currentVideosList)
                        } else if (!query.isNullOrBlank()) {
                            heroCarouselAdapter.submitHeroArticles(emptyList())
                            topStoriesAdapter.submitArticles(emptyList())
                            reelsAdapter.submitReels(emptyList())
                            mostReadAdapter.submitArticles(emptyList())
                            videosAdapter.submitVideos(emptyList())
                            currentFeedArticles = newArticles
                            articleAdapter.submitList(newArticles)
                            sectionHeaderAdapter.setTitle(
                                AppPreferences.ui(
                                    "શોધ પરિણામો: \"$query\" (${newArticles.size})",
                                    "खोज परिणाम: \"$query\" (${newArticles.size})",
                                    "Results: \"$query\" (${newArticles.size})"
                                ),
                                AppPreferences.ui("પરિણામ", "परिणाम", "Results")
                            )
                        } else {
                            topStoriesAdapter.submitArticles(emptyList())
                            reelsAdapter.submitReels(emptyList())
                            mostReadAdapter.submitArticles(emptyList())
                            videosAdapter.submitVideos(emptyList())

                            val leadHero = newArticles.take(1)
                            heroArticles = leadHero
                            heroCarouselAdapter.submitHeroArticles(leadHero)

                            val rest = if (newArticles.size > 1) newArticles.drop(1) else emptyList()
                            currentFeedArticles = rest
                            articleAdapter.submitList(rest)

                            val catName = categoryAdapter.findCategoryNameBySlug(categorySlug)
                                ?: AppPreferences.ui("સમાચાર", "समाचार", "News")
                            sectionHeaderAdapter.setTitle(
                                AppPreferences.ui("$catName સમાચાર", "$catName समाचार", "$catName News"),
                                AppPreferences.ui("કૅટેગરી", "श्रेणी", "Category")
                            )
                        }
                        updateRepositoryArticles()
                        footerLoadingAdapter.setState(loading = false, showNoMore = false)
                    } else {
                        clearAllSections()
                        binding.layoutError.visibility = View.VISIBLE
                        binding.tvErrorMessage.text = if (!query.isNullOrBlank()) {
                            AppPreferences.ui(
                                "\"$query\" માટે કોઈ સમાચાર મળ્યા નથી.",
                                "\"$query\" के लिए कोई समाचार नहीं मिला।",
                                "No articles found for \"$query\"."
                            )
                        } else if (categorySlug != null && categorySlug != "all") {
                            AppPreferences.ui(
                                "આ કૅટેગરીમાં હાલ કોઈ સમાચાર નથી.",
                                "इस श्रेणी में अभी कोई समाचार नहीं है।",
                                "No articles in this category."
                            )
                        } else {
                            getString(R.string.no_articles_found)
                        }
                    }
                }
            } else if (!isAppend) {
                handleInitialLoadError(categorySlug)
            }
        } catch (_: Exception) {
            if (!isAppend) {
                handleInitialLoadError(categorySlug)
            }
        }
    }

    private fun distributeHomeArticles(articles: List<Article>) {
        if (articles.isEmpty()) return

        val hero = articles.take(5)
        heroArticles = hero
        heroCarouselAdapter.submitHeroArticles(hero)
        startHeroRotator()

        val topStories = if (articles.size > 5) articles.subList(5, minOf(13, articles.size)) else emptyList()
        topStoriesList = topStories
        topStoriesAdapter.submitArticles(topStories)

        val mostRead = if (articles.size > 13) articles.subList(13, minOf(17, articles.size)) else emptyList()
        mostReadList = mostRead
        mostReadAdapter.submitArticles(mostRead)

        val feed = if (articles.size > 17) {
            articles.subList(17, articles.size)
        } else if (articles.size > 5) {
            articles.subList(5, articles.size)
        } else {
            articles
        }
        currentFeedArticles = feed
        articleAdapter.submitList(feed)

        sectionHeaderAdapter.setTitle(
            AppPreferences.ui("તાજા સમાચાર ફિડ", "ताज़ा समाचार फ़ीड", "Latest News Feed"),
            AppPreferences.ui("નવીનતમ", "नवीनतम", "Latest")
        )
    }

    private fun clearAllSections() {
        heroRotatorJob?.cancel()
        heroArticles = emptyList()
        topStoriesList = emptyList()
        mostReadList = emptyList()
        currentFeedArticles = emptyList()

        heroCarouselAdapter.submitHeroArticles(emptyList())
        topStoriesAdapter.submitArticles(emptyList())
        reelsAdapter.submitReels(emptyList())
        mostReadAdapter.submitArticles(emptyList())
        videosAdapter.submitVideos(emptyList())
        articleAdapter.submitList(emptyList())
        sectionHeaderAdapter.setTitle(null)
    }

    private fun updateRepositoryArticles() {
        val allArticles = mutableListOf<Article>()
        allArticles.addAll(heroArticles)
        allArticles.addAll(topStoriesList)
        allArticles.addAll(mostReadList)
        allArticles.addAll(currentFeedArticles)
        ArticleRepository.currentArticles = allArticles.distinctBy { it.id }
    }

    private fun handleInitialLoadError(categorySlug: String?) {
        if (categorySlug == null || categorySlug == "all") {
            val fallback = context?.let { NewsCacheManager.getCachedArticles(it) }.orEmpty()
            if (fallback.isNotEmpty()) {
                binding.layoutError.visibility = View.GONE
                distributeHomeArticles(fallback)
                updateRepositoryArticles()
            } else {
                binding.layoutError.visibility = View.VISIBLE
                binding.tvErrorMessage.text = AppPreferences.ui(
                    "સમાચાર લોડ કરી શકાયા નથી. કૃપા કરીને ફરી પ્રયાસ કરો.",
                    "समाचार लोड नहीं हो सके। कृपया पुनः प्रयास करें।",
                    "Failed to load news. Please try again."
                )
            }
        } else {
            clearAllSections()
            binding.layoutError.visibility = View.VISIBLE
            binding.tvErrorMessage.text = AppPreferences.ui(
                "આ કૅટેગરીના સમાચાર મેળવી શકાયા નથી.",
                "इस श्रेणी के समाचार लोड नहीं हो सके।",
                "Could not load articles for this category."
            )
        }
    }

    private fun openInPortal(path: String, title: String) {
        val intent = Intent(requireContext(), WebPortalActivity::class.java).apply {
            putExtra(Constants.EXTRA_WEB_URL, "${Constants.WEB_BASE_URL.trimEnd('/')}$path")
            putExtra(Constants.EXTRA_WEB_TITLE, title)
        }
        startActivity(intent)
    }

    private fun openAdLink(ad: AdvertisementItem) {
        val raw = ad.targetLink ?: return
        try {
            val uri = Uri.parse(raw)
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
        }
    }

    private fun openArticleDetail(article: Article) {
        updateRepositoryArticles()
        val allArticles = ArticleRepository.currentArticles
        ArticleRepository.currentPosition = allArticles.indexOfFirst { it.id == article.id }.coerceAtLeast(0)

        val intent = Intent(requireContext(), ArticleDetailActivity::class.java).apply {
            putExtra("EXTRA_ARTICLE_POSITION", ArticleRepository.currentPosition)
            putExtra(Constants.EXTRA_ARTICLE_ID, article.id)
            putExtra(Constants.EXTRA_ARTICLE_SLUG, article.slug)
            putExtra(Constants.EXTRA_ARTICLE_TITLE, article.displayTitle)
        }
        startActivity(intent)
    }

    private fun openReel(reel: Reel) {
        try {
            val uri = Uri.parse(reel.targetUrl)
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: Exception) {
        }
    }

    private fun openVideo(video: Video) {
        try {
            val yId = video.youtubeId?.trim().orEmpty()
            if (yId.isNotBlank()) {
                val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$yId"))
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$yId"))
                try {
                    startActivity(appIntent)
                } catch (_: Exception) {
                    startActivity(webIntent)
                }
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        breakingRotatorJob?.cancel()
        heroRotatorJob?.cancel()
        _binding = null
    }
}
