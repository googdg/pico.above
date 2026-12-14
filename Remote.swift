import Cocoa
let app=NSApplication.shared
app.setActivationPolicy(.regular)
let panel=NSPanel(contentRect:NSRect(x:0,y:0,width:284,height:294),styleMask:[.titled,.closable,.utilityWindow],backing:.buffered,defer:false)
panel.title="星空之上    /    星旅遥控器"
panel.appearance=NSAppearance(named:.darkAqua)
panel.isFloatingPanel=true
panel.hidesOnDeactivate=false
panel.level = .floating
panel.collectionBehavior=[.canJoinAllSpaces,.fullScreenAuxiliary]
if let rect=NSScreen.main?.visibleFrame {panel.setFrameTopLeftPoint(NSPoint(x:rect.maxX-312,y:rect.maxY-60))}
let status=NSTextField(labelWithString:"连续点按 ＋ 或 − 可多次穿越")
status.frame=NSRect(x:12,y:8,width:260,height:23)
status.alignment = .center
status.textColor = .systemTeal
panel.contentView!.addSubview(status)
let queue=DispatchQueue(label:"Orbit")
let package="com.picospace.above.explorer.orbit"
class Pilot:NSObject,NSApplicationDelegate{
    func applicationShouldTerminateAfterLastWindowClosed(_ sender:NSApplication)->Bool {true}
    @objc func fly(_ button:NSButton){
        let key=button.identifier!.rawValue
        let title=button.title
        queue.async{
            let p=Process()
            p.executableURL=FileManager.default.homeDirectoryForCurrentUser.appendingPathComponent("Library/Android/sdk/platform-tools/adb")
            p.arguments=["-s","emulator-5554","shell","am","broadcast","-a","com.picospace.above.FLIGHT","-p",package,"--es","key",key]
            let log=Pipe()
            p.standardOutput=log
            p.standardError=log
            do {try p.run();p.waitUntilExit()} catch {DispatchQueue.main.async{status.stringValue="未找到 Android SDK"};return}
            let ok=p.terminationStatus==0
            DispatchQueue.main.async{status.stringValue=ok ? "已发送 · "+title : "请检查模拟器连接"}
        }
    }
}
let pilot=Pilot()
app.delegate=pilot
let items=[("−   退远","out"),("＋   拉近","in"),("↶   左转","left"),("↷   右转","right"),("银河系","home"),("太阳系","solar"),("土星环","saturn"),("故事开关","menu"),("定点停留","stop"),("自动往返","auto")]
for (i,item) in items.enumerated(){
    let b=NSButton(title:item.0,target:pilot,action:#selector(Pilot.fly(_:)))
    b.identifier=NSUserInterfaceItemIdentifier(item.1)
    b.frame=NSRect(x:12+i%2*132,y:244-i/2*51,width:127,height:42)
    b.bezelStyle = .rounded
    b.controlSize = .large
    panel.contentView!.addSubview(b)
}
panel.makeKeyAndOrderFront(nil)
app.activate(ignoringOtherApps:true)
app.run()
