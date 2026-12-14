#!/usr/bin/env python3
"""生成星座连线资产 constellation_lines.json（M1 空间基座）。

从 Stellarium modern 天文化（希腊/西方 88 星座传统）读取 HIP 连线，
对每条线段预计算：
  - 中点 position（天球半径 30m，与 Kotlin StarfieldBuilder.RADIUS 一致）
  - 旋转轴 axis + 角度 angle（把单位盒的 X 轴转到线段方向）
  - 长度 len
Kotlin 侧用 MeshInstancesResource 把每条线段实例化为细长盒，1 次 draw call 画完全部 695 段。
"""
import csv
import json
import math
import os

BASE = os.path.dirname(os.path.abspath(__file__))
HYG = os.path.join(BASE, "stars", "hygdata_v41.csv")
CONS = os.path.join(BASE, "constellations", "modern-index.json")
OUT = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars")

RADIUS = 30.0  # 米，与 StarfieldBuilder 保持一致


def load_hyg():
    """HIP -> (ra_hours, dec_deg)"""
    out = {}
    with open(HYG, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            hip = row.get("hip")
            if not hip:
                continue
            try:
                out[int(hip)] = (float(row["ra"]), float(row["dec"]))
            except (TypeError, ValueError):
                continue
    return out


def to_xyz(ra_hours, dec_deg):
    ra = math.radians(ra_hours * 15.0)
    dec = math.radians(dec_deg)
    cd = math.cos(dec)
    return (cd * math.cos(ra) * RADIUS, math.sin(dec) * RADIUS, cd * math.sin(ra) * RADIUS)


def rotation_x_to_dir(dx, dy, dz):
    """返回 (axis_x, axis_y, axis_z, angle_rad)：把 X 轴 (1,0,0) 旋转到单位方向 d 的轴角表示。

    axis = cross((1,0,0), d) = (0, -dz, dy)；angle = atan2(|axis|, dot(X,d))。
    该轴角满足 Rodrigues 公式 rotate(X, axis, angle) == d。
    """
    # cross((1,0,0), (dx,dy,dz)) = (0, -dz, dy)
    ax, ay, az = 0.0, -dz, dy
    sin = math.sqrt(ax * ax + ay * ay + az * az)
    cos = dx
    if sin < 1e-6:
        if cos > 0:
            return (0.0, 0.0, 1.0, 0.0)  # 同向，零旋转
        return (0.0, 0.0, 1.0, math.pi)  # 反向，绕 Z 轴 180°
    ax /= sin
    ay /= sin
    az /= sin
    angle = math.atan2(sin, cos)
    return (ax, ay, az, angle)


def main():
    hyg = load_hyg()
    cons = json.load(open(CONS))["constellations"]
    segments = []
    skipped = 0
    for c in cons:
        con_id = c["id"].split()[-1]
        for line in c["lines"]:
            for i in range(len(line) - 1):
                h1, h2 = line[i], line[i + 1]
                if h1 not in hyg or h2 not in hyg:
                    skipped += 1
                    continue
                p1 = to_xyz(*hyg[h1])
                p2 = to_xyz(*hyg[h2])
                mx = (p1[0] + p2[0]) / 2.0
                my = (p1[1] + p2[1]) / 2.0
                mz = (p1[2] + p2[2]) / 2.0
                dx = p2[0] - p1[0]
                dy = p2[1] - p1[1]
                dz = p2[2] - p1[2]
                length = math.sqrt(dx * dx + dy * dy + dz * dz)
                if length < 1e-6:
                    skipped += 1
                    continue
                dx /= length
                dy /= length
                dz /= length
                ax, ay, az, ang = rotation_x_to_dir(dx, dy, dz)
                segments.append({
                    "con": con_id,
                    "mx": round(mx, 4), "my": round(my, 4), "mz": round(mz, 4),
                    "ax": round(ax, 5), "ay": round(ay, 5), "az": round(az, 5),
                    "ang": round(ang, 5),
                    "len": round(length, 4),
                })

    os.makedirs(OUT, exist_ok=True)
    out_path = os.path.join(OUT, "constellation_lines.json")
    payload = {"radius": RADIUS, "segments": segments}
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, separators=(",", ":"))

    print(f"生成 {len(segments)} 条星座线段（跳过 {skipped}）→ {out_path}")
    print(f"文件大小: {os.path.getsize(out_path) / 1024:.1f} KB")


if __name__ == "__main__":
    main()
