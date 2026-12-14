# 星空之上 · 星旅
PICO Spatial 6.3.4 / Kotlin Compose / Android 35 arm64 / JDK 17。独立调试包 com.picospace.above.explorer.orbit。原版保留。

## 先看星空，再自己驾驶
启动 Orbit.apk 后等待星空出现，模拟器冷启动有时会黑屏约 20 秒。默认自动往返。若不适，直接定点停留。请坐着体验。
打开随附的 Mac 星旅遥控器。模拟器窗口的触控板缩放属于系统操作，请使用遥控器的拉近与退远。每次改变一个对数刻度，可连按叠加。银河系、太阳系、土星环快捷键让星区回正并平滑移动。左右转每次约 30 度，约 12 次一圈。故事开关唤出或隐藏 88 星座图鉴，含 13 黄道卡与参商剧场。自动往返恢复循环。
遥控器要求本机 Apple Silicon、~/Library/Android/sdk/platform-tools/adb 和 emulator-5554。显示“已发送”表示 ADB 发送成功。只在应用运行且场景加载完成后生效。应用仅在 debug 模式接收具备系统 DUMP 权限的调试指令。

## 头显待测
双手各自捏合，拉开前进、合拢退远。松开后重新捏合可继续。右手单独捏合左右拖动转向，左手单独长捏一秒切换故事。模拟器未能启动 HandTrackingProvider，手势、面板点击、头显实际视野与性能需实机验证。请勿用模拟器帧率推断真机表现。

## 实现范围
取自原工程的全天 8870 颗星作远景，另用 HYG v4.1 中 8671 颗有 1000 秒差距内距离数据的亮星作分层近景，两层复用同一批恒星。程序生成旋臂、河外星系、行星纹理、八行星轨道和环。航线焦点是土星，支持水平转向和往返，位置、半径、亮度、距离均为艺术化压缩，不能用于天文测量。尚不能任选恒星作为目的地或自由驾驶到任意坐标。星座连线在图鉴内显示。
目录 app/src/main/java/com/picospace/above/content 下的 Cosmos.kt 负责空间层次，StarfieldStage.kt 负责手势及遥控。./gradlew assembleDebug 构建，删除 assets/flight.txt 可关闭自动起航。Remote.swift 为遥控器源代码，使用 swiftc Remote.swift -o OrbitPilot 构建。参赛前复核原素材授权、故事文案、发布签名、启动时长和真机舒适度。
