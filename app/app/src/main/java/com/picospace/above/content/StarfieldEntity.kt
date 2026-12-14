package com.picospace.above.content

import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshInstancesResource
import com.pico.spatial.core.ecs.resource.MeshInstancesResource.Instance
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Transform
import com.pico.spatial.core.math.Vector3

/**
 * 星空构建器：把亮星按 8 档色板分组，用 MeshInstancesResource 批量实例化。
 * 全部星星仅 8 次 draw call（每档色一次），满足 ≥5000 星点稳定 90fps。
 */
object StarfieldBuilder {

    private const val RADIUS = 30f // 天球半径（米）

    fun build(catalog: StarCatalog): List<ModelEntity> {
        val groups = List(catalog.palette.size) { mutableListOf<StarData>() }
        catalog.stars.forEach { star ->
            if (star.colorIndex in groups.indices) {
                groups[star.colorIndex].add(star)
            }
        }

        val bases = mutableListOf<ModelEntity>()
        groups.forEachIndexed { idx, group ->
            if (group.isEmpty()) return@forEachIndexed
            val color = catalog.palette[idx]
            val instances = mutableListOf<Instance>()
            group.forEach { s ->
                val size = sizeForMag(s.mag)
                instances.add(
                    Instance(
                        "s${s.hip}",
                        Transform(
                            Vector3(s.x * RADIUS, s.y * RADIUS, s.z * RADIUS),
                            EulerAngles(0f, 0f, 0f),
                            Vector3(size, size, size),
                        ),
                    ),
                )
            }
            val resource = MeshInstancesResource.create("stars_$idx")
            instances.forEach { resource.add(it) }

            // 无光照球体：从任意角度看都是正圆光点（直径 1m，实例缩放 0.4-0.8 定大小）
            val base =
                ModelEntity(
                    MeshResource.createSphere(0.5f),
                    UnlitMaterial.create().apply {
                        setBaseColor(Color4(color.r, color.g, color.b, 1f))
                    },
                )
            base.components[ModelComponent::class.java]!!.meshInstances = resource
            bases.add(base)
        }
        return bases
    }

    private fun sizeForMag(mag: Float): Float {
        val t = ((6.5f - mag) / 6.5f).coerceIn(0f, 1f)
        // 模拟器最小可渲染约 0.4m，故下限 0.4m
        return 0.4f + t * 0.4f
    }
}
