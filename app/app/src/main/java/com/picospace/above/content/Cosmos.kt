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
import org.json.JSONArray

private class Cloud(val id:String,val color:Color4){
    val mesh=MeshInstancesResource.create(id)
    var n=0
    fun dot(x:Double,y:Double,z:Double,r:Double){
        val s=(r*500).toFloat()
        mesh.add(Instance(id+n++,Transform(Vector3(x.toFloat(),y.toFloat(),z.toFloat()),
            EulerAngles(0f,0f,0f),Vector3(s,s,s))))
    }
    fun entity()=ModelEntity(MeshResource.createBox(Vector3(.004f,.004f,.004f)),
        UnlitMaterial.create().apply{setBaseColor(color)}).also{
        it.components[ModelComponent::class.java]!!.meshInstances=mesh
    }
}
private data class Layer(val obj:ModelEntity,val level:Float,val x:Float,val y:Float,val z:Float,val radius:Float)
class Cosmos(depth:JSONArray){
    private val layers=mutableListOf<Layer>()
    val objects get()=layers.map{it.obj}
    private val random=java.util.Random(84)
    private fun u()=random.nextDouble()
    private fun g()=random.nextGaussian()
    private fun field(name:String,c:Color4,level:Float,fill:Cloud.()->Unit){
        layers+=Layer(Cloud(name,c).apply(fill).entity(),level,0f,0f,0f,if(level==10f)1f else 0f)
    }
    private fun planet(x:Float,y:Float,z:Float,r:Float,c:Color4){
        layers+=Layer(ModelEntity(MeshResource.createSphere(r),
            UnlitMaterial.create().apply{
                setBaseColor(c)
                setBaseColorTexture(surface(r))
            }),10f,x,y,z,r)
    }
    private fun surface(radius:Float):com.pico.spatial.core.ecs.resource.TextureResource {
        val pixels=IntArray(512*256)
        val sun=radius==.48f
        for(i in pixels.indices){
            val lon=(i/512)*PI/128
            val lat=(i%512-256)*PI/512
            val wave=lat+.008*sin(5*lon+sin(14*lat))+.003*sin(13*lon)
            val texture=if(sun) .92+.035*sin(lon*33+cos(lat*45)*4)+.03*sin(lat*100+sin(lon*12))
                else .87+.056*sin(wave*19)+.034*cos(wave*51)+.03*cos(wave*94)+.022*sin(wave*175)
            val light=if(sun)1.0 else .23+.77*sqrt(max(0.0,.24+.8*cos(lon+2.35)*cos(lat)-.25*sin(lat)))
            val v=(255*(texture+g()*.015)*light).toInt().coerceIn(0,255)
            pixels[i]=android.graphics.Color.rgb(v,v,if(sun)v else (v+9).coerceAtMost(255))
        }
        val bmp=android.graphics.Bitmap.createBitmap(pixels,512,256,android.graphics.Bitmap.Config.ARGB_8888)
        return com.pico.spatial.core.ecs.resource.TextureResource.create(bmp)
    }
    init{
        val ice=Color4(.54f,.75f,1f,1f)
        val gold=Color4(1f,.8f,.53f,1f)
        val blue=Color4(.26f,.36f,.73f,1f)
        // Focus is offset from the galactic centre, on an outer arm.
        for(k in 0..2) field("arm$k",listOf(blue,ice,gold)[k],2.4f){
            repeat(listOf(5600,2700,1900)[k]){
                val r=if(k==2)abs(g())*.49 else u()*3.6
                val a=it%4*PI/2+2.5*ln(.36+r)+g()*(if(k==0).34 else .135)
                val v=r*sin(a)
                val h=g()*(if(k==2).19 else .067)
                dot(r*cos(a)-.84,v*.43+h,v*.903-h*.43,.0014+u()*.005)
            }
        }
        field("islands",ice,0f){
            repeat(50){
                val a=u()*PI*2
                val b=u()*2-1
                val r=3+u()*8
                val x=r*cos(a)*sqrt(1-b*b)
                val y=r*b
                val z=r*sin(a)*sqrt(1-b*b)
                val tilt=u()*PI
                repeat(110){
                    val d=u()*.49
                    val p=d*8+it%2*PI+g()*.29
                    val l=d*cos(p)
                    val m=d*sin(p)*.32
                    dot(x+l*cos(tilt)-m*sin(tilt),y+l*sin(tilt)+m*cos(tilt),z+d*sin(p),.002+u()*.006)
                }
            }
        }
        for(k in 0..3)field("depth$k",if(k%2==0)ice else gold,4.8f+k*.69f){
            for(i in 0 until depth.length()){
                val p=depth.getJSONArray(i)
                val dist=p.getDouble(3)
                val band=when{dist>250->0;dist>90->1;dist>35->2;else->3}
                if(band!=k)continue
                val r=dist/listOf(310,130,54,22)[k]
                dot(p.getDouble(0)*r,p.getDouble(1)*r,p.getDouble(2)*r,.0015+u()*.003)
            }
        }
        planet(-3.4f,.42f,-2f,.48f,Color4(1f,.81f,.41f,1f))
        val colors=listOf(gold,Color4(.95f,.52f,.18f,1f),ice,Color4(.84f,.31f,.14f,1f),gold,gold,ice,blue)
        val sizes=listOf(.035f,.06f,.07f,.05f,.36f,.54f,.2f,.19f)
        field("orbits",Color4(.34f,.42f,.58f,1f),10f){
            for(i in 0..7){
                val r=listOf(.68,.95,1.24,1.59,2.36,hypot(3.4,2.0),5.1,6.3)[i]
                val a=listOf(.5,2.4,1.4,-1.2,2.9,atan2(2.0,3.4),2.1,-.22)[i]
                this@Cosmos.planet((r*cos(a)-3.4).toFloat(),(.42-r*sin(a)*.21).toFloat(),(r*sin(a)-2).toFloat(),sizes[i],colors[i])
                repeat(320){
                    val t=it*PI/160
                    dot(r*cos(t)-3.4,.42-r*sin(t)*.21,r*sin(t)-2,.003)
                }
            }
        }
        for(k in 0..2)field("rings$k",listOf(gold,Color4(.72f,.53f,.36f,1f),ice)[k],10f){
            repeat(2100){
                val r=listOf(.69,.79,.97)[k]+u()*listOf(.08,.13,.05)[k]
                val a=u()*2*PI
                val x=r*cos(a)
                val z=r*sin(a)
                dot(x,.24*x-.21*z+g()*.004,z,.003+u()*.006)
            }
        }
        field("moons",ice,10f){
            dot(1.24,.34,.1,.051)
            dot(-1.34,-.36,.37,.027)
        }
    }
    fun fly(level:Float,yaw:Float){
        val c=cos(yaw)
        val s=sin(yaw)
        val q=Quat(Vector3(0f,1f,0f),yaw)
        for(l in layers){
            val factor=exp((level-l.level)*.91f)
            val flyThrough=l.radius==0f && factor>1f
            val a=if(flyThrough)1f+.26f*ln(factor) else factor
            val active=a>.003f && factor<120f
            l.obj.enabled=active
            if(!active)continue
            val x=l.x*a
            val z=l.z*a-3.1f+(if(flyThrough) 1.55f*ln(factor).pow(1.75f) else 0f)
            l.obj.components[TransformComponent::class.java]?.apply{
                position=Vector3(x*c+z*s,1.6f+l.y*a,z*c-x*s)
                quaternion=q
                scaleVector=Vector3(a,a,a)
            }
        }
    }
}
