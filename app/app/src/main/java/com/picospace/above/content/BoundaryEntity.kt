package com.picospace.above.content

import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ModelEntity
import com.pico.spatial.core.ecs.resource.MeshInstancesResource
import com.pico.spatial.core.ecs.resource.MeshInstancesResource.Instance
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Transform
import com.pico.spatial.core.math.Vector3

/**
 * IAU 星座边界构建器：4973 段细分边界，比星座连线更淡更细，1 次 draw call。
 */
object BoundaryBuilder {

    private const val THICKNESS = 0.014f // 边界线更细（米）

    fun build(segments: List<LineSegment>): ModelEntity {
        val instances = mutableListOf<Instance>()
        segments.forEachIndexed { index, s ->
            instances.add(
                Instance(
                    "boundary_$index",
                    Transform(
                        Vector3(s.mx, s.my, s.mz),
                        Quat(Vector3(s.ax, s.ay, s.az), s.ang),
                        Vector3(s.len, THICKNESS, THICKNESS),
                    ),
                ),
            )
        }
        val resource = MeshInstancesResource.create("constellation_boundaries")
        instances.forEach { resource.add(it) }

        val base =
            ModelEntity(
                MeshResource.createBox(Vector3(1f, 1f, 1f)),
                UnlitMaterial.create().apply {
                    setBaseColor(Color4(0.16f, 0.22f, 0.34f, 1f))
                },
            )
        base.components[ModelComponent::class.java]!!.meshInstances = resource
        return base
    }
}
