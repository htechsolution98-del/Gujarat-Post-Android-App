package com.gujaratpost.app.utils

import com.gujaratpost.app.BuildConfig

object Constants {
    // Primary live production HTTPS API & Website endpoints
    const val CLOUD_PRODUCTION_URL = "https://api.gujaratpost.in/"
    const val PRODUCTION_FALLBACK_URL = "https://gujaratpost.in/"
    const val WEB_BASE_URL = "https://gujaratpost.in/"

    // Optional local development endpoints (explicitly selectable in debug)
    const val LOCAL_EMULATOR_URL = "http://10.0.2.2:5000/"
    const val LOCAL_WIFI_URL = "http://192.168.1.16:5000/"

    // Always default to live cloud production API first so both debug & release APKs fetch live news.
    val DEFAULT_BASE_URL: String
        get() = CLOUD_PRODUCTION_URL

    // Failover candidate list: live API first, then main domain /api/public proxy.
    val CANDIDATE_BASE_URLS: List<String>
        get() = if (BuildConfig.DEBUG) {
            listOf(
                CLOUD_PRODUCTION_URL,
                PRODUCTION_FALLBACK_URL,
                LOCAL_EMULATOR_URL,
                LOCAL_WIFI_URL
            )
        } else {
            listOf(
                CLOUD_PRODUCTION_URL,
                PRODUCTION_FALLBACK_URL
            )
        }

    // Shared Preferences
    const val PREFS_NAME = "gujarat_post_prefs"
    const val KEY_CUSTOM_SERVER_URL = "key_custom_server_url"
    const val KEY_ACTIVE_SERVER_URL = "key_active_server_url"
    const val KEY_SAVED_ARTICLES = "saved_articles_json"

    // Intent extras
    const val EXTRA_ARTICLE_ID = "extra_article_id"
    const val EXTRA_ARTICLE_SLUG = "extra_article_slug"
    const val EXTRA_ARTICLE_TITLE = "extra_article_title"
    const val EXTRA_CATEGORY_SLUG = "extra_category_slug"
    const val EXTRA_CATEGORY_NAME = "extra_category_name"
    const val EXTRA_WEB_URL = "extra_web_url"
    const val EXTRA_WEB_TITLE = "extra_web_title"
}
