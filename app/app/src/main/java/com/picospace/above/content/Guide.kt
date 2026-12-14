package com.picospace.above.content

import android.content.res.AssetFileDescriptor
import android.content.res.AssetManager
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// —— 全局音频混音：引导语音播放时压低背景音乐（语音 Ducking）——
object AudioMixer {
    private const val BASE = 0.22f
    @Volatile private var bgm: MediaPlayer? = null
    @Volatile private var ducking = false

    fun attach(mp: MediaPlayer) {
        bgm = mp
        apply()
    }

    fun detach(mp: MediaPlayer) {
        if (bgm === mp) bgm = null
    }

    fun duck(on: Boolean) {
        ducking = on
        apply()
    }

    private fun apply() {
        val v = if (ducking) 0.04f else BASE
        bgm?.setVolume(v, v)
    }
}

// —— 引导语音播放器：顺序播放「豆包小姐姐」guide-XX.wav ——
class GuideVoice(private val assets: AssetManager) {
    enum class State { IDLE, PLAYING, PAUSED, DONE }

    // P1/P2（钉墙/时间轴/星空墙 = guide-08/09/10）本版未实现，暂不接入。
    private val files = listOf(
        "audio/guide/guide-01-look-up.wav",
        "audio/guide/guide-02-point-scorpius.wav",
        "audio/guide/guide-03-pinch-zoom.wav",
        "audio/guide/guide-04-tap-antares.wav",
        "audio/guide/guide-05-theater.wav",
        "audio/guide/guide-06-why.wav",
        "audio/guide/guide-07-pinch-back.wav",
        "audio/guide/guide-11-finish.wav",
    )
    val stepCount get() = files.size

    @Volatile var state = State.IDLE
        private set

    private var player: MediaPlayer? = null
    private var afd: AssetFileDescriptor? = null

    fun play(index: Int) {
        if (index !in files.indices) {
            state = State.DONE
            return
        }
        release()
        try {
            val fd = assets.openFd(files[index])
            afd = fd
            val mp = MediaPlayer()
            mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
            mp.setOnCompletionListener { state = State.DONE }
            mp.setOnErrorListener { _, _, _ -> state = State.DONE; true }
            AudioMixer.duck(true)
            mp.prepare()
            mp.start()
            player = mp
            state = State.PLAYING
        } catch (e: Exception) {
            release()
            state = State.DONE
        }
    }

    fun pause() {
        if (state == State.PLAYING) {
            runCatching { player?.pause() }
            state = State.PAUSED
            AudioMixer.duck(false)
        }
    }

    fun resume() {
        if (state == State.PAUSED) {
            runCatching { player?.start() }
            state = State.PLAYING
            AudioMixer.duck(true)
        }
    }

    fun stop() {
        release()
        state = State.IDLE
    }

    fun isDone() = state == State.DONE
    fun isPaused() = state == State.PAUSED

    private fun release() {
        player?.let { runCatching { it.release() } }
        player = null
        runCatching { afd?.close() }
        afd = null
        AudioMixer.duck(false)
    }
}

private val ice = Color(0xffb6ddff)
private val gold = Color(0xffffd497)

val guideCaptions = listOf(
    "抬头看看头顶，星空正环绕着你",
    "转头看看四周，找找那只发光的蝎子",
    "双手捏合、向外拉开，把它拉近看",
    "这颗红星叫心宿二，在星图里找它",
    "打开星图，点「参商剧场」看背后的故事",
    "同一片星，有 星象 / 希腊 / 巴比伦 / 中国 四层故事",
    "双手合拢，回到整片天空",
    "现在，整片星空都是你的了",
)

@Composable
fun GuideOverlay(step: Int, total: Int, onSkip: () -> Unit) {
    if (step < 0) return
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .width(580.dp)
            .background(Color(0xE6101E38), shape)
            .border(1.dp, Color(0x707facdc), shape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("新手引导 · 豆包小姐姐", style = TextStyle(color = ice, fontSize = 15.sp))
            BasicText("${step + 1} / $total", style = TextStyle(color = gold, fontSize = 15.sp))
        }
        BasicText(
            guideCaptions.getOrElse(step) { "" },
            style = TextStyle(color = Color.White, fontSize = 20.sp, lineHeight = 28.sp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(
                    Modifier
                        .size(if (i == step) 14.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (i == step) gold else ice.copy(alpha = 0.3f)),
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xff203652))
                .clickable(onClick = onSkip)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            BasicText("跳过引导 ›", style = TextStyle(color = ice, fontSize = 15.sp))
        }
    }
}
