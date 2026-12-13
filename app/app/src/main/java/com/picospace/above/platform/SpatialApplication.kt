package com.picospace.above.platform

import android.app.Application
import android.util.Log
import com.picospace.above.mainApp
import com.pico.spatial.ui.foundation.dsl.launch

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Log.wtf("AboveApp", "SpatialApplication.onCreate, launching mainApp")
        launch(::mainApp)
    }
}
