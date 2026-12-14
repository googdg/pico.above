#!/usr/bin/env python3
"""经典星座结构交叉校验（loop 核心 #3）。

不依赖 Stellarium 单一来源，改用「天文常识锚点」核对星座连线的拓扑结构：
  - 猎户座腰带三星必须连成一条链（Alnitak-Alnilam-Mintaka）
  - 北斗七星（大熊座）七颗星必须连成勺形链
  - 天琴座织女星、天蝎座心宿二、大犬座天狼星必须是其所在星座的连线节点
  - 猎户座参宿四/参宿七必须同属猎户座连线
这些 HIP 编号是全天著名亮星的公开标准编号，可作为独立权威锚点。
"""
import json
import os

BASE = os.path.dirname(os.path.abspath(__file__))
CONS = os.path.join(BASE, "constellations", "modern-index.json")

# 著名亮星标准 HIP 编号（公开天文常识锚点）
STARS = {
    "天狼星 Sirius": 32349,       # 大犬座 CMa
    "织女星 Vega": 91262,         # 天琴座 Lyr
    "心宿二 Antares": 80763,      # 天蝎座 Sco
    "参宿四 Betelgeuse": 27989,   # 猎户座 Ori
    "参宿七 Rigel": 24436,        # 猎户座 Ori
    "参宿五 Bellatrix": 25336,    # 猎户座 Ori
    "腰带一 Alnitak": 26727,      # 猎户座 Ori
    "腰带二 Alnilam": 26311,      # 猎户座 Ori
    "腰带三 Mintaka": 25930,      # 猎户座 Ori
    "北极星 Polaris": 11767,      # 小熊座 UMi
    "北斗天枢 Dubhe": 54061,      # 大熊座 UMa
    "北斗天璇 Merak": 53910,      # 大熊座 UMa
    "北斗天玑 Phecda": 58001,     # 大熊座 UMa
    "北斗天权 Megrez": 59774,     # 大熊座 UMa
    "北斗玉衡 Alioth": 62956,     # 大熊座 UMa
    "北斗开阳 Mizar": 65378,      # 大熊座 UMa
    "北斗摇光 Alkaid": 67301,     # 大熊座 UMa
}


def build_graph(cons):
    """返回 {星座缩写: 无向邻接表(hip->set(hip))} 和 {hip: 星座缩写}"""
    graph = {}
    hip_con = {}
    for c in cons:
        cid = c["id"].split()[-1]
        adj = {}
        for line in c["lines"]:
            for i in range(len(line) - 1):
                a, b = line[i], line[i + 1]
                adj.setdefault(a, set()).add(b)
                adj.setdefault(b, set()).add(a)
                hip_con[a] = cid
                hip_con[b] = cid
        graph[cid] = adj
    return graph, hip_con


def chain(adj, seq):
    """seq 是否在 adj 中连成一条链（顺序或逆序）"""
    def ok(s):
        return all(adj.get(s[i], set()).__contains__(s[i + 1]) for i in range(len(s) - 1))
    return ok(seq) or ok(list(reversed(seq)))


def main():
    cons = json.load(open(CONS))["constellations"]
    graph, hip_con = build_graph(cons)
    checks = []
    fails = 0

    # 1) 猎户座腰带三星成链
    belt = [STARS["腰带一 Alnitak"], STARS["腰带二 Alnilam"], STARS["腰带三 Mintaka"]]
    ok = chain(graph["Ori"], belt)
    checks.append(("猎户座腰带三星(Alnitak-Alnilam-Mintaka)连成链", ok))
    fails += 0 if ok else 1

    # 2) 北斗七星成链（顺序：天枢-天璇-天玑-天权-玉衡-开阳-摇光）
    dipper = [STARS[k] for k in ["北斗天枢 Dubhe", "北斗天璇 Merak", "北斗天玑 Phecda",
                                 "北斗天权 Megrez", "北斗玉衡 Alioth", "北斗开阳 Mizar", "北斗摇光 Alkaid"]]
    ok = chain(graph["UMa"], dipper)
    checks.append(("北斗七星(大熊座)七颗连成勺形链", ok))
    fails += 0 if ok else 1

    # 3) 著名亮星必须出现在正确星座的连线节点
    star_con = {
        "天狼星 Sirius": "CMa", "织女星 Vega": "Lyr", "心宿二 Antares": "Sco",
        "参宿四 Betelgeuse": "Ori", "参宿七 Rigel": "Ori", "北极星 Polaris": "UMi",
    }
    for name, cid in star_con.items():
        hip = STARS[name]
        ok = hip_con.get(hip) == cid and hip in graph[cid]
        checks.append((f"{name} 是 {cid} 连线节点", ok))
        fails += 0 if ok else 1

    # 4) 13 黄道星座齐全（用户拍板的深层故事卡范围）
    zodiac = ["Ari", "Tau", "Gem", "Cnc", "Leo", "Vir", "Lib", "Sco", "Oph", "Sgr", "Cap", "Aqr", "Psc"]
    ok = all(z in graph and graph[z] for z in zodiac)
    checks.append(("13 黄道星座全部有连线", ok))
    fails += 0 if ok else 1

    for name, ok in checks:
        print(f"{'PASS' if ok else 'FAIL'}  {name}")
    print(f"RESULT: {'PASS' if fails == 0 else 'FAIL'}  ({len(checks) - fails}/{len(checks)})")
    if fails:
        raise SystemExit(1)


if __name__ == "__main__":
    main()
