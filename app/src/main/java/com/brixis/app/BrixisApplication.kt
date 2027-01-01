package com.brixis.app

import android.app.Application
import com.brixis.app.core.di.AppContainer
import com.brixis.app.core.di.DefaultAppContainer

class BrixisApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
