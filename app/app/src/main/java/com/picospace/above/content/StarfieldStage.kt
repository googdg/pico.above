package com.picospace.above.content

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.pico.spatial.core.ecs.*
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.tracking.hand.HandTrackingProvider
import kotlinx.coroutines.delay
import org.json.JSONArray
import kotlin.math.*

@Composable fun StarfieldStage(){
    val context=LocalContext.current
    val assets=context.assets
    val prefs=remember{context.getSharedPreferences("above_guide",android.content.Context.MODE_PRIVATE)}
    var guideActive by remember{mutableStateOf(!prefs.getBoolean("done",false))}
    var guideStep by remember{mutableIntStateOf(0)}
    val guideVoice=remember{GuideVoice(assets)}
    val commands=remember{kotlinx.coroutines.channels.Channel<String>(32)}
    DisposableEffect(context){
        val receiver=object:android.content.BroadcastReceiver(){
            override fun onReceive(c:android.content.Context,i:android.content.Intent){
                i.getStringExtra("key")?.let{commands.trySend(it)}
            }
        }
        val debug=context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE!=0
        if(debug)context.registerReceiver(receiver,android.content.IntentFilter("com.picospace.above.FLIGHT"),"android.permission.DUMP",null,android.content.Context.RECEIVER_EXPORTED)
        onDispose{if(debug)context.unregisterReceiver(receiver)}
    }
    fun file(name:String)=assets.open("stars/$name.json").bufferedReader().use{it.readText()}
    val stars=remember{StarfieldBuilder.build(withMilkyWay(parseStars(file("bright_stars"))))}
    val cosmos=remember{Cosmos(JSONArray(file("depth")))}
    val theatre=remember{Theatre()}
    val clock=remember{mutableFloatStateOf(-1f)}
    var menu by remember{mutableStateOf(false)}
    var level by remember{mutableFloatStateOf(1.6f)}
    var yaw by remember{mutableFloatStateOf(0f)}
    LaunchedEffect(Unit){
        delay(1300)
        val hands=runCatching{HandTrackingProvider().also{android.util.Log.i("Orbit","hands="+it.start())}}.getOrNull()
        var auto=assets.list("")?.contains("flight.txt")==true
        val start=android.os.SystemClock.elapsedRealtime()
        var goal=level
        var turn=0f
        var prev=0f
        var right=Float.NaN
        var held=0L
        var last=start
        try{
            while(true){
                delay(20)
                val now=android.os.SystemClock.elapsedRealtime()
                val dt=((now-last)/1000f).coerceIn(.001f,.08f)
                last=now
                val data=runCatching{hands?.latestData}.getOrNull()
                val l=data?.leftPinch?.takeIf{it.isReady && it.pinchValue>.76f}?.pinchPose?.position
                val r=data?.rightPinch?.takeIf{it.isReady && it.pinchValue>.76f}?.pinchPose?.position
                if(l!=null && r!=null && !menu){
                    auto=false
                    val d=sqrt((l.x-r.x).pow(2)+(l.y-r.y).pow(2)+(l.z-r.z).pow(2))
                    if(prev>.07f && d>.07f && abs(d-prev)<.12f)
                        goal=(goal+1.45f*ln(d/prev)).coerceIn(0f,11.15f)
                    prev=d
                }else prev=0f
                if(r!=null && l==null && !menu){
                    auto=false
                    if(right.isFinite() && abs(r.x-right)<.12f)turn-=3f*(r.x-right)
                    right=r.x
                }else right=Float.NaN
                if(l!=null && r==null){
                    if(held==0L)held=now
                    if(held>0 && now-held>1000){
                        auto=false
                        menu=!menu
                        if(!menu)clock.floatValue=-1f
                        held=-1L
                    }
                }else held=0
                while(true){
                    val cmd=commands.tryReceive().getOrNull()?:break
                    auto=false
                    when(cmd){
                        "in"->goal=(goal+1f).coerceAtMost(11.15f)
                        "out"->goal=(goal-1f).coerceAtLeast(0f)
                        "left"->turn+=.52f
                        "right"->turn-=.52f
                        "home"->{turn=0f;goal=1.6f;menu=false;clock.floatValue=-1f}
                        "menu"->{menu=!menu;if(!menu)clock.floatValue=-1f}
                        "auto"->{auto=true;turn=0f;menu=false;clock.floatValue=-1f}
                        "stop"->{goal=level;turn=yaw}
                        "solar"->{goal=9.0f;turn=0f}
                        "saturn"->{goal=10.86f;turn=0f}
                    }
                    android.util.Log.i("Orbit","command=$cmd target=$goal angle=$turn")
                }
                if(auto){
                    val t=((now-start-3000L).coerceAtLeast(0)%54000)/54000f
                    goal=1.6f+9.5f*(.5f-.5f*cos(t*2*PI.toFloat()))
                }
                val ease=1-exp(-7f*dt)
                level+=((goal-level)*ease).coerceIn(-dt*1.3f,dt*1.3f)
                yaw+=((turn-yaw)*ease).coerceIn(-dt,dt)
            }
        }finally{hands?.stop()}
    }
    fun skipGuide(){
        guideVoice.stop()
        guideActive=false
        guideStep=-1
        prefs.edit().putBoolean("done",true).apply()
    }
    LaunchedEffect(guideActive){
        if(!guideActive)return@LaunchedEffect
        delay(2500)
        for(i in 0 until guideVoice.stepCount){
            guideStep=i
            guideVoice.play(i)
            val t0=android.os.SystemClock.elapsedRealtime()
            while(!guideVoice.isDone() && android.os.SystemClock.elapsedRealtime()-t0<30000){
                if(menu)guideVoice.pause() else if(guideVoice.isPaused())guideVoice.resume()
                delay(100)
            }
            if(!guideActive)break
            delay(350)
        }
        if(guideActive){
            guideActive=false
            guideStep=-1
            prefs.edit().putBoolean("done",true).apply()
        }
    }
    val t=clock.floatValue
    val zoom=level
    val angle=yaw
    val open=menu
    SpatialView(modifier=Modifier.fillMaxSize(),
        attachments={
            AttachmentPanel("deck"){Deck(clock){menu=false}}
            AttachmentPanel("guide"){GuideOverlay(guideStep,guideVoice.stepCount){skipGuide()}}
        },
        initial={content,panels->
            panels.entity("deck")?.let{
                it.enabled=false
                it.components[TransformComponent::class.java]?.position=Vector3(0f,1.49f,-1.04f)
                content.addEntity(it)
            }
            panels.entity("guide")?.let{
                it.enabled=false
                it.components[TransformComponent::class.java]?.position=Vector3(0f,1.32f,-1.35f)
                content.addEntity(it)
            }
            stars.forEach{
                it.components[TransformComponent::class.java]?.position=Vector3(0f,1.6f,0f)
                content.addEntity(it)
            }
            cosmos.fly(zoom,angle)
            cosmos.objects.forEach{content.addEntity(it)}
            content.addEntity(theatre.scorpion)
            content.addEntity(theatre.hunter)
        },
        update={_,panels->
            panels.entity("deck")?.enabled=open
            panels.entity("guide")?.enabled=guideActive && !open
            stars.forEach{
                it.components[TransformComponent::class.java]?.quaternion=com.pico.spatial.core.math.Quat(Vector3(0f,1f,0f),angle)
            }
            cosmos.fly(zoom,angle)
            theatre.show(if(open)t else -1f)
        })
}
