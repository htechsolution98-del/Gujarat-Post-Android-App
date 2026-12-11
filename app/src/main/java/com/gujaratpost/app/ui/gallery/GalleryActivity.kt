package com.gujaratpost.app.ui.gallery

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions
import com.gujaratpost.app.R
import com.gujaratpost.app.data.api.RetrofitClient
import com.gujaratpost.app.data.models.GalleryPhoto
import com.gujaratpost.app.databinding.ActivityGalleryBinding
import com.gujaratpost.app.databinding.ItemGalleryPhotoBinding
import com.gujaratpost.app.utils.AppPreferences
import com.gujaratpost.app.utils.Constants
import kotlinx.coroutines.launch

class GalleryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGalleryBinding
    private lateinit var adapter: GalleryGridAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGalleryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvGalleryTitle.text = AppPreferences.ui("ફોટો ગેલેરી", "फोटो गैलरी", "Photo Gallery")
        binding.tvGalleryEmpty.text = AppPreferences.ui(
            "ફોટો ગેલેરી લોડ થઈ શકી નથી.",
            "फोटो गैलरी लोड नहीं हो सकी।",
            "Could not load photo gallery."
        )

        binding.btnBackGallery.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        adapter = GalleryGridAdapter { photo ->
            openPhotoLightbox(photo)
        }

        binding.rvGallery.apply {
            layoutManager = GridLayoutManager(this@GalleryActivity, 2)
            adapter = this@GalleryActivity.adapter
        }

        binding.swipeGallery.setColorSchemeResources(R.color.brand_primary)
        binding.swipeGallery.setOnRefreshListener {
            loadPhotos()
        }

        loadPhotos()
    }

    private fun loadPhotos() {
        binding.tvGalleryEmpty.visibility = View.GONE
        lifecycleScope.launch {
            try {
                val res = RetrofitClient.apiService.getGalleryPhotos(limit = 40)
                val photos = res.body()?.data?.photos.orEmpty()
                if (res.isSuccessful && photos.isNotEmpty()) {
                    adapter.submitList(photos)
                } else if (adapter.itemCount == 0) {
                    binding.tvGalleryEmpty.visibility = View.VISIBLE
                }
            } catch (e: Exception) {
                if (adapter.itemCount == 0) {
                    binding.tvGalleryEmpty.visibility = View.VISIBLE
                }
            } finally {
                binding.progressGallery.visibility = View.GONE
                binding.swipeGallery.isRefreshing = false
            }
        }
    }

    private fun openPhotoLightbox(photo: GalleryPhoto) {
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))

        val root = LayoutInflater.from(this).inflate(android.R.layout.simple_list_item_1, null)
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val topBar = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(24, 32, 24, 16)
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val closeBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_arrow_back)
            setColorFilter(Color.WHITE)
            setPadding(16, 16, 16, 16)
            setOnClickListener { dialog.dismiss() }
        }

        val spacer = View(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(0, 1, 1f)
        }

        val shareBtn = ImageView(this).apply {
            setImageResource(R.drawable.ic_share)
            setColorFilter(Color.WHITE)
            setPadding(16, 16, 16, 16)
            setOnClickListener {
                val photoUrl = "${Constants.WEB_BASE_URL.trimEnd('/')}/photos/${photo.id.orEmpty()}?lang=${AppPreferences.currentLanguage}"
                val text = "${photo.displayCaption}\n\n$photoUrl"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, text)
                    type = "text/plain"
                }
                startActivity(Intent.createChooser(intent, AppPreferences.ui("શેર કરો", "शेयर करें", "Share")))
            }
        }

        topBar.addView(closeBtn)
        topBar.addView(spacer)
        topBar.addView(shareBtn)

        val imageView = ImageView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        val captionView = TextView(this).apply {
            text = photo.displayCaption
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(36, 24, 36, 48)
        }

        container.addView(topBar)
        container.addView(imageView)
        container.addView(captionView)
        dialog.setContentView(container)

        photo.resolvedSrc?.let { src ->
            Glide.with(this)
                .load(src)
                .fitCenter()
                .into(imageView)
        }

        dialog.show()
    }
}

class GalleryGridAdapter(
    private val onClick: (GalleryPhoto) -> Unit
) : RecyclerView.Adapter<GalleryGridAdapter.PhotoVH>() {

    private var items: List<GalleryPhoto> = emptyList()

    fun submitList(list: List<GalleryPhoto>) {
        items = list
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoVH {
        val binding = ItemGalleryPhotoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PhotoVH(binding)
    }

    override fun onBindViewHolder(holder: PhotoVH, position: Int) {
        holder.bind(items[position])
    }

    inner class PhotoVH(private val binding: ItemGalleryPhotoBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(photo: GalleryPhoto) {
            binding.tvGalleryCaption.text = photo.displayCaption.ifBlank {
                AppPreferences.ui("ફોટો ગેલેરી", "फोटो गैलरी", "Photo Gallery")
            }
            val src = photo.resolvedSrc
            if (!src.isNullOrBlank()) {
                Glide.with(itemView.context)
                    .load(src)
                    .override(420, 320)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.drawable.rounded_card_bg)
                    .error(R.drawable.rounded_card_bg)
                    .into(binding.ivGalleryThumb)
            } else {
                binding.ivGalleryThumb.setImageResource(R.drawable.rounded_card_bg)
            }
            binding.root.setOnClickListener { onClick(photo) }
        }
    }
}
