# 天剑（Tianjian）

Minecraft **1.21.1** / NeoForge **21.1.248** 的剑主题核心模组。

它只负责"剑本身"——剑的实体、品阶、灵性、功德与道途、以及一套**可替换的伤害接口**。
具体一把剑打多少血、怪物有多硬，留给整合包去调（配置 + 数据包 + `TianjianAPI`）。

> 详细的代码分层、数据流、怎么加一把新剑，见 [`docs/工程结构说明.md`](docs/工程结构说明.md)。
> 给 AI 编码工具（DSH 等）的协作铁律见 [`AGENTS.md`](AGENTS.md)。

---

## 当前进度

| 模块 | 状态 | 说明 |
|---|---|---|
| 十二把剑物品 | ✅ | 断锋 + 五品级仙/魔各一把 + 天剑，独立"天剑"创造页签 |
| 剑数据（品阶/灵性/剑心/剑型） | ✅ | 数据组件驱动，`/tianjian set` 可现场改 |
| 伤害链 | ✅ | 灵性加权随机 + 品级倍率，公式可替换（`formulaId`） |
| 功德 / 道途 | ✅ | 登录定道，按 `entity_type` 标签分档增减，可正可负 |
| 调试工具 | ✅ | `/tianjian kit`、`dummy`、`stats`、`set` |
| 磨剑石 / 锻造台 / 镶嵌 / 淬炼 | ⏸ | 见 Obsidian《16-开发路线与暂缓项》 |
| HUD / 走火入魔 / 双刀流 | ⏸ | 未开工 |

---

## 快速开始

```powershell
# 一键检查 + 构建（缓存齐时全程离线）
.\tools\build.ps1

# 构建并启动客户端
.\tools\build.ps1 -Run

# 强制联网（升级 NeoForge / 加依赖时）
.\tools\build.ps1 -Online
```

离线构建、镜像源、缓存迁移的完整说明见 [`docs/离线构建指南.md`](docs/离线构建指南.md)。

---

## 目录结构

```
tianjian/
├─ build.gradle                     构建脚本（仓库已重写到 neoforged.forgecdn.net 镜像）
├─ gradle.properties                版本号 + 模组元信息（mod_id / mod_name / mod_group_id）
├─ AGENTS.md                        AI 协作铁律：构建、命名、上下文纪律、交接协议
├─ docs/
│   ├─ 工程结构说明.md              代码分层、数据流、扩展指引
│   └─ 离线构建指南.md              无代理环境下怎么构建、缓存怎么备份迁移
├─ tools/
│   ├─ build.ps1                    一键检查 + 构建
│   └─ README.md                    脚本用法
├─ .loop/                           与 AI 的交接目录（不入 git，见下）
└─ src/main/
    ├─ java/com/polarisbam/tianjian/
    │   ├─ TianjianMod.java         主入口：挂注册表、事件、配置
    │   ├─ TianjianModClient.java   客户端入口
    │   ├─ TianjianConfig.java      通用配置
    │   ├─ api/                     对外接口（TianjianAPI）
    │   ├─ combat/                  伤害链、公式、预览、击杀功德
    │   ├─ command/                 /tianjian 命令族、调试工具、标签
    │   ├─ compat/                  第三方战斗模组兼容
    │   ├─ data/                    剑数据、品阶、属性、剑型
    │   ├─ item/                    剑物品类
    │   ├─ registry/                物品注册、数据组件、创造页签
    │   ├─ state/                   玩家状态（功德、道途、Attachment）
    │   ├─ client/                  客户端 tooltip
    │   └─ util/                    格式化工具
    └─ resources/
        ├─ assets/tianjian/lang/            zh_cn / en_us
        ├─ assets/tianjian/models/item/     12 个占位模型
        └─ data/tianjian/tags/entity_type/  敌对分档 + 功德扣除标签
```

---

## 十二把剑

品阶 `tier` 0~4 对应 `SwordTier`：凡品 / 良品 / 灵品 / 宝品 / 神品。
灵性 `spirit`（0~100）越高，单刀越容易打出区间上限（见 `docs/工程结构说明.md` 的公式）。

