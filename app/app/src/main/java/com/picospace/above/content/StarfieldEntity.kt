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
                val size = if(s.hip < 0) s.mag else sizeForMag(s.mag)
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
                    if(idx>=8) MeshResource.createBox(Vector3(1f,1f,1f)) else MeshResource.createSphere(0.5f),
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
        return 0.065f + t * t * 0.29f
    }
}

// Decorative dust only. Galactic basis in the catalogue's X, Z, Y order.
private fun withDust(c:StarCatalog, count:Int):StarCatalog {
    val random=java.util.Random(2026)
    val dust=List(count){i->
        val l=random.nextDouble()*Math.PI*2
        val b=random.nextGaussian()*.115+.038*kotlin.math.sin(l*5)
        val u=Math.cos(l)*Math.cos(b)
        val v=Math.sin(l)*Math.cos(b)
        val w=Math.sin(b)
        StarData(-1-i,"","",(-.05488*u+.49411*v-.86767*w).toFloat(),
            (-.48384*u+.74698*v+.45598*w).toFloat(),
            (-.87344*u-.44483*v-.19808*w).toFloat(),
            .018f+random.nextFloat()*.043f,8+i%2)
    }
    return StarCatalog(c.palette+listOf(PaletteColor(.17f,.23f,.35f),PaletteColor(.32f,.39f,.52f)),c.stars+dust)
}
fun withMilkyWay(c:StarCatalog)=withDust(c,16000)
