package com.gujaratpost.app.ui.detail

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.gujaratpost.app.R
import com.gujaratpost.app.data.models.Article
import com.gujaratpost.app.databinding.ItemArticleDetailPageBinding
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.DateFormatter

class ArticlePagerAdapter(
    initialArticles: List<Article>,
    private val onRelatedArticleClick: (Article) -> Unit = {}
) : RecyclerView.Adapter<ArticlePagerAdapter.ArticlePageViewHolder>() {

    companion object {
        const val PAYLOAD_CONTENT_UPDATE = "PAYLOAD_CONTENT_UPDATE"
        const val PAYLOAD_RELATED_UPDATE = "PAYLOAD_RELATED_UPDATE"
    }

    private val articles = initialArticles.toMutableList()
    private val relatedMap = mutableMapOf<String, List<Article>>()

    fun updateArticleAt(position: Int, fullArticle: Article) {
        if (position in 0 until articles.size) {
            articles[position] = fullArticle
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                try {
                    notifyItemChanged(position, PAYLOAD_CONTENT_UPDATE)
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun updateRelatedAt(position: Int, articleIdOrSlug: String, related: List<Article>) {
        if (articleIdOrSlug.isBlank()) return
        relatedMap[articleIdOrSlug] = related
        if (position in 0 until articles.size) {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                try {
                    notifyItemChanged(position, PAYLOAD_RELATED_UPDATE)
                } catch (_: Throwable) {
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArticlePageViewHolder {
        val binding = ItemArticleDetailPageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ArticlePageViewHolder(binding, parent.context)
    }

    override fun onBindViewHolder(holder: ArticlePageViewHolder, position: Int) {
        holder.bind(articles[position])
    }

    override fun onBindViewHolder(
        holder: ArticlePageViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.contains(PAYLOAD_CONTENT_UPDATE)) {
            holder.updateContentOnly(articles[position])
        } else if (payloads.contains(PAYLOAD_RELATED_UPDATE)) {
            holder.bindRelated(articles[position])
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    override fun onViewRecycled(holder: ArticlePageViewHolder) {
        super.onViewRecycled(holder)
        holder.clear()
    }

    override fun getItemCount(): Int = articles.size

    inner class ArticlePageViewHolder(
        private val binding: ItemArticleDetailPageBinding,
        private val context: Context
    ) : RecyclerView.ViewHolder(binding.root) {

        fun clear() {
            try {
                Glide.with(context).clear(binding.ivPageImage)
                Glide.with(context).clear(binding.ivPageAuthorAvatar)
            } catch (_: Throwable) {
            }
        }

        fun updateContentOnly(article: Article) {
            try {
                val currentScrollY = binding.root.scrollY

                val rawContent = article.displayContent.trim()
                val hasHtml = rawContent.contains("<p>", ignoreCase = true) ||
                    rawContent.contains("<br", ignoreCase = true) ||
                    rawContent.contains("<div>", ignoreCase = true) ||
                    rawContent.contains("<span>", ignoreCase = true)

                val formatted = if (hasHtml) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        Html.fromHtml(rawContent, Html.FROM_HTML_MODE_COMPACT)
                    } else {
                        @Suppress("DEPRECATION")
                        Html.fromHtml(rawContent)
                    }
                } else {
                    rawContent
                }
                binding.tvPageContent.text = formatted
                binding.tvPageContent.textSize = AppPreferences.getReaderBodyTextSizeSp()

                val excerpt = article.displayExcerpt.trim()
                if (excerpt.isNotBlank() && excerpt != rawContent && excerpt != article.displayTitle.trim()) {
                    binding.layoutPageExcerpt.visibility = View.VISIBLE
                    binding.tvPageExcerpt.text = excerpt
                    binding.tvPageExcerpt.textSize = AppPreferences.getReaderExcerptTextSizeSp()
                } else {
                    binding.layoutPageExcerpt.visibility = View.GONE
                }

                bindTags(article)
                bindMeta(article)
                bindRelated(article)

                if (currentScrollY > 0) {
                    binding.root.post { binding.root.scrollY = currentScrollY }
                }
            } catch (e: Throwable) {
                android.util.Log.e("ArticlePagerAdapter", "Error in updateContentOnly", e)
            }
        }

        private fun bindMeta(article: Article) {
            val loc = article.location?.trim().orEmpty()
            if (loc.isNotBlank()) {
                binding.tvPageLocation.visibility = View.VISIBLE
                binding.tvPageLocation.text = "📍 $loc"
            } else {
                binding.tvPageLocation.visibility = View.GONE
            }
            val rTime = article.readingTime ?: 3
            binding.tvPageReadingTime.visibility = View.VISIBLE
            binding.tvPageReadingTime.text = AppPreferences.ui(
                "⏱️ $rTime મિનિટ",
                "⏱️ $rTime मिनट",
                "⏱️ $rTime min"
            )
            val viewCount = if (article.views > 0) article.views else article.viewCount
            binding.tvPageViews.text = if (viewCount > 0) "👁️ $viewCount" else ""
        }

        private fun bindTags(article: Article) {
            val tagsList = article.safeTags
            if (tagsList.isNotEmpty()) {
                binding.layoutPageTags.visibility = View.VISIBLE
                binding.tvPageTagsLabel.text = AppPreferences.ui("સંબંધિત વિષયો:", "संबंधित विषय:", "Topics:")
                binding.containerTagChips.removeAllViews()
                for (t in tagsList) {
                    val chip = TextView(context).apply {
                        text = if (t.startsWith("#")) t else "#$t"
                        setBackgroundResource(R.drawable.bg_chip_tag)
                        setPadding(24, 12, 24, 12)
                        setTextColor(Color.parseColor("#334155"))
                        textSize = 12f
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { setMargins(0, 0, 16, 0) }
                    }
                    binding.containerTagChips.addView(chip)
                }
            } else {
                binding.layoutPageTags.visibility = View.GONE
            }
        }

        fun bindRelated(article: Article) {
            val key = article.safeSlug.ifBlank { article.safeId }
            val related = relatedMap[key].orEmpty()
            if (related.isEmpty()) {
                binding.layoutPageRelated.visibility = View.GONE
                return
            }

            binding.layoutPageRelated.visibility = View.VISIBLE
            binding.tvPageRelatedHeader.text = AppPreferences.ui("આ પણ વાંચો", "यह भी पढ़ें", "Also Read")
            binding.containerRelatedItems.removeAllViews()

            val density = context.resources.displayMetrics.density
            for (rel in related.take(5)) {
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundResource(R.drawable.bg_author_card)
                    setPadding(
                        (12 * density).toInt(),
                        (10 * density).toInt(),
                        (12 * density).toInt(),
                        (10 * density).toInt()
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 0, 0, (8 * density).toInt()) }
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { onRelatedArticleClick(rel) }
                }

                val catTv = TextView(context).apply {
                    text = rel.categoryName
                    textSize = 10.5f
                    setTextColor(Color.parseColor("#B3121B"))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }

                val titleTv = TextView(context).apply {
                    text = rel.displayTitle
                    textSize = 14f
                    setTextColor(Color.parseColor("#0F172A"))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setPadding(0, (3 * density).toInt(), 0, 0)
                }

                card.addView(catTv)
                card.addView(titleTv)
                binding.containerRelatedItems.addView(card)
            }
        }

        fun bind(article: Article) {
            try {
                binding.tvPageTitle.text = article.displayTitle
                binding.tvPageCategory.text = article.categoryName
                bindMeta(article)

                val dateStr = DateFormatter.formatIsoDate(article.publishedAt ?: article.createdAt)
                binding.tvPageDate.text = dateStr

                val author = article.author
                val authorName = author?.displayName ?: AppPreferences.ui(
                    "ગુજરાત પોસ્ટ બ્યુરો",
                    "गुजरात पोस्ट ब्यूरो",
                    "Gujarat Post Bureau"
                )
                val reportPrefix = AppPreferences.ui("રિપોર્ટ:", "रिपोर्ट:", "By:")
                binding.tvPageAuthor.text = "$reportPrefix $authorName"

                val role = author?.displayDesignation?.trim().orEmpty()
                if (role.isNotBlank()) {
                    binding.tvPageAuthorRole.visibility = View.VISIBLE
                    binding.tvPageAuthorRole.text = role
                } else {
                    binding.tvPageAuthorRole.visibility = View.GONE
                }

                val authorImgUrl = author?.resolvedImageUrl
                if (!authorImgUrl.isNullOrBlank()) {
                    Glide.with(context)
                        .load(authorImgUrl)
                        .override(120, 120)
                        .circleCrop()
                        .placeholder(R.drawable.ic_author_default)
                        .error(R.drawable.ic_author_default)
                        .into(binding.ivPageAuthorAvatar)
                } else {
                    binding.ivPageAuthorAvatar.setImageResource(R.drawable.ic_author_default)
                }

                val excerpt = article.displayExcerpt.trim()
                val rawContent = article.displayContent.trim()
                if (excerpt.isNotBlank() && excerpt != rawContent && excerpt != article.displayTitle.trim()) {
                    binding.layoutPageExcerpt.visibility = View.VISIBLE
                    binding.tvPageExcerpt.text = excerpt
                    binding.tvPageExcerpt.textSize = AppPreferences.getReaderExcerptTextSizeSp()
                } else {
                    binding.layoutPageExcerpt.visibility = View.GONE
                }

                val hasHtml = rawContent.contains("<p>", ignoreCase = true) ||
                    rawContent.contains("<br", ignoreCase = true) ||
                    rawContent.contains("<div>", ignoreCase = true) ||
                    rawContent.contains("<span>", ignoreCase = true)

                val formatted = if (hasHtml) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        Html.fromHtml(rawContent, Html.FROM_HTML_MODE_COMPACT)
                    } else {
                        @Suppress("DEPRECATION")
                        Html.fromHtml(rawContent)
                    }
                } else {
                    rawContent
                }
                binding.tvPageContent.text = formatted
                binding.tvPageContent.textSize = AppPreferences.getReaderBodyTextSizeSp()

                binding.tvPageVerifiedBadge.text = AppPreferences.ui(
                    "✓  ગુજરાત પોસ્ટ વિશેષ અહેવાલ • સત્યાપિત સમાચાર",
                    "✓  गुजरात पोस्ट विशेष रिपोर्ट • सत्यापित समाचार",
                    "✓  Gujarat Post Verified News Report"
                )

                bindTags(article)
                bindRelated(article)

                val imageUrl = article.resolvedImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    binding.ivPageImage.visibility = View.VISIBLE
                    Glide.with(context)
                        .load(imageUrl)
                        .override(1080, 750)
                        .centerCrop()
                        .thumbnail(0.2f)
                        .transition(DrawableTransitionOptions.withCrossFade())
                        .placeholder(R.drawable.rounded_card_bg)
                        .error(R.drawable.rounded_card_bg)
                        .into(binding.ivPageImage)
                } else {
                    binding.ivPageImage.visibility = View.GONE
                }
            } catch (e: Throwable) {
                android.util.Log.e("ArticlePagerAdapter", "Error rendering article detail", e)
                try {
                    binding.tvPageTitle.text = article.displayTitle
                    binding.tvPageContent.text = article.displayContent
                } catch (_: Throwable) {
                }
            }
        }
    }
}
