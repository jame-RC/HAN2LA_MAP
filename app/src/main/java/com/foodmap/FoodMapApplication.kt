package com.foodmap

import android.app.Application
import com.amap.api.maps.MapsInitializer

class FoodMapApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // AMap privacy compliance (required before any map usage)
        MapsInitializer.updatePrivacyShow(this, true, true)
        MapsInitializer.updatePrivacyAgree(this, true)
    }
}
