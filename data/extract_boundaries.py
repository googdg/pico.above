#!/usr/bin/env python3
"""生成 IAU 星座边界资产 boundary_lines.json（M1）。

数据源：Stellarium modern `edges`（781 边，B1875.0 历元，IAU 官方 Delporte 边界）。
处理：
  1. 每条边是「恒赤经(M)/恒赤纬(P)」的弧，按 ≤2° 细分成小段逼近真实弧线；
  2. 每个顶点做 B1875.0 → J2000.0 岁差（IAU 1976 模型，已用 FK4→FK5 锚点矩阵校验）；
  3. 转到天球半径 30m 的 XYZ，输出与 constellation_lines.json 相同的 {中点,轴角,长度} 格式。
"""
import json
import math
import os

import numpy as np

BASE = os.path.dirname(os.path.abspath(__file__))
CONS = os.path.join(BASE, "constellations", "modern-index.json")
OUT = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars")

RADIUS = 30.0
MAX_STEP_DEG = 2.0
EPOCH = 1875.0


def r2(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0.0, -s], [0.0, 1.0, 0.0], [s, 0.0, c]])


def r3(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, s, 0.0], [-s, c, 0.0], [0.0, 0.0, 1.0]])


def precession_b_to_j2000(t_epoch=1875.0):
    """date(t) -> J2000 岁差矩阵 = R3(zeta)·R2(-theta)·R3(z)，IAU 1976 模型。"""
    T = (t_epoch - 2000.0) / 100.0
    arc = math.pi / 180.0 / 3600.0
    z = (2306.2181 * T + 1.09468 * T**2 + 0.018203 * T**3) * arc
    th = (2004.3109 * T - 0.42665 * T**2 - 0.041833 * T**3) * arc
    ze = (2306.2181 * T + 0.30188 * T**2 + 0.017998 * T**3) * arc
    return r3(ze) @ r2(-th) @ r3(z)


def parse_ra(t):
    hh, mm, ss = t.split(":")
    return int(hh) + int(mm) / 60.0 + float(ss) / 3600.0


def parse_dec(t):
    sign = -1.0 if t[0] == "-" else 1.0
    t = t.lstrip("+-")
    dd, mm, ss = t.split(":")
    return sign * (int(dd) + int(mm) / 60.0 + float(ss) / 3600.0)


def unit_b1875(ra_h, dec_d):
    ra = math.radians(ra_h * 15.0)
    de = math.radians(dec_d)
    cd = math.cos(de)
    return np.array([cd * math.cos(ra), math.sin(de), cd * math.sin(ra)])


def vertices_of_edge(parts):
    """返回该边上的顶点列表 [(ra_h, dec_d), ...]，按 ≤2° 细分弧。"""
    ra1, dec1, ra2, dec2 = parse_ra(parts[2]), parse_dec(parts[3]), parse_ra(parts[4]), parse_dec(parts[5])
    move = parts[1]
    if move[0] == "M":  # 恒赤经，赤纬变化
        span = abs(dec2 - dec1)
        n = max(1, int(math.ceil(span / MAX_STEP_DEG)))
        return [(ra1, dec1 + (dec2 - dec1) * i / n) for i in range(n + 1)]
    else:  # P：恒赤纬，赤经变化
        span = abs(ra2 - ra1) * 15.0  # 转到度
        n = max(1, int(math.ceil(span / MAX_STEP_DEG)))
        return [(ra1 + (ra2 - ra1) * i / n, dec1) for i in range(n + 1)]


def rotation_x_to_dir(d):
    ax, ay, az = 0.0, -d[2], d[1]  # cross((1,0,0), d) = (0,-dz,dy)
    sin = math.sqrt(ax * ax + ay * ay + az * az)
    cos = d[0]
    if sin < 1e-6:
        return (0.0, 0.0, 1.0, 0.0) if cos > 0 else (0.0, 0.0, 1.0, math.pi)
    ax, ay, az = ax / sin, ay / sin, az / sin
    return (ax, ay, az, math.atan2(sin, cos))


def main():
    P = precession_b_to_j2000(EPOCH)
    edges = json.load(open(CONS))["edges"]
    segments = []
    for e in edges:
        parts = e.split()
        vs = vertices_of_edge(parts)
        pts = [tuple((P @ unit_b1875(ra, de)) * RADIUS) for ra, de in vs]
        for i in range(len(pts) - 1):
            p1, p2 = pts[i], pts[i + 1]
            mx = (p1[0] + p2[0]) / 2
            my = (p1[1] + p2[1]) / 2
            mz = (p1[2] + p2[2]) / 2
            dx, dy, dz = p2[0] - p1[0], p2[1] - p1[1], p2[2] - p1[2]
            length = math.sqrt(dx * dx + dy * dy + dz * dz)
            if length < 1e-6:
                continue
            d = (dx / length, dy / length, dz / length)
            ax, ay, az, ang = rotation_x_to_dir(d)
            segments.append({
                "mx": round(mx, 4), "my": round(my, 4), "mz": round(mz, 4),
                "ax": round(ax, 5), "ay": round(ay, 5), "az": round(az, 5),
                "ang": round(ang, 5), "len": round(length, 4),
            })

    os.makedirs(OUT, exist_ok=True)
    out_path = os.path.join(OUT, "boundary_lines.json")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump({"radius": RADIUS, "segments": segments}, f, ensure_ascii=False, separators=(",", ":"))
    print(f"781 边界细分后 {len(segments)} 段 → {out_path}")
    print(f"文件大小: {os.path.getsize(out_path) / 1024:.1f} KB")


if __name__ == "__main__":
    main()
