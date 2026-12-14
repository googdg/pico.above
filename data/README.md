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

## 天文校验闭环（loop 工程，M1）

真实星空 = 数据正确 × 渲染方向正确，两层分别校验，全部 PASS：

| 脚本 | 校验内容 | 结果 |
|---|---|---|
| `verify_astro.py` | RA×15 转换与 HYG 源一致、16 颗著名亮星锚定表交叉核对、星等→尺寸单调、B-V→色档单调、13 黄道覆盖、连线 HIP 完整性 | **7/7 PASS**（RA 最大误差 8.51e-07） |
| `verify_lines.py` | 对 695 条连线从「中点+轴角+长度」反解端点，与 HYG 真实星位置逐点比对 | **695/695 PASS**（最大误差 0.000127m） |
| `verify_constellations_ref.py` | 猎户座腰带三星成链、北斗七星成勺形链、天狼星/织女星/心宿二/参宿四/参宿七/北极星归属正确、13 黄道齐全 | **9/9 PASS** |
| SDK Quat 约定自检（logcat） | 绕 Z/Y 轴 90° 的 `rotateVector` 结果与标准 Rodrigues 公式一致 | **3/3 PASS** |

> `verify_lines.py` 曾在 loop 中抓到真实 bug：生成脚本把旋转轴 `cross((1,0,0),d)=(0,-dz,dy)` 误写为 `(0,dz,-dy)`，导致 693/695 段端点偏差 11m。修复后全部收敛到浮点精度。

## 星座连线资产

`app/src/main/assets/stars/constellation_lines.json`（78.6KB）：695 条线段，每条预计算
`{中点, 旋转轴, 旋转角, 长度}`，Kotlin 侧用 `Quat(axis,angle)` 把单位盒 X 轴转到线段方向，
`MeshInstancesResource` 1 次 draw call 画出全部 88 星座连线（细长盒，粗细 0.10m）。

## 关键字段（HYG）

| 字段 | 含义 |
|---|---|
| `hip` | Hipparcos 编号（与星座连线 join 键） |
| `ra` | 赤经，**小时（0–24h）**，J2000；转弧度须先 `ra * 15` 得度数 |
| `dec` | 赤纬，十进制度，J2000 |
| `mag` | 视星等 |
| `ci` | 色指数 B-V（用于星色） |
| `spect` | 光谱型 |
| `con` | 星座 IAU 三字母缩写 |
| `hr` | BSC（耶鲁亮星表）编号，非空即为 BSC 星 |

> ⚠️ `ra` 单位是**小时**不是度。历史上曾把它直接当度转弧度，导致全天球被压成 RA 0–24° 的一小条、8870 颗星全部落在相机背后（黑屏根因）。修复后转为 `ra_rad = radians(ra_hours * 15.0)`。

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
