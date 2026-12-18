package com.lumivo.themes

import android.app.Application
import com.lumivo.themes.data.ThemeStore

class LumivoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeStore.init(this)
    }
}
