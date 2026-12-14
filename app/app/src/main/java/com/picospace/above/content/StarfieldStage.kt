package com.picospace.above.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.ui.foundation.content.SpatialView

@Composable
fun StarfieldStage() {
    val context = LocalContext.current

    val scene =
        remember {
            val starsJson = context.assets.open("stars/bright_stars.json").bufferedReader().use { it.readText() }
            val catalog = parseStars(starsJson)
            val starBases = StarfieldBuilder.build(catalog)

            val linesJson = context.assets.open("stars/constellation_lines.json").bufferedReader().use { it.readText() }
            val segments = parseConstellationLines(linesJson)
            val constellationEntity = ConstellationBuilder.build(segments)

            starBases to constellationEntity
        }

    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            val (starBases, constellationEntity) = scene
            content.addEntity(constellationEntity)
            starBases.forEach { content.addEntity(it) }
        },
    )
}
