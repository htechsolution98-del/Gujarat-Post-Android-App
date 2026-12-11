package com.gujaratpost.app.data.models

import com.google.gson.annotations.SerializedName
import com.gujaratpost.app.utils.AppPreferences

data class Category(
    @SerializedName("id")
    val id: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("nameGu")
    val nameGu: String? = null,

    @SerializedName("nameHi")
    val nameHi: String? = null,

    @SerializedName("slug")
    val slug: String,

    @SerializedName("color")
    val color: String? = null,

    @SerializedName("displayOrder")
    val displayOrder: Int = 0,

    @SerializedName("isActive")
    val isActive: Boolean = true
) {
    val displayName: String
        get() = when (AppPreferences.currentLanguage) {
            AppPreferences.LANG_HI -> nameHi?.takeIf { it.isNotBlank() } ?: name
            AppPreferences.LANG_EN -> name
            else -> nameGu?.takeIf { it.isNotBlank() } ?: name
        }
}

data class CategoriesResponseData(
    @SerializedName("categories")
    val categories: List<Category> = emptyList()
)
