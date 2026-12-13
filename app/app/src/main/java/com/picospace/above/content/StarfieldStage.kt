package com.picospace.above.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 非 Compose 状态，避免在 update 中写入触发重组（与第一作品同款模式） */
private class StarfieldHolder {
    var catalog: StarCatalog? = null
    var built = false
}

@Composable
fun StarfieldStage() {
    val context = LocalContext.current
    val starfield = remember { StarfieldEntity() }
    val holder = remember { StarfieldHolder() }

    LaunchedEffect(Unit) {
        val json =
            withContext(Dispatchers.IO) {
                context.assets.open("stars/bright_stars.json").bufferedReader().use { it.readText() }
            }
        holder.catalog = parseStars(json)
    }

    DisposableEffect(starfield) {
        onDispose { starfield.destroy() }
    }

    SpatialView(
        modifier = Modifier.fillMaxSize(),
        initial = { content, _ ->
            content.addEntity(starfield)
        },
        update = { _, _ ->
            val catalog = holder.catalog
            if (catalog != null && !holder.built) {
                starfield.build(catalog)
                holder.built = true
            }
        },
    )
}
