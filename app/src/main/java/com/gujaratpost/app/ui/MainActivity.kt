package com.gujaratpost.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.gujaratpost.app.R
import com.gujaratpost.app.data.api.RetrofitClient
import com.gujaratpost.app.databinding.ActivityMainBinding
import com.gujaratpost.app.ui.gallery.GalleryActivity
import com.gujaratpost.app.ui.home.HomeFragment
import com.gujaratpost.app.ui.portal.WebPortalActivity
import com.gujaratpost.app.ui.saved.SavedArticlesFragment
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.Constants
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val homeFragment by lazy { HomeFragment() }
    private val savedArticlesFragment by lazy { SavedArticlesFragment() }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_GujaratPost)
        super.onCreate(savedInstanceState)
        RetrofitClient.initFromPreferences(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            replaceFragment(homeFragment)
        }

        setupTopToolbar()
        setupInlineSearch()
        setupNavigationDrawer()
        applyLocalizedChrome()
    }

    private fun setupTopToolbar() {
        binding.btnHamburger.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        binding.btnLangToggle.setOnClickListener {
            showLanguagePickerDialog()
        }

        binding.btnSearch.setOnClickListener {
            openInlineSearch()
        }
    }

    private fun applyLocalizedChrome() {
        binding.btnLangToggle.text = AppPreferences.getLanguageShortBadge()
        binding.etInlineSearch.hint = AppPreferences.ui(
            "સમાચાર શોધો... (Search news)",
            "समाचार खोजें... (Search news)",
            "Search news..."
        )
        updateDrawerLabels()
    }

    private fun updateDrawerLabels() {
        val nav = binding.navDrawer
        nav.menuDrawerHome.text = AppPreferences.ui("મુખ્ય (Home)", "होम (Home)", "Home")
        nav.menuDrawerGujarat.text = AppPreferences.ui("ગુજરાત (Gujarat)", "गुजरात (Gujarat)", "Gujarat")
        nav.menuDrawerNational.text = AppPreferences.ui("ભારત (National)", "भारत (National)", "India / National")
        nav.menuDrawerWorld.text = AppPreferences.ui("વિશ્વ (World)", "विश्व (World)", "World")
        nav.menuDrawerEntertainment.text = AppPreferences.ui("મનોરંજન (Entertainment)", "मनोरंजन (Entertainment)", "Entertainment")
        nav.menuDrawerPopular.text = AppPreferences.ui("ટ્રેન્ડિંગ સમાચાર", "ट्रेंडिंग समाचार", "Popular Stories")
        nav.menuDrawerGallery.text = AppPreferences.ui("ફોટો ગેલેરી", "फोटो गैलरी", "Photo Gallery")
        nav.menuDrawerPolitics.text = AppPreferences.ui("રાજકારણ (Politics)", "राजनीति (Politics)", "Politics")
        nav.menuDrawerFactcheck.text = AppPreferences.ui("ફેક્ટ ચેક (Fact Check)", "फैक्ट चेक (Fact Check)", "Fact Check")

        nav.tvDrawerCitiesHeading.text = AppPreferences.ui("ગુજરાતના શહેરો", "गुजरात के शहर", "GUJARAT CITIES")
        nav.menuDrawerAhmedabad.text = AppPreferences.ui("અમદાવાદ", "अहमदाबाद", "Ahmedabad")
        nav.menuDrawerSurat.text = AppPreferences.ui("સુરત", "सूरत", "Surat")
        nav.menuDrawerRajkot.text = AppPreferences.ui("રાજકોટ", "राजकोट", "Rajkot")
        nav.menuDrawerVadodara.text = AppPreferences.ui("વડોદરા", "वडोदरा", "Vadodara")
        nav.menuDrawerGandhinagar.text = AppPreferences.ui("ગાંધીનગર", "गांधीनगर", "Gandhinagar")

        nav.tvDrawerFeaturesHeading.text = AppPreferences.ui("વિશેષ વિભાગો", "विशेष अनुभाग", "SPECIAL SECTIONS")
        nav.menuDrawerEpaper.text = AppPreferences.ui("📰 ઈ-પેપર (E-Paper)", "📰 ई-पेपर (E-Paper)", "📰 E-Paper")
        nav.menuDrawerNewsBrief.text = AppPreferences.ui("⚡ ન્યૂઝ બ્રીફ", "⚡ न्यूज़ ब्रीफ", "⚡ News Brief")
        nav.menuDrawerShortsWatch.text = AppPreferences.ui("🎬 વીડિયો અને શોર્ટ્સ", "🎬 वीडियो और शॉर्ट्स", "🎬 Videos & Shorts")
        nav.menuDrawerAqi.text = AppPreferences.ui("🌤️ હવામાન અને AQI", "🌤️ मौसम और AQI", "🌤️ Weather & AQI")

        nav.tvDrawerTheme.text = AppPreferences.ui("🌙 થીમ (ડાર્ક / લાઇટ)", "🌙 थीम (डार्क / लाइट)", "🌙 Theme (Dark / Light)")
        nav.tvDrawerSettings.text = AppPreferences.ui("સેટિંગ્સ (Server / Lang)", "सेटिंग्स (Server / Lang)", "Settings (Server / Lang)")
        nav.menuDrawerAbout.text = AppPreferences.ui("અમારા વિશે (About Us)", "हमारे बारे में (About Us)", "About Us & Policy")
        nav.menuDrawerContact.text = AppPreferences.ui("સંપર્ક કરો (Contact Us)", "संपर्क करें (Contact Us)", "Contact Us")
    }

    private fun showLanguagePickerDialog() {
        val labels = arrayOf("ગુજરાતી (Gujarati)", "हिन्दी (Hindi)", "English")
        val codes = arrayOf(AppPreferences.LANG_GU, AppPreferences.LANG_HI, AppPreferences.LANG_EN)
        val checked = codes.indexOf(AppPreferences.currentLanguage).coerceAtLeast(0)

        MaterialAlertDialogBuilder(this)
            .setTitle(AppPreferences.ui("ભાષા પસંદ કરો", "भाषा चुनें", "Select Language"))
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                dialog.dismiss()
                val chosen = codes[which]
                if (chosen != AppPreferences.currentLanguage) {
                    AppPreferences.setLanguage(this, chosen)
                    applyLocalizedChrome()
                    homeFragment.onLanguageChanged()
                    Toast.makeText(
                        this,
                        "${AppPreferences.getLanguageDisplayName()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(AppPreferences.ui("બંધ કરો", "बंद करें", "Close"), null)
            .show()
    }

    private fun setupInlineSearch() {
        binding.btnCloseSearch.setOnClickListener {
            closeInlineSearch()
        }

        binding.btnExecuteSearch.setOnClickListener {
            executeSearch()
        }

        var searchDebounceJob: Job? = null
        binding.etInlineSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = s?.toString()?.trim().orEmpty()
                searchDebounceJob?.cancel()
                if (q.length >= 2) {
                    searchDebounceJob = this@MainActivity.lifecycleScope.launch {
                        delay(450)
                        if (binding.layoutSearchInline.visibility == View.VISIBLE) {
                            replaceFragment(homeFragment)
                            homeFragment.searchArticles(q)
                        }
                    }
                }
            }
        })

        binding.etInlineSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                executeSearch()
                true
            } else {
                false
            }
        }
    }

    private fun openInlineSearch() {
        binding.layoutNormalHeader.visibility = View.GONE
        binding.layoutSearchInline.visibility = View.VISIBLE
        binding.etInlineSearch.requestFocus()

        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(binding.etInlineSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeInlineSearch() {
        binding.etInlineSearch.text.clear()
        binding.layoutSearchInline.visibility = View.GONE
        binding.layoutNormalHeader.visibility = View.VISIBLE

        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.etInlineSearch.windowToken, 0)

        highlightDrawerCategoryBySlug("all")
        replaceFragment(homeFragment)
        homeFragment.filterByCategory("all", AppPreferences.ui("બધા", "सभी", "All"))
    }

    private fun executeSearch() {
        val query = binding.etInlineSearch.text.toString().trim()
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.etInlineSearch.windowToken, 0)

        if (query.isNotBlank()) {
            replaceFragment(homeFragment)
            homeFragment.searchArticles(query)
        }
    }

    private val drawerMenuItems by lazy {
        listOf(
            binding.navDrawer.menuDrawerHome,
            binding.navDrawer.menuDrawerGujarat,
            binding.navDrawer.menuDrawerNational,
            binding.navDrawer.menuDrawerWorld,
            binding.navDrawer.menuDrawerEntertainment,
            binding.navDrawer.menuDrawerPopular,
            binding.navDrawer.menuDrawerGallery,
            binding.navDrawer.menuDrawerPolitics,
            binding.navDrawer.menuDrawerFactcheck,
            binding.navDrawer.menuDrawerAhmedabad,
            binding.navDrawer.menuDrawerSurat,
            binding.navDrawer.menuDrawerRajkot,
            binding.navDrawer.menuDrawerVadodara,
            binding.navDrawer.menuDrawerGandhinagar
        )
    }

    private fun selectDrawerCategory(selectedView: android.widget.TextView, slug: String, label: String) {
        highlightDrawerItem(selectedView)
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        replaceFragment(homeFragment)
        homeFragment.filterByCategory(slug, label)
    }

    private fun highlightDrawerItem(targetView: android.widget.TextView?) {
        for (item in drawerMenuItems) {
            if (item == targetView) {
                item.setTextColor(android.graphics.Color.parseColor("#E53935"))
                item.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                item.setTextColor(android.graphics.Color.WHITE)
                item.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
        }
    }

    fun highlightDrawerCategoryBySlug(slug: String?) {
        val targetSlug = if (slug.isNullOrBlank() || slug == "all") "all" else slug.lowercase().trim()
        val targetView = when {
            targetSlug == "all" -> binding.navDrawer.menuDrawerHome
            targetSlug == "ahmedabad" -> binding.navDrawer.menuDrawerAhmedabad
            targetSlug == "surat" -> binding.navDrawer.menuDrawerSurat
            targetSlug == "rajkot" -> binding.navDrawer.menuDrawerRajkot
            targetSlug == "vadodara" -> binding.navDrawer.menuDrawerVadodara
            targetSlug == "gandhinagar" -> binding.navDrawer.menuDrawerGandhinagar
            targetSlug.contains("gujarat") -> binding.navDrawer.menuDrawerGujarat
            targetSlug.contains("national") || targetSlug.contains("bharat") -> binding.navDrawer.menuDrawerNational
            targetSlug.contains("world") || targetSlug.contains("international") -> binding.navDrawer.menuDrawerWorld
            targetSlug.contains("entertainment") -> binding.navDrawer.menuDrawerEntertainment
            targetSlug.contains("popular") || targetSlug.contains("trending") -> binding.navDrawer.menuDrawerPopular
            targetSlug.contains("gallery") || targetSlug.contains("video") -> binding.navDrawer.menuDrawerGallery
            targetSlug.contains("politics") -> binding.navDrawer.menuDrawerPolitics
            targetSlug.contains("fact") -> binding.navDrawer.menuDrawerFactcheck
            else -> null
        }
        highlightDrawerItem(targetView)
    }

    private fun openPortal(path: String, title: String) {
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        val intent = Intent(this, WebPortalActivity::class.java).apply {
            putExtra(Constants.EXTRA_WEB_URL, "${Constants.WEB_BASE_URL.trimEnd('/')}$path")
            putExtra(Constants.EXTRA_WEB_TITLE, title)
        }
        startActivity(intent)
    }

    private fun setupNavigationDrawer() {
        val nav = binding.navDrawer
        nav.btnCloseDrawer.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }

        nav.menuDrawerHome.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerHome, "all", AppPreferences.ui("બધા", "सभी", "All"))
        }
        nav.menuDrawerGujarat.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerGujarat, "gujarat", AppPreferences.ui("ગુજરાત", "गुजरात", "Gujarat"))
        }
        nav.menuDrawerNational.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerNational, "national", AppPreferences.ui("ભારત", "भारत", "India"))
        }
        nav.menuDrawerWorld.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerWorld, "world", AppPreferences.ui("વિશ્વ", "विश्व", "World"))
        }
        nav.menuDrawerEntertainment.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerEntertainment, "entertainment", AppPreferences.ui("મનોરંજન", "मनोरंजन", "Entertainment"))
        }
        nav.menuDrawerPopular.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerPopular, "trending", AppPreferences.ui("ટ્રેન્ડિંગ", "ट्रेंडिंग", "Trending"))
        }
        nav.menuDrawerGallery.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, GalleryActivity::class.java))
        }
        nav.menuDrawerPolitics.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerPolitics, "politics", AppPreferences.ui("રાજકારણ", "राजनीति", "Politics"))
        }
        nav.menuDrawerFactcheck.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerFactcheck, "fact-check", AppPreferences.ui("ફેક્ટ ચેક", "फैक्ट चेक", "Fact Check"))
        }

        // Cities
        nav.menuDrawerAhmedabad.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerAhmedabad, "ahmedabad", AppPreferences.ui("અમદાવાદ", "अहमदाबाद", "Ahmedabad"))
        }
        nav.menuDrawerSurat.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerSurat, "surat", AppPreferences.ui("સુરત", "सूरत", "Surat"))
        }
        nav.menuDrawerRajkot.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerRajkot, "rajkot", AppPreferences.ui("રાજકોટ", "राजकोट", "Rajkot"))
        }
        nav.menuDrawerVadodara.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerVadodara, "vadodara", AppPreferences.ui("વડોદરા", "वडोदरा", "Vadodara"))
        }
        nav.menuDrawerGandhinagar.setOnClickListener {
            selectDrawerCategory(nav.menuDrawerGandhinagar, "gandhinagar", AppPreferences.ui("ગાંધીનગર", "गांधीनगर", "Gandhinagar"))
        }

        // Portal sections
        nav.menuDrawerEpaper.setOnClickListener {
            openPortal("/epaper", AppPreferences.ui("ઈ-પેપર", "ई-पेपर", "E-Paper"))
        }
        nav.menuDrawerNewsBrief.setOnClickListener {
            openPortal("/news-brief", AppPreferences.ui("ન્યૂઝ બ્રીફ", "न्यूज़ ब्रीफ", "News Brief"))
        }
        nav.menuDrawerShortsWatch.setOnClickListener {
            openPortal("/watch", AppPreferences.ui("વીડિયો અને શોર્ટ્સ", "वीडियो और शॉर्ट्स", "Watch Videos"))
        }
        nav.menuDrawerAqi.setOnClickListener {
            openPortal("/aqi", AppPreferences.ui("હવામાન અને AQI", "मौसम और AQI", "Weather & AQI"))
        }

        nav.menuDrawerSaved.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            replaceFragment(savedArticlesFragment)
        }

        nav.menuDrawerTheme.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            showThemePickerDialog()
        }

        nav.menuDrawerSettings.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            showSettingsOptionsDialog()
        }

        nav.menuDrawerAbout.setOnClickListener {
            openPortal("/about", AppPreferences.ui("અમારા વિશે", "हमारे बारे में", "About Us"))
        }
        nav.menuDrawerContact.setOnClickListener {
            openPortal("/contact", AppPreferences.ui("સંપર્ક કરો", "संपर्क करें", "Contact Us"))
        }
    }

    private fun showThemePickerDialog() {
        val options = arrayOf(
            AppPreferences.ui("સિસ્ટમ મુજબ (Auto)", "सिस्टम अनुसार (Auto)", "Follow System"),
            AppPreferences.ui("લાઇટ મોડ (Light)", "लाइट मोड (Light)", "Light Mode"),
            AppPreferences.ui("ડાર્ક મોડ (Dark)", "डार्क मोड (Dark)", "Dark Mode")
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(AppPreferences.ui("થીમ પસંદ કરો", "थीम चुनें", "Choose Theme"))
            .setSingleChoiceItems(options, AppPreferences.themeMode) { dialog, which ->
                dialog.dismiss()
                AppPreferences.setThemeMode(this, which)
            }
            .setNegativeButton(AppPreferences.ui("બંધ કરો", "बंद करें", "Close"), null)
            .show()
    }

    private fun showSettingsOptionsDialog() {
        val options = arrayOf(
            AppPreferences.ui("🌐 ભાષા બદલો (${AppPreferences.getLanguageDisplayName()})", "🌐 भाषा बदलें (${AppPreferences.getLanguageDisplayName()})", "🌐 Language (${AppPreferences.getLanguageDisplayName()})"),
            AppPreferences.ui("🌙 થીમ (Dark / Light)", "🌙 थीम (Dark / Light)", "🌙 Theme (Dark / Light)"),
            AppPreferences.ui("⚡ API સર્વર સેટિંગ્સ", "⚡ API सर्वर सेटिंग्स", "⚡ API Server Settings")
        )
        MaterialAlertDialogBuilder(this)
            .setTitle(AppPreferences.ui("સેટિંગ્સ", "सेटिंग्स", "Settings"))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showLanguagePickerDialog()
                    1 -> showThemePickerDialog()
                    2 -> showServerSettingsDialog()
                }
            }
            .setNegativeButton(AppPreferences.ui("બંધ કરો", "बंद करें", "Close"), null)
            .show()
    }

    private fun showServerSettingsDialog() {
        val servers = arrayOf(
            "⚡ Live Production API (api.gujaratpost.in)",
            "🌐 Main Website API (gujaratpost.in)",
            "🏠 Local Wi-Fi (192.168.1.16:5000)",
            "📱 Android Emulator (10.0.2.2:5000)",
            "✏️ Custom Server IP / URL"
        )
        val serverUrls = arrayOf(
            Constants.CLOUD_PRODUCTION_URL,
            Constants.PRODUCTION_FALLBACK_URL,
            Constants.LOCAL_WIFI_URL,
            Constants.LOCAL_EMULATOR_URL,
            ""
        )

        var selectedIndex = 0
        val current = RetrofitClient.activeApiBaseUrl
        for (i in serverUrls.indices) {
            if (serverUrls[i].isNotBlank() && current.contains(serverUrls[i].removeSuffix("/"))) {
                selectedIndex = i
                break
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(AppPreferences.ui("API સર્વર સેટિંગ્સ", "API सर्वर सेटिंग्स", "API Server Settings"))
            .setSingleChoiceItems(servers, selectedIndex) { dialog, which ->
                dialog.dismiss()
                if (which == 4) {
                    showCustomServerInputDialog()
                } else {
                    val chosen = serverUrls[which]
                    RetrofitClient.updateBaseUrl(chosen, this)
                    Toast.makeText(this, "Connected: $chosen", Toast.LENGTH_SHORT).show()
                    homeFragment.reloadCurrentFeed()
                }
            }
            .setNegativeButton(AppPreferences.ui("બંધ કરો", "बंद करें", "Close"), null)
            .show()
    }

    private fun showCustomServerInputDialog() {
        val input = android.widget.EditText(this).apply {
            hint = "https://api.gujaratpost.in/"
            setText(RetrofitClient.activeApiBaseUrl)
            setSelection(text.length)
        }
        val container = android.widget.FrameLayout(this).apply {
            setPadding(48, 24, 48, 24)
            addView(input)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Custom Server URL")
            .setView(container)
            .setPositiveButton(AppPreferences.ui("સેવ કરો", "सेव करें", "Save")) { _, _ ->
                val entered = input.text.toString().trim()
                if (entered.isNotBlank()) {
                    RetrofitClient.updateBaseUrl(entered, this)
                    Toast.makeText(this, "Updated: $entered", Toast.LENGTH_SHORT).show()
                    homeFragment.reloadCurrentFeed()
                }
            }
            .setNegativeButton(AppPreferences.ui("રદ કરો", "रद्द करें", "Cancel"), null)
            .show()
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.layoutSearchInline.visibility == View.VISIBLE) {
            closeInlineSearch()
        } else if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }
}
