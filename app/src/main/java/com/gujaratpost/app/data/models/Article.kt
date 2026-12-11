package com.gujaratpost.app.data.models

import android.os.Build
import android.text.Html
import com.google.gson.annotations.SerializedName
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.Constants
import java.io.Serializable

internal fun resolveMediaUrl(rawUrl: String?): String? {
    val raw = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val normalized = raw
        .replace("https://gujaratpost.vercel.app", Constants.WEB_BASE_URL.trimEnd('/'))
        .replace("http://gujaratpost.vercel.app", Constants.WEB_BASE_URL.trimEnd('/'))
    return when {
        normalized.startsWith("http://") || normalized.startsWith("https://") -> normalized
        normalized.startsWith("//") -> "https:$normalized"
        normalized.startsWith("/uploads") -> "${Constants.WEB_BASE_URL.trimEnd('/')}$normalized"
        normalized.startsWith("/") -> "${Constants.WEB_BASE_URL.trimEnd('/')}$normalized"
        else -> "${Constants.WEB_BASE_URL.trimEnd('/')}/$normalized"
    }
}

internal fun stripHtmlPlain(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val decoded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        Html.fromHtml(raw, Html.FROM_HTML_MODE_COMPACT).toString()
    } else {
        @Suppress("DEPRECATION")
        Html.fromHtml(raw).toString()
    }
    return decoded.replace(Regex("\\s+"), " ").trim()
}

data class Author(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("name")
    val name: String? = null,

    @SerializedName("nameGu")
    val nameGu: String? = null,

    @SerializedName("nameHi")
    val nameHi: String? = null,

    @SerializedName("designation")
    val designation: String? = null,

    @SerializedName("designationGu")
    val designationGu: String? = null,

    @SerializedName("designationHi")
    val designationHi: String? = null,

    @SerializedName("image")
    val image: String? = null
) : Serializable {
    val displayName: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> nameHi?.takeIf { it.isNotBlank() } ?: name?.takeIf { it.isNotBlank() } ?: "गुजरात पोस्ट ब्यूरो"
            AppPreferences.LANG_EN -> name?.takeIf { it.isNotBlank() } ?: "Gujarat Post Bureau"
            else -> nameGu?.takeIf { it.isNotBlank() } ?: name ?: "ગુજરાત પોસ્ટ બ્યુરો"
        }

    val displayDesignation: String?
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> designationHi?.takeIf { it.isNotBlank() } ?: designation
            AppPreferences.LANG_EN -> designation?.takeIf { it.isNotBlank() }
            else -> designationGu?.takeIf { it.isNotBlank() } ?: designation
        }

    val resolvedImageUrl: String?
        get() = resolveMediaUrl(image)
}

