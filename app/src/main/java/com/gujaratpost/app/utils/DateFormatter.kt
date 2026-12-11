package com.gujaratpost.app.utils

import java.text.SimpleDateFormat
import java.util.*

object DateFormatter {

    private val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    fun formatIsoDate(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return ""
        return try {
            val date = try {
                isoFormat.parse(isoDate)
            } catch (e: Exception) {
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(isoDate)
            } ?: return ""

            val now = System.currentTimeMillis()
            val diff = now - date.time

            when {
                diff < 60 * 1000 -> AppPreferences.ui("હમણાં જ", "अभी", "Just now")
                diff < 60 * 60 * 1000 -> {
                    val mins = diff / (60 * 1000)
                    AppPreferences.ui("$mins મિનિટ પહેલા", "$mins मिनट पहले", "${mins}m ago")
                }
                diff < 24 * 60 * 60 * 1000 -> {
                    val hrs = diff / (60 * 60 * 1000)
                    AppPreferences.ui("$hrs કલાક પહેલા", "$hrs घंटे पहले", "${hrs}h ago")
                }
                diff < 7 * 24 * 60 * 60 * 1000 -> {
                    val days = diff / (24 * 60 * 60 * 1000)
                    AppPreferences.ui("$days દિવસ પહેલા", "$days दिन पहले", "${days}d ago")
                }
                else -> {
                    val locale = when (AppPreferences.currentLanguage) {
                        AppPreferences.LANG_HI -> Locale("hi", "IN")
                        AppPreferences.LANG_EN -> Locale.ENGLISH
                        else -> Locale("gu", "IN")
                    }
                    SimpleDateFormat("dd MMM yyyy, hh:mm a", locale).format(date)
                }
            }
        } catch (e: Exception) {
            isoDate
        }
    }
}
