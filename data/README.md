# 星空数据包（M0）

《星空之上》的星空渲染数据源与处理说明。所有数据均为公开权威天文数据集，可复现、可校验。

## 数据源

| 数据 | 来源 | 许可 | 用途 |
|---|---|---|---|
| HYG v4.1 星表 | https://github.com/astronexus/HYG-Database （`hyg/CURRENT/hygdata_v41.csv`） | CC BY-SA 4.0 | 119,626 颗恒星：坐标 / 星等 / 色温 / 星座归属 |
| 星座连线 + IAU 边界 | Stellarium `skycultures/modern/index.json` | GPL-2.0+ | 88 星座连线（695 线段）+ IAU 边界（781 边） |

> 合规要求：发布/提交时需按各自许可保留署名与共享条款。

## 校验结果（`validate_data.py`）

- 总星数 **119,626**；BSC 亮星（`hr` 非空）**9,041**；mag ≤ 6.5 亮星 **8,921**；有专名星 **465**
- 星座 **88** 个；连线端点 HIP **710** 个，与 HYG 匹配率 **100%**（0 缺失）
- 黄道 **13** 星座（含蛇夫座）全部覆盖

## 关键字段（HYG）

| 字段 | 含义 |
|---|---|
| `hip` | Hipparcos 编号（与星座连线 join 键） |
| `proper` | 恒星专名（Antares、Betelgeuse 等） |
| `ra` / `dec` | 赤经 / 赤纬，十进制度，J2000 |
| `mag` | 视星等 |
| `ci` | 色指数 B-V（用于星色） |
| `spect` | 光谱型 |
| `con` | 星座 IAU 三字母缩写 |
| `hr` | BSC（耶鲁亮星表）编号，非空即为 BSC 星 |

## 坐标系注意

- 恒星坐标：**J2000.0**（HYG）
- IAU 边界：**B1875.0**（Stellarium edges）
- 两者需做岁差转换后才能做「点是否在某星座边界内」判定；渲染统一用 J2000，边界在数据预处理阶段转换。

## 渲染基准方法论（M0 预研 → M1 实测）

目标：≥5000 星点稳定 90fps（帧耗时 P95 < 11.1ms）。

- 方案：Spatial SDK `MeshInstancesResource` 批量实例化，全部星点 1 次 draw call；星点用点精灵。
- LOD：按视星等 / 距离分层，远景降采样。
- 实测矩阵：5k / 10k / 20k / 50k / 100k 点，各测帧耗时，找性能拐点。
- 实测位置：M1 空间基座项目跑通后，在 PICO Space Pro 真机/模拟器上量测 FrameTiming。