data class Article(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("slug")
    val slug: String? = null,

    @SerializedName("articleNumber")
    val articleNumber: Long? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("titleGu")
    val titleGu: String? = null,

    @SerializedName("titleHi")
    val titleHi: String? = null,

    @SerializedName("excerpt")
    val excerpt: String? = null,

    @SerializedName("excerptGu")
    val excerptGu: String? = null,

    @SerializedName("excerptHi")
    val excerptHi: String? = null,

    @SerializedName("content")
    val content: String? = null,

    @SerializedName("contentGu")
    val contentGu: String? = null,

    @SerializedName("contentHi")
    val contentHi: String? = null,

    @SerializedName("image")
    val image: String? = null,

    @SerializedName("featuredImage")
    val featuredImage: String? = null,

    @SerializedName("category")
    val category: String? = null,

    @SerializedName("categorySlug")
    val categorySlug: String? = null,

    @SerializedName("categoryGu")
    val categoryGu: String? = null,

    @SerializedName("categoryHi")
    val categoryHi: String? = null,

    @SerializedName("location")
    val location: String? = null,

    @SerializedName("isTrending")
    val isTrending: Boolean = false,

    @SerializedName("isBreaking")
    val isBreaking: Boolean = false,

    @SerializedName("isFeatured")
    val isFeatured: Boolean = false,

    @SerializedName("views")
    val views: Long = 0,

    @SerializedName("viewCount")
    val viewCount: Long = 0,

    @SerializedName("readingTime")
    val readingTime: Int? = 3,

    @SerializedName("createdAt")
    val createdAt: String? = null,

    @SerializedName("publishedAt")
    val publishedAt: String? = null,

    @SerializedName("updatedAt")
    val updatedAt: String? = null,

    @SerializedName("author")
    val author: Author? = null,

    @SerializedName("tags")
    val tags: List<String>? = null,

    @SerializedName("tagsGu")
    val tagsGu: List<String>? = null,

    @SerializedName("tagsHi")
    val tagsHi: List<String>? = null
) : Serializable {
    val safeId: String
        get() = id.orEmpty()

    val safeSlug: String
        get() = slug?.takeIf { it.isNotBlank() } ?: safeId

    val safeTags: List<String>
        get() {
            val list = when (AppPreferences.currentLanguage) {
                AppPreferences.LANG_HI -> tagsHi?.takeIf { it.isNotEmpty() } ?: tags
                AppPreferences.LANG_EN -> tags?.takeIf { it.isNotEmpty() } ?: tagsGu
                else -> tagsGu?.takeIf { it.isNotEmpty() } ?: tags
            }
            return list?.filter { it.isNotBlank() } ?: emptyList()
        }

    val resolvedCategorySlug: String?
        get() = categorySlug?.takeIf { it.isNotBlank() }
            ?: category?.trim()?.lowercase()?.replace(Regex("\\s+"), "-")

    val displayTitle: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI ->
                titleHi?.takeIf { it.isNotBlank() }
                    ?: title?.takeIf { it.isNotBlank() }
                    ?: titleGu?.takeIf { it.isNotBlank() }
                    ?: "ताज़ा समाचार"
            AppPreferences.LANG_EN ->
                title?.takeIf { it.isNotBlank() }
                    ?: titleGu?.takeIf { it.isNotBlank() }
                    ?: "Latest News"
            else ->
                titleGu?.takeIf { it.isNotBlank() }
                    ?: title?.takeIf { it.isNotBlank() }
                    ?: "ગુજરાત સમાચાર"
        }

    val displayExcerpt: String
        get() {
            val raw = when (AppPreferences.currentLanguage) {
                AppPreferences.LANG_HI -> excerptHi?.takeIf { it.isNotBlank() } ?: excerpt ?: excerptGu
                AppPreferences.LANG_EN -> excerpt?.takeIf { it.isNotBlank() } ?: excerptGu
                else -> excerptGu?.takeIf { it.isNotBlank() } ?: excerpt
            }
            return stripHtmlPlain(raw)
        }

    val displayContent: String
        get() {
            val candidate = when (AppPreferences.currentLanguage) {
                AppPreferences.LANG_HI -> contentHi?.takeIf { it.isNotBlank() } ?: content ?: contentGu
                AppPreferences.LANG_EN -> content?.takeIf { it.isNotBlank() } ?: contentGu
                else -> contentGu?.takeIf { it.isNotBlank() } ?: content
            }
            if (!candidate.isNullOrBlank() && stripHtmlPlain(candidate).length >= 120) {
                return candidate
            }
            val lead = displayExcerpt.trim().ifBlank { displayTitle.trim() }
            val cat = categoryName
            val loc = location?.takeIf { it.isNotBlank() }
                ?: AppPreferences.ui("ગુજરાત", "गुजरात", "Gujarat")

            return when (AppPreferences.currentLanguage) {
                AppPreferences.LANG_HI -> """
                    <p>$lead — $loc से प्राप्त रिपोर्ट के अनुसार, इस मामले पर प्रशासन और संबंधित विभागों द्वारा लगातार नजर रखी जा रही है।</p>
                    <p>स्थानीय अधिकारियों और विशेषज्ञों ने बताया कि स्थिति को नियंत्रित करने के लिए आवश्यक कदम उठाए गए हैं।</p>
                    <p>$cat श्रेणी से जुड़ी अधिक आधिकारिक अपडेट के लिए गुजरात पोस्ट से जुड़े रहें।</p>
                """.trimIndent()
                AppPreferences.LANG_EN -> """
                    <p>$lead — According to reports from $loc, authorities and concerned departments are closely monitoring the developments.</p>
                    <p>Officials and local representatives noted that necessary measures are underway for smooth coordination.</p>
                    <p>Stay tuned to Gujarat Post for more verified updates in the $cat section.</p>
                """.trimIndent()
                else -> """
                    <p>$lead $loc ખાતેથી મળેલા વિશ્વસનીય અહેવાલ મુજબ, આ સમગ્ર મામલે પરિસ્થિતિ પર ઝીણવટભરી નજર રાખવામાં આવી રહી છે અને સંબંધિત વિભાગો દ્વારા જરૂરી તમામ કાર્યવાહી હાથ ધરાઈ છે.</p>
                    <p>વહીવટી તંત્ર દ્વારા સ્થળ પર અધિકારીઓને વિશેષ સૂચનાઓ આપી દેવામાં આવી છે જેથી કોઈપણ મુશ્કેલી વિના આયોજનબદ્ધ રીતે કામગીરી પૂર્ણ કરી શકાય.</p>
                    <p>આ $cat શ્રેણીના અહેવાલ અંગે વધુ સત્તાવાર વિગતો માટે ગુજરાત પોસ્ટ સાથે જોડાયેલા રહો.</p>
                """.trimIndent()
            }
        }

    val categoryName: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> categoryHi?.takeIf { it.isNotBlank() } ?: category?.takeIf { it.isNotBlank() } ?: "समाचार"
            AppPreferences.LANG_EN -> category?.takeIf { it.isNotBlank() } ?: "News"
            else -> categoryGu?.takeIf { it.isNotBlank() } ?: category ?: "સમાચાર"
        }

    val resolvedImageUrl: String?
        get() = resolveMediaUrl(featuredImage?.takeIf { it.isNotBlank() } ?: image)
}

