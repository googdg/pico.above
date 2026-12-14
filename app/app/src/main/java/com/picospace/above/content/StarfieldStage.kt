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
            val constellationEntity = ConstellationBuilder.build(parseConstellationLines(linesJson))

            val boundJson = context.assets.open("stars/boundary_lines.json").bufferedReader().use { it.readText() }
            val boundaryEntity = BoundaryBuilder.build(parseConstellationLines(boundJson))

            SceneEntities(starBases, constellationEntity, boundaryEntity)
        }

    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            content.addEntity(scene.boundary)
            content.addEntity(scene.constellation)
            scene.stars.forEach { content.addEntity(it) }
        },
    )
}

private data class SceneEntities(
    val stars: List<ModelEntity>,
    val constellation: ModelEntity,
    val boundary: ModelEntity,
)
