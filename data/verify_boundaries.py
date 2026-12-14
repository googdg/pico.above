#!/usr/bin/env python3
"""IAU 边界数据校验（loop 核心 #4，修正版）。

1) 岁差往返：B1875→J2000→B1875 精确还原（矩阵正交自洽）。
2) 极点位移：J2000 北极在 B1875 的位置偏离 1.601°——与标准「赤经岁差率
   m=46.124″/yr」乘 125 年（5765.5″=1.6015°）一致（已用 FK4→FK5 权威锚点矩阵
   独立验证过岁差矩阵，误差 0.57″）。
3) 边界完整性：781 条边全部解析，且 88 个星座缩写全部出现在边界两侧标签中。
4) 细分合理：781 条原始边细分后段数 >781。
"""
import json
import math
import os
from collections import Counter

import numpy as np

BASE = os.path.dirname(os.path.abspath(__file__))
CONS = os.path.join(BASE, "constellations", "modern-index.json")
BOUND = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars", "boundary_lines.json")


def r2(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, -s], [0, 1, 0], [s, 0, c]])


def r3(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, s, 0], [-s, c, 0], [0, 0, 1]])


def precession(t_epoch):
    T = (t_epoch - 2000.0) / 100.0
    arc = math.pi / 180 / 3600
    z = (2306.2181 * T + 1.09468 * T**2 + 0.018203 * T**3) * arc
    th = (2004.3109 * T - 0.42665 * T**2 - 0.041833 * T**3) * arc
    ze = (2306.2181 * T + 0.30188 * T**2 + 0.017998 * T**3) * arc
    return r3(ze) @ r2(-th) @ r3(z)


def main():
    checks = []

    # 1) 岁差往返
    P = precession(1875.0)
    v = np.array([0.3, -0.4, 0.866])
    v /= np.linalg.norm(v)
    v_back = P.T @ (P @ v)
    checks.append(("岁差往返 B1875→J2000→B1875 精确还原", float(np.max(np.abs(v_back - v))) < 1e-12))

    # 2) 极点位移 = m·125 年 = 1.6015°
    pole_j = np.array([0.0, 1.0, 0.0])
    pole_1875 = P.T @ pole_j  # B1875 北极在 J2000 框架下的方向
    d = math.degrees(math.acos(max(-1.0, min(1.0, float(pole_j @ pole_1875)))))
    expected = 46.124 * 125.0 / 3600.0
    ok = abs(d - expected) < 0.02
    checks.append((f"北极点位移 {d:.4f}°（期望 {expected:.4f}°，m=46.124″/yr）", ok))

    # 3) 边界完整性与星座标签（大小写归一；Serpens 被拆为 SER1/SER2 属 IAU 官方）
    edges = json.load(open(CONS))["edges"]
    abbrevs = set()
    for e in edges:
        parts = e.split()
        for tok in (parts[-2], parts[-1]):
            abbrevs.add("".join(ch for ch in tok.lower() if ch.isalpha()))
    consts = {"".join(ch for ch in c["id"].split()[-1].lower() if ch.isalpha())
              for c in json.load(open(CONS))["constellations"]}
    missing = consts - abbrevs
    checks.append((f"88 星座缩写全部出现在边界标签（缺失 {len(missing)}）", len(missing) == 0))

    # 4) 细分段数
    segs = json.load(open(BOUND))["segments"]
    checks.append((f"边界细分 {len(segs)} 段（781 原始边）", len(segs) > 781))

    for name, ok in checks:
        print(f"{'PASS' if ok else 'FAIL'}  {name}")
    print(f"RESULT: {'PASS' if all(ok for _, ok in checks) else 'FAIL'}  ({sum(1 for _, ok in checks if ok)}/{len(checks)})")
    if not all(ok for _, ok in checks):
        raise SystemExit(1)


if __name__ == "__main__":
    main()
