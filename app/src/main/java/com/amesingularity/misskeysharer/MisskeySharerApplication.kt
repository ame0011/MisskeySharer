package com.amesingularity.misskeysharer

import android.app.Application

class MisskeySharerApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
