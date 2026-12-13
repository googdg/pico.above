package com.picospace.above.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.ui.foundation.content.SpatialView

@Composable
fun StarfieldStage() {
    val context = LocalContext.current

    val bases =
        remember {
            val json = context.assets.open("stars/bright_stars.json").bufferedReader().use { it.readText() }
            val catalog = parseStars(json)
            StarfieldBuilder.build(catalog)
        }

    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            bases.forEach { content.addEntity(it) }
        },
    )
}
