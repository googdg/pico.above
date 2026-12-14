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
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import kotlin.math.*

// Coordinates in centimetres relative to the centre of each miniature.
private class Sculpture(val id:String) {
    val dots=MeshInstancesResource.create(id)
    var n=0
    fun bead(x:Float,y:Float,z:Float,r:Float) {
        val s=r*5f
        dots.add(Instance(id+n++,Transform(Vector3(x*.01f,y*.01f,z*.01f),
            EulerAngles(0f,0f,0f),Vector3(s,s,s))))
    }
    fun strand(vararg coords:Int) {
        for(i in 3 until coords.size step 3) {
            val steps=(0..2).maxOf{abs(coords[i+it]-coords[i-3+it])}.coerceAtLeast(1)
            for(j in 0..steps){
                fun at(k:Int)=coords[i-3+k]+(coords[i+k]-coords[i-3+k])*j.toFloat()/steps
                bead(at(0),at(1),at(2),if(j==0 || j==steps) .9f else .39f)
            }
        }
    }
    fun model(color:Color4)=ModelEntity(MeshResource.createSphere(.002f),
        UnlitMaterial.create().apply{setBaseColor(color)}).also{
        it.components[ModelComponent::class.java]!!.meshInstances=dots
        it.enabled=false
    }
}

class Theatre {
    val scorpion=Sculpture("scorpion").apply{
        for(i in 0..7) bead(-6f+i*1.7f,-4f,0f,2.8f-i*.18f)
        strand(5,-4,0,10,-2,-1,14,3,-2,14,9,0,10,13,2,5,12,3,3,8,4,5,6,4)
        for(side in listOf(-1,1)){
            for(j in 0..3){
                val x=j*3-6
                strand(x,-4,0,x+j-2,-2,side*5,x+2*j-4,-5,side*10,x+2*j-5,-8,side*11)
            }
            strand(-6,-4,0,-9,0,side*5,-13,1,side*8,-17,5,side*9,-20,4,side*8)
            strand(-13,1,side*8,-17,0,side*7,-20,2,side*7)
        }
    }.model(Color4(1f,.58f,.17f,1f))
    val hunter=Sculpture("orion").apply{
        bead(-1f,13f,0f,2.65f)
        strand(-1,11,0,-1,9,0,-6,8,-1,-3,-2,-1,3,-3,1,6,8,1,-1,9,0)
        strand(-6,8,-1,-11,12,-2,-7,18,-3,-2,21,-3)
        strand(6,8,1,10,6,3,16,8,2)
        strand(14,19,2,18,14,2,19,8,2,18,2,2,14,-3,2)
        strand(14,19,2,13,8,2,14,-3,2)
        strand(-3,-2,-1,-8,-10,-3,-10,-18,-4,-7,-18,-4)
        strand(3,-3,1,8,-9,4,10,-17,5,14,-17,5)
        strand(-5,6,0,4,2,1,0,-2,1,-2,-9,2)
    }.model(Color4(.42f,.78f,1f,1f))
    fun show(t:Float){
        fun smooth(start:Float,end:Float):Float {
            val x=((t-start)/(end-start)).coerceIn(0f,1f)
            return x*x*(3-2*x)
        }
        val chase=smooth(4f,15f)
        val rise=smooth(19f,30f)
        fun pose(model:ModelEntity,x:Float,y:Float,z:Float,angle:Float,scale:Float){
            model.enabled=t>=0 && scale>.001f
            if(!model.enabled)return
            model.components[TransformComponent::class.java]?.apply{
                position=Vector3(x,y,z)
                quaternion=Quat(Vector3(0f,0f,1f),angle)
                scaleVector=Vector3(scale,scale,scale)
            }
        }
        pose(scorpion,.48f-.37f*chase+.42f*rise,1.94f+.008f*sin(4*t)+.38f*rise,-1.42f+.18f*chase-.3f*rise,.05f*sin(t),smooth(0f,2f))
        pose(hunter,-.39f+.16f*chase-.48f*rise,2.01f-.105f*smooth(15f,19f)-.28f*rise,-1.5f-.28f*rise,1.48f*smooth(15f,19f),smooth(5f,8f))
    }
}
