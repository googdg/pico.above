package com.picospace.above.content

import org.json.JSONObject

/** 一条星座连线段（预计算好的中点/旋转轴角/长度） */
data class LineSegment(
    val con: String,
    val mx: Float,
    val my: Float,
    val mz: Float,
    val ax: Float,
    val ay: Float,
    val az: Float,
    val ang: Float,
    val len: Float,
)

/** 解析 assets/stars/constellation_lines.json */
fun parseConstellationLines(json: String): List<LineSegment> {
    val root = JSONObject(json)
    val arr = root.getJSONArray("segments")
    return (0 until arr.length()).map { i ->
        val s = arr.getJSONObject(i)
        LineSegment(
            con = s.optString("con", ""),
            mx = s.getDouble("mx").toFloat(),
            my = s.getDouble("my").toFloat(),
            mz = s.getDouble("mz").toFloat(),
            ax = s.getDouble("ax").toFloat(),
            ay = s.getDouble("ay").toFloat(),
            az = s.getDouble("az").toFloat(),
            ang = s.getDouble("ang").toFloat(),
            len = s.getDouble("len").toFloat(),
        )
    }
}
