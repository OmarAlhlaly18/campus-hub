package com.campushub

import android.app.Application
import com.campushub.data.local.AppDatabase
import com.campushub.data.local.PreferencesManager

class CampusHubApp : Application() {

    lateinit var preferencesManager: PreferencesManager
        private set

    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferencesManager = PreferencesManager(this)
        database = AppDatabase.getInstance(this)
    }

    companion object {
        lateinit var instance: CampusHubApp
            private set
    }
}
