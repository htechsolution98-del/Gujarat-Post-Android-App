package com.gujaratpost.app

import android.app.Application
import com.gujaratpost.app.utils.AppPreferences

class GujaratPostApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        AppPreferences.init(this)
        AppPreferences.applyThemeMode()
    }

    companion object {
        lateinit var instance: GujaratPostApp
            private set
    }
}
