package com.picospace.above.content

import android.media.MediaPlayer
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import org.json.*

private val gold = Color(0xffffd497)
private val ice = Color(0xffb6ddff)

@Composable private fun label(s:String,n:Int=18,c:Color=Color.White) {
    BasicText(s,style=TextStyle(color=c,fontSize=n.sp,lineHeight=(n+7).sp))
}
@Composable private fun chip(s:String,on:Boolean=false,action:()->Unit) {
    Box(Modifier.background(if(on) gold else Color(0xff203652),RoundedCornerShape(22.dp))
        .clickable(onClick=action).padding(15.dp,10.dp)){
        label(s,16,if(on) Color(0xff101a30) else ice)
    }
}
@Composable fun Deck(clock:MutableFloatState, close:()->Unit){
    val assets=LocalContext.current.assets
    fun file(path:String)=assets.open(path).bufferedReader().use{it.readText()}
    val cards=remember{JSONArray(file("cards.json"))}
    val charts=remember{JSONObject(file("charts.json"))}
    val names=remember{JSONObject(file("names.json"))}
    val codes=remember{(0..12).map{cards.getJSONArray(it).getString(0)}+charts.keys().asSequence().toList().sorted().filter{code->(0..12).none{cards.getJSONArray(it).getString(0)==code}}}
    var index by remember{mutableIntStateOf(7)}
    var page by remember{mutableIntStateOf(4)}
    var small by remember{mutableStateOf(false)}
    var muted by remember{mutableStateOf(false)}
    var time by remember{mutableIntStateOf(-1)}
    var paused by remember{mutableStateOf(false)}
    var why by remember{mutableStateOf(false)}
    LaunchedEffect(Unit){
        if(assets.list("")?.contains("showcase.txt")==true){
            delay(4500)
            time=0
        }
    }
    val music=remember{MediaPlayer()}
    DisposableEffect(Unit){
        val fd=assets.openFd("audio/bgm-starfield-roaming.m4a")
        runCatching{
            music.setDataSource(fd.fileDescriptor,fd.startOffset,fd.length)
            music.isLooping=true
            music.prepare()
            music.start()
        }
        AudioMixer.attach(music)
        onDispose{
            AudioMixer.detach(music)
            runCatching{music.release()}
            runCatching{fd.close()}
        }
    }
    LaunchedEffect(time in 0..299,paused,time<0){
        if(time<0) {clock.floatValue=-1f;return@LaunchedEffect}
        if(paused)return@LaunchedEffect
        val start=android.os.SystemClock.elapsedRealtime()-time*100L
        while(time<300){
            val ms=(android.os.SystemClock.elapsedRealtime()-start).coerceAtMost(30000)
            clock.floatValue=ms/1000f
            time=(ms/100).toInt()
            delay(33)
        }
    }
    val code=codes[index]
    val card=cards.optJSONArray(index)
    val shape=RoundedCornerShape(30.dp)
    Column(Modifier.width(if(small) 200.dp else 760.dp)
        .background(Brush.linearGradient(listOf(Color(0xf2142946),Color(0xf2091025))),shape)
        .border(1.dp,Color(0x706facdc),shape).padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        if(small) chip("✦   展开星图"){small=false}
        else {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                label("星 空 之 上    /    A B O V E",18,ice)
                chip(if(muted)"开启音乐" else "静音"){muted=!muted;if(muted)music.pause() else music.start()}
                chip("返回宇宙"){clock.floatValue=-1f;time=-1;close()}
            }
            if(time>=0){
                label(if(why)"参商不相见 · 为什么" else "参商不相见     /     ${time/10} s",26,gold)
                if(!why)Canvas(Modifier.fillMaxWidth().height(4.dp)){
                    drawRect(ice.copy(alpha=.2f))
                    drawRect(gold,size=androidx.compose.ui.geometry.Size(size.width*time/300f,size.height))
                }
                if(why){
                    label("中国人把同一对星讲成两个不和的兄弟 —— 参与商，「人生不相见，动如参与商」。心宿二就是「商星」。",17,ice)
                    label("巴比伦人更早，管这只蝎子叫 GIR.TAB，管猎户那一片叫「天牧人」。",17,ice)
                    label("天蝎座与猎户座在天球上几乎相对，一升一落是真实的天文事实。",17,ice)
                    label("同一片星空，三层故事，谁也没骗你。",20,gold)
                }else{
                    label(when(time){
                        in 0..49->"夏天抬头，南边低空有只大蝎子 —— 天蝎座。";
                        in 50..99->"希腊人说，就是它蜇死了猎人俄里翁。";
                        in 100..149->"后来宙斯把猎人和蝎子都放上了天，";
                        in 150..199->"却把它们放在天球的两头：";
                        in 200..249->"天蝎升起，猎户就落下；猎户升起，天蝎就沉进地底。";
                        else->"这场架，打了几千年，谁也没再见着谁。";
                    })
                }
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    if(why){
                        chip("返回剧场"){why=false}
                    }else{
                        chip("返回天蝎座"){paused=false;time=-1}
                        if(time<300)chip(if(paused)"继续" else "暂停"){paused=!paused}
                        if(time==300)chip("再看一次",true){time=0}
                        chip("为什么",true){why=true}
                    }
                }
            } else {
                Row(horizontalArrangement=Arrangement.spacedBy(24.dp)){
                    Canvas(Modifier.size(208.dp)){
                        drawCircle(Brush.radialGradient(listOf(Color(0x553b81cf),Color.Transparent)))
                        drawCircle(ice.copy(alpha=.22f),style=androidx.compose.ui.graphics.drawscope.Stroke(1f))
                        drawChart(charts.getJSONArray(code),center,size.width*.76f,gold)
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                        label(if(card!=null) "${card.getString(1)}   ${card.getString(2)}" else "${names.getString(code)}座   /   $code",29,gold)
                        if(card!=null){
                            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                listOf("星象","希腊","巴比伦","中国","拾趣").forEachIndexed{i,s->chip(s,page==i+3){page=i+3}}
                            }
                            label(card.getString(page))
                        }else label("IAU 缩写   $code    ·    ${charts.getJSONArray(code).length()/2} 段连线\n\n星图按恒星位置投影，金色节点标出连线端点。",18,ice)
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                    chip("‹  上一座"){index=(index+87)%88}
                    label("${index+1}  /  88",17,ice)
                    chip("下一座  ›"){index=(index+1)%88}
                    chip("黄道 13 座"){index=0}
                    chip("参商剧场  ▶",true){index=7;time=0}
                }
            }
        }
    }
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChart(points:JSONArray,o:Offset,s:Float,c:Color){
    fun point(i:Int)=points.getJSONArray(i).let{o+Offset(it.getDouble(0).toFloat()*s,it.getDouble(1).toFloat()*s)}
    for(i in 0 until points.length() step 2)drawLine(c.copy(alpha=.68f),point(i),point(i+1),1.4.dp.toPx())
    for(i in 0 until points.length()){
        val p=point(i)
        drawCircle(c.copy(alpha=.12f),7.dp.toPx(),p)
        drawCircle(c,2.6.dp.toPx(),p)
    }
}
