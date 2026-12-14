package com.picospace.above.content

import org.json.JSONObject

data class PaletteColor(val r: Float, val g: Float, val b: Float)

data class StarData(
    val hip: Int,
    val name: String,
    val con: String,
    val x: Float,
    val y: Float,
    val z: Float,
    val mag: Float,
    val colorIndex: Int,
)

data class StarCatalog(val palette: List<PaletteColor>, val stars: List<StarData>)

/** 解析 assets/stars/bright_stars.json */
fun parseStars(json: String): StarCatalog {
    val root = JSONObject(json)
    val paletteArr = root.getJSONArray("palette")
    val palette = (0 until paletteArr.length()).map { i ->
        val c = paletteArr.getJSONArray(i)
        PaletteColor(
            c.getDouble(0).toFloat(),
            c.getDouble(1).toFloat(),
            c.getDouble(2).toFloat(),
        )
    }
    val starsArr = root.getJSONArray("stars")
    val stars = (0 until starsArr.length()).map { i ->
        val s = starsArr.getJSONObject(i)
        StarData(
            hip = s.getInt("h"),
            name = s.optString("n", ""),
            con = s.optString("c", ""),
            x = s.getDouble("x").toFloat(),
            y = s.getDouble("y").toFloat(),
            z = s.getDouble("z").toFloat(),
            mag = s.getDouble("m").toFloat(),
            colorIndex = s.getInt("i"),
        )
    }
    return StarCatalog(palette, stars)
}
