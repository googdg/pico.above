package com.picospace.above.content

import com.pico.spatial.core.ecs.Entity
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
 * 星空实体：把亮星按 8 档色板分组，用 MeshInstancesResource 批量实例化。
 * 全部星星仅 8 次 draw call（每档色一次），满足 ≥5000 星点稳定 90fps。
 */
class StarfieldEntity : Entity() {

    companion object {
        private const val RADIUS = 100f // 天球半径（米）
    }

    fun build(catalog: StarCatalog) {
        val groups = List(catalog.palette.size) { mutableListOf<StarData>() }
        catalog.stars.forEach { star ->
            if (star.colorIndex in groups.indices) {
                groups[star.colorIndex].add(star)
            }
        }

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

            val base = ModelEntity(
                MeshResource.createBox(Vector3(1f, 1f, 1f)),
                UnlitMaterial.create().apply {
                    setBaseColor(Color4(color.r, color.g, color.b, 1f))
                },
            )
            base.components[ModelComponent::class.java]!!.meshInstances = resource
            addChild(base)
        }
    }

    private fun sizeForMag(mag: Float): Float {
        val t = ((6.5f - mag) / 6.5f).coerceIn(0f, 1f)
        return 0.08f + t * 0.42f
    }
}