| 物品 id | 名字 | 剑型 | 品阶 | 伤害区间 | 灵性 | 攻速 | 耐久 |
|---|---|---|---|---|---|---|---|
| `broken_sword` | 断锋 | 天 | 凡品 | 6–10 | 0 | 1.60 | 200 |
| `sufeng_sword` | 素锋 | 仙 | 凡品 | 14–22 | 25 | 1.60 | 300 |
| `hanya_sword` | 寒鸦 | 魔 | 凡品 | 17–27 | 0 | 1.60 | 320 |
| `qingshuang_sword` | 青霜 | 仙 | 良品 | 33–51 | 45 | 1.70 | 500 |
| `shiyue_sword` | 蚀月 | 魔 | 良品 | 38–58 | 10 | 1.70 | 540 |
| `zhaoxue_sword` | 照雪 | 仙 | 灵品 | 56–84 | 60 | 1.80 | 700 |
| `zhegu_sword` | 折骨 | 魔 | 灵品 | 63–100 | 20 | 1.80 | 760 |
| `baihong_sword` | 白虹 | 仙 | 宝品 | 88–132 | 70 | 1.85 | 1000 |
| `xuehe_sword` | 血河 | 魔 | 宝品 | 100–150 | 30 | 1.85 | 1080 |
| `zidian_sword` | 紫电 | 仙 | 神品 | 140–210 | 85 | 1.95 | 1400 |
| `yin_xue_sword` | 饮血 | 魔 | 神品 | 152–228 | 45 | 1.95 | 1500 |
| `tian_sword` | 天剑 | 天 | 神品 | 168–252 | 100 | 2.00 | 2000 |

数值定义在 `data/SwordGrades.java`，改数值只改那一处。
天剑单刀期望 ≈ **438.9**（灵性加权后），是全部剑的天花板。

---

## 常用命令

全部需要权限等级 2（OP）。

```
/tianjian stats                         查看手持剑的完整数据与期望伤害
/tianjian set tier|dmgMin|dmgMax|damage|spirit|spiritFloor|swift|bladeType|swordHeart <值>
/tianjian kit [--clear]                 拿一套调试剑，或收回
/tianjian dummy [1-8]|clear             生成训练木桩（不计功德）
```

---

## 配置

配置文件：`run/config/tianjian-common.toml`（首次启动生成，**改默认值不会覆盖已有文件**）。

| 键 | 默认 | 作用 |
|---|---|---|
| `spirit.exponentScale` | 50.0 | 灵性指数分母，越小灵性越强 |
| `damage.formulaId` | `tianjian:default` | 当前生效的伤害公式 |
| `damage.clampEnabled` / `clampMin` / `clampMax` | false / 0.5 / 1.3 | 是否把伤害比值夹到区间内 |
| `combat.speedPerSwift` | 0.05 | 每点 swift 加的攻速 |
| `combat.maxAttackSpeed` | 2.0 | 攻速上限（受原版无敌帧约束） |
| `merit.initialMerit` | 100 | 定道初始功德（内部刻度 10 = 显示 1.0） |
| `merit.gainTier1~4` | 2 / 3 / 6 / 10 | 敌对生物分档功德 |
| `merit.lossPerTaggedKill` | 150 | 击杀 `merit_loss` 标签实体的扣分 |
| `merit.allowPathChange` | false | 是否允许改道途 |

---

## 协作方式

- **只有 `main` 一个分支**，业务代码直接提交到 `main`（旧模板的 `mod/<modid>` 约定已作废，见 `AGENTS.md` §9）。
- 与 AI 的交接走 `.loop/`（不入 git）：`next-task.md` 派活、`report.md` 回报、`state.md` 记硬事实。
- 构建**默认离线**：`gradlew.bat build --offline`，联网要显式加 `-Online`。

---

## 版本要求

| 项 | 版本 |
|---|---|
| JDK | 21 |
| Gradle（wrapper） | 9.2.1 |
| ModDevGradle | 2.0.149 |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.248 |
| Parchment | 1.21.1 / 2024.11.17 |
