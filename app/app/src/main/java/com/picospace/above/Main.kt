package com.picospace.above

import android.util.Log
import com.picospace.above.content.StarfieldStage
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultStage
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        Log.wtf("AboveApp", "mainApp called")
        DefaultStage {
            PicoTheme {
                StarfieldStage()
            }
        }
    }
