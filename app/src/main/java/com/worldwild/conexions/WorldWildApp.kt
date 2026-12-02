package com.worldwild.conexions

import android.app.Application
import com.worldwild.conexions.data.preferences.UserPreferences
import com.worldwild.conexions.nearby.NearbyConnectionManager

class WorldWildApp : Application() {

    lateinit var userPreferences: UserPreferences
        private set

    lateinit var nearbyConnectionManager: NearbyConnectionManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        userPreferences = UserPreferences(applicationContext)
        nearbyConnectionManager = NearbyConnectionManager(applicationContext)
    }

    companion object {
        lateinit var instance: WorldWildApp
            private set
    }
}
