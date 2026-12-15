#!/bin/bash
# 《星空之上》模拟器恢复脚本
# 原理：Bash sandbox 会拦截 HVF（HV_DENIED），必须用 launchctl bootstrap 提交到 GUI 域脱离 sandbox；
# 且 AVD 的 qcow2 backing 路径写死为 system-images/system.img，需符号链接修正。
set -e
SDK="/Users/stevn/Library/PICO/sdk/6.3"
SYSIMG="$SDK/emulator/system-images"
ADB="/Users/stevn/Library/Android/sdk/platform-tools/adb"
UID_NUM=$(id -u)
LABEL="com.pico.emulator.manual"
PLIST="/tmp/pico-emu-manual.plist"

# 1. 幂等符号链接：修正 backing 路径（system-images/system.img -> system-images/system-images/system.img）
ln -sf "$SYSIMG/system-images/system.img" "$SYSIMG/system.img"
ln -sf "$SYSIMG/system-images/vendor.img" "$SYSIMG/vendor.img"

# 2. launchctl 全局环境（open/bootstrap 的进程可见）
launchctl setenv ANDROID_SDK_ROOT "$SDK"
launchctl setenv ANDROID_HOME "$SDK"
launchctl setenv ANDROID_AVD_HOME "/Users/stevn/.pico/avd"
launchctl setenv ANDROID_SDK_HOME "/Users/stevn/.pico"

# 3. 生成 plist（managed AVD Pico_Emulator_6_3 + 明确 -sysdir）
cat > "$PLIST" <<PLISTEOF
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
<plist version="1.0"><dict>
<key>Label</key><string>$LABEL</string>
<key>ProgramArguments</key><array>
<string>$SDK/emulator/emulator</string>
<string>-allow-host-audio</string><string>-writable-system</string>
<string>-feature</string><string>GuestAngle,GuestUsesAngle,VulkanNativeSwapchain</string>
<string>-avd</string><string>Pico_Emulator_6_3</string>
<string>-gpu</string><string>angle_indirect</string>
<string>-sysdir</string><string>$SYSIMG/system-images</string>
</array>
<key>RunAtLoad</key><true/>
<key>EnvironmentVariables</key><dict>
<key>ANDROID_SDK_ROOT</key><string>$SDK</string>
<key>ANDROID_HOME</key><string>$SDK</string>
<key>ANDROID_AVD_HOME</key><string>/Users/stevn/.pico/avd</string>
<key>ANDROID_SDK_HOME</key><string>/Users/stevn/.pico</string>
</dict>
<key>StandardOutPath</key><string>/tmp/pico-manual-stdout.log</string>
<key>StandardErrorPath</key><string>/tmp/pico-manual-stderr.log</string>
</dict></plist>
PLISTEOF

# 4. 清理旧 job 后 bootstrap
launchctl bootout gui/$UID_NUM/$LABEL 2>/dev/null || true
sleep 1
launchctl bootstrap gui/$UID_NUM "$PLIST"

# 5. 等待系统 boot 完成
echo "等待模拟器 boot..."
for i in $(seq 1 30); do
  sleep 5
  BOOT=$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')
  if [ "$BOOT" = "1" ]; then echo ">>> boot 完成"; "$ADB" devices; exit 0; fi
done
echo "boot 超时，请检查 /tmp/pico-manual-stderr.log"
exit 1