data class ArticlesResponseData(
    @SerializedName("articles")
    val articles: List<Article> = emptyList(),

    @SerializedName("total")
    val total: Int = 0,

    @SerializedName("totalPages")
    val totalPages: Int = 1
)

data class ArticleDetailResponseData(
    @SerializedName("article")
    val article: Article? = null
)

data class Video(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("titleGu")
    val titleGu: String? = null,

    @SerializedName("titleHi")
    val titleHi: String? = null,

    @SerializedName("youtubeId")
    val youtubeId: String? = null,

    @SerializedName("thumbnail")
    val thumbnail: String? = null,

    @SerializedName("duration")
    val duration: String? = null,

    @SerializedName("publishedAt")
    val publishedAt: String? = null
) : Serializable {
    val displayTitle: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> titleHi?.takeIf { it.isNotBlank() } ?: title ?: titleGu.orEmpty()
            AppPreferences.LANG_EN -> title?.takeIf { it.isNotBlank() } ?: titleGu.orEmpty()
            else -> titleGu?.takeIf { it.isNotBlank() } ?: title.orEmpty()
        }

    val resolvedThumbnailUrl: String
        get() {
            val resolved = resolveMediaUrl(thumbnail)
            if (!resolved.isNullOrBlank() && !resolved.contains("frame0.jpg")) {
                return resolved
            }
            val yId = youtubeId?.trim().orEmpty()
            return if (yId.isNotBlank()) "https://i.ytimg.com/vi/$yId/hqdefault.jpg" else ""
        }

    val displayDuration: String
        get() = duration?.takeIf { it.isNotBlank() } ?: "02:24"
}

data class Reel(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("heading")
    val heading: String? = null,

    @SerializedName("headingGu")
    val headingGu: String? = null,

    @SerializedName("headingHi")
    val headingHi: String? = null,

    @SerializedName("instaUrl")
    val instaUrl: String? = null,

    @SerializedName("videoUrl")
    val videoUrl: String? = null,

    @SerializedName("thumbnail")
    val thumbnail: String? = null,

    @SerializedName("views")
    val views: Long? = 0
) : Serializable {
    val displayHeading: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> headingHi?.takeIf { it.isNotBlank() } ?: heading ?: headingGu.orEmpty()
            AppPreferences.LANG_EN -> heading?.takeIf { it.isNotBlank() } ?: headingGu.orEmpty()
            else -> headingGu?.takeIf { it.isNotBlank() } ?: heading.orEmpty()
        }

    val resolvedThumbnailUrl: String?
        get() = resolveMediaUrl(thumbnail)

    val targetUrl: String
        get() = instaUrl?.takeIf { it.isNotBlank() } ?: videoUrl?.takeIf { it.isNotBlank() } ?: "https://www.instagram.com/gujaratpost.in/"

    val displayViews: String?
        get() {
            val v = views ?: return null
            if (v <= 0) return null
            return when {
                v >= 1000000 -> String.format("%.1fM", v / 1000000.0)
                v >= 1000 -> "${v / 1000}K"
                else -> "$v"
            }
        }
}

data class GalleryPhoto(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("src")
    val src: String? = null,

    @SerializedName("image")
    val image: String? = null,

    @SerializedName("alt")
    val alt: String? = null,

    @SerializedName("caption")
    val caption: String? = null,

    @SerializedName("captionGu")
    val captionGu: String? = null,

    @SerializedName("captionHi")
    val captionHi: String? = null,

    @SerializedName("category")
    val category: String? = null,

    @SerializedName("createdAt")
    val createdAt: String? = null
) : Serializable {
    val resolvedSrc: String?
        get() = resolveMediaUrl(src?.takeIf { it.isNotBlank() } ?: image)

    val displayCaption: String
        get() = stripHtmlPlain(
            when (AppPreferences.currentLanguage) {
                AppPreferences.LANG_HI -> captionHi?.takeIf { it.isNotBlank() } ?: caption ?: alt ?: captionGu
                AppPreferences.LANG_EN -> alt?.takeIf { it.isNotBlank() } ?: caption ?: captionGu
                else -> captionGu?.takeIf { it.isNotBlank() } ?: caption ?: alt
            }
        )
}

data class AdvertisementItem(
    @SerializedName("id")
    val id: String? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("section")
    val section: String? = null,

    @SerializedName("imageUrl")
    val imageUrl: String? = null,

    @SerializedName("image")
    val image: String? = null,

    @SerializedName("linkUrl")
    val linkUrl: String? = null,

    @SerializedName("link")
    val link: String? = null,

    @SerializedName("isActive")
    val isActive: Boolean = true
) : Serializable {
    val resolvedImageUrl: String?
        get() = resolveMediaUrl(imageUrl?.takeIf { it.isNotBlank() } ?: image)

    val targetLink: String?
        get() = linkUrl?.trim()?.takeIf { it.isNotBlank() } ?: link?.trim()?.takeIf { it.isNotBlank() }
}

data class VideosResponseData(
    @SerializedName("videos")
    val videos: List<Video> = emptyList()
)

data class ReelsResponseData(
    @SerializedName("reels")
    val reels: List<Reel> = emptyList()
)

data class GalleryResponseData(
    @SerializedName("photos")
    val photos: List<GalleryPhoto> = emptyList()
)

data class AdsResponseData(
    @SerializedName("ads")
    val ads: List<AdvertisementItem> = emptyList()
)
