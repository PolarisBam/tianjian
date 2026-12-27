# AGENTS.md

> 本文件由 `neoforgeItem` 工程模板提供。AI 编码工具（DSH / Claude Code / Cursor）会以 `.git` 为项目根自动读取它；
> DSH 的规则是向上查找 `.git` 目录，命中后加载同级的 `AGENTS.md`（上限 64KB）。**人也要读。**

## 0. 一句话

NeoForge 1.21.1 模组工程。**默认没有网络，一律离线构建；未经明确要求不提交、不推送。**

## 1. 技术基线（不可擅自变更）

| 项 | 版本 | 说明 |
|---|---|---|
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.248 | 与模板、本机缓存严格对齐，改前先确认缓存里有 |
| JDK | 21 | `E:\jdk21`（Temurin 21.0.13.1） |
| ModDevGradle | 2.0.149 | `build.gradle` 里写死 |
| Gradle | 9.2.1 | wrapper 已随仓库提交，勿升 |
| 映射 | official (mojmap) + parchment 1.21.1 / 2024.11.17 | |

任何版本变更都需要用户批准，并且必须先确认对应版本已经在本机 Gradle 缓存中。

## 2. 构建（默认离线，这是硬规则）

```powershell
.\tools\build.ps1              # 检查 + 编译
.\tools\build.ps1 -Run         # 编译 + 起客户端
.\gradlew.bat build --offline  # 直接调 Gradle
```

1. **一律带 `--offline`。** 报 `Could not resolve` / `No cached version ... available for offline mode` 时，把**完整缺失坐标**贴出来，不要自己去联网
2. **不许删 `build.gradle` 里那段仓库重写**（`maven.neoforged.net` → `neoforged.forgecdn.net`）。Gradle 的模块元数据是**按仓库地址分开缓存**的，删了就会在 `--offline` 下报"缓存里没有"，即使 jar 明明躺着
3. `gradle.properties` 里 `org.gradle.configuration-cache=false` 不许改（ModDevGradle 的 `CreateMinecraftArtifacts` 与配置缓存冲突）
4. 构建卡死先 `.\gradlew.bat --stop`，再重试；不要盲跑第三次
5. **一次只允许一个 `runClient` 实例**，两个实例会抢同一个 run 目录
6. 确实需要联网时（新增依赖、升 NeoForge）：先说明缺什么、要访问哪个域名，**经批准再动**

## 3. 命名一致性（最容易踩）

`mod_id` 在四处必须一致，任何一处不一致都会导致加载失败或资源丢失：

1. `gradle.properties` → `mod_id`
2. 主类 `@Mod("...")` 与 `MODID` 常量
3. `src/main/resources/assets/<mod_id>/`、`data/<mod_id>/` 目录名
4. `src/main/templates/META-INF/neoforge.mods.toml` → 用 `${mod_id}` 占位符，由 `generateModMetadata` 展开，**不用手改**

不许手工散改。模板改名脚本 `init-project.ps1` **只存在于模板母本** `E:\DSHWork\neoforgeItem\tools\`，本工程早已改名完成，**不含该脚本、也不要再跑它**（重跑会重命名包与资源目录，等于毁掉现有代码）。
真要再开一个新工程：从母本复制 → 在母本副本里跑一次改名 → 再建仓库。

## 4. 职责边界

- **只改本仓库的文件。** 模板仓库、Obsidian 知识库、其他工程的文件都不碰；确实需要改先说清楚
- **设计以 Obsidian 为准**（机制 / 数值 / 剧情 / 任务）。代码不许擅自扩设计；实现时发现设计有缺口，记进"待确认"，不要自己拍板
- **不在本仓库写设计文档。** 设计写进 Obsidian，仓库只放代码、构建脚本、必要注释
- 引用现成模组能解决的能力（战斗判定、任务书、饰品栏、配方查看）就不要自研，先在 `04-模组清单` 里查

## 5. 工作铁律

1. 未经明确要求**不 commit、不 push、不 force push、不改全局 git 配置**
2. **不删基础设施**：`LICENSE`、`.github/workflows/`、`gradlew`、`gradlew.bat`、`gradle/wrapper/`、`.gitattributes`
3. 改完必须让 `.\tools\build.ps1` 通过才算完成；跑不过就如实写"未验证"，不许含糊
4. 不擅自升级任何依赖、Gradle、JDK、NeoForge 版本
5. 中文文本文件读写一律 UTF-8：PowerShell 用 `-Encoding UTF8` / `[IO.File]::ReadAllText()`；**禁止** `Get-Content` 默认编码读完再回写
6. 大改动（加注册表、改架构、动 `build.gradle`）先给计划，等确认再动手
7. 一次只启动一个游戏客户端
8. **不许静默改系统级设置**：工作区之外的文件权限 / ACL、环境变量、注册表、防火墙、代理，
   动手前先说明原因并等确认；即使为了解除阻塞必须做，也要**单独报告 + 留可撤销备份**，不许混在功能改动里

## 6. 汇报格式（每次收尾必须用）

```
改动：<改了哪些文件 + 一句话说清>
验证：<跑了什么命令，结果如何>
未验证：<没跑 / 跑不了的东西，说清原因>
下一步：<建议动作 + 需要用户拍板的问题>
```

只要有一条"未验证"没写清楚，这次汇报就不算合格。

**汇报不只在对话里说，必须落盘**：把上面几段**覆盖写**进 `.loop/report.md`（**上限 4KB**），
并复制一份到 `.loop/history/report-<YYYYMMDD-HHmm>.md`。没写文件 = 这轮没完成。

模板见 `.loop/report-template.md`。**超 4KB 就是没按纪律写**，先删长输出再交。

## 7. 目录结构

```
.
├─ build.gradle              构建脚本（仓库已重写指向 forgecdn，勿删）
├─ gradle.properties         版本号 + 模组元信息（mod_id / mod_name / mod_group_id）
├─ gradle/wrapper/           wrapper（jar 已提交，离线必需）
├─ settings.gradle           插件仓库 + toolchain 解析
├─ docs/
│  ├─ 工程结构说明.md         包分层、数据流、加新剑要动哪几处
│  └─ 离线构建指南.md         无代理环境的构建、缓存备份与迁移
├─ tools/
│  ├─ build.ps1              一键检查 + 构建（-Run / -Online）
│  └─ README.md              脚本用法
└─ src/main/
   ├─ java/com/<作者>/<modid>/   源码
   ├─ resources/assets/<modid>/  资源（lang、模型、贴图）
   └─ templates/META-INF/neoforge.mods.toml   元数据模板（占位符展开）
```

## 8. 相关资源

- 模板仓库：<https://github.com/PolarisBam/neoforgeItem>
- 离线构建细节：`docs/离线构建指南.md`
- 开发知识库（Obsidian）：`03-知识库\MC开发\` —— 环境基线 / 离线构建 / 踩坑台账 / 新工程启动清单 / DSH 使用
- 设计文档（Obsidian）：`02-项目\<项目名>\`

## 9. 分支约定

**本工程只有一个分支 `main`，业务代码直接提交到 `main`。**

旧模板约定（`main` 纯模板基线 / 业务走 `mod/<modid>`）**已作废**：本工程是从模板生成后单独建立的仓库，不再承担模板维护职责，再开开发分支只会让"代码在哪个分支"变成新的记忆负担。

## 10. 交接协议（`.loop/`，唯一状态来源）

本工程靠一个不进 git 的交接目录与外部协作者通信，**这比对话历史更可靠**：

| 文件 | 谁写 | 谁读 | 说明 |
|---|---|---|---|
| `.loop/next-task.md` | 外部协作者（豆包） | **你，开工第一件事** | 下一轮唯一的那件事，含验收标准 |
| `.loop/state.md` | 双方追加 | 你，读完 next-task 就读它 | 已确认硬事实速查（1KB 级），避免重读源码确认已知结论 |
| `.loop/report.md` | **你，收工必做** | 外部协作者 | 四段式汇报，覆盖写 |
| `.loop/history/` | 你 | 不读 | 每轮报告的副本，便于回溯 |

规则：

1. **开工顺序**：读 `.loop/next-task.md` → 读 `.loop/state.md` → 再动手。
   任务描述与本文件冲突时，**任务文件优先**（它是本轮的最新指令）。
   `DEV-STATE.md` **已于 2026-12-27 删除**（曾落后 19 轮，旧内容归档在 `.loop/history/`）。状态只认 `.loop/`
2. **收工必做**：写 `.loop/report.md` + 复制到 `.loop/history/`。没写 = 没完成
3. 汇报里必须贴**验证命令的原始输出片段**，不许只写"成功"
4. `.loop/` 不入版本库（已在 `.gitignore`），不要提交它，也不要把里面的内容搬进 `README`

## 11. 上下文纪律（2026-12-27 新增，硬规则）

长跑 20+ 轮之后，真正拖慢速度的不是代码复杂度，是**每一轮都要重读的历史**。以下规则的目的只有一个：**让上下文里只留本轮需要的东西。**

### 11.1 读文件

1. **先查 `.loop/state.md`，再决定读不读源码。** 已经登记为"已确认"的事实，不要为了"确认一下"去重读文件——重读是 `read` 调用量失控的头号来源
2. 定位用 `Select-String` / `Glob` 拿到 `路径:行号`，**再局部读那一段**；禁止为了找一个方法把整个文件 `Get-Content` 一遍
3. 同一个文件在同一轮里**只完整读一次**，后面靠记忆里的行号

### 11.2 写报告

4. `report.md` **≤ 4KB**。超了先砍长输出，不许"为了完整"破例
5. **不贴整段源码**。要说明改动就写 `路径:行号 — 一句话`；需要看 before/after 用 `git diff <file>`
6. **不内联长输出**。全量构建日志、`javap` 原文、反编译片段一律写进 `.loop/history/raw/R0NN/`，报告里只给路径 + ≤15 行关键片段
7. 验证结论写成**可核对的短句**：`BUILD SUCCESSFUL in 6s`、`jar 88.9 KB`、`EXIT=0`。不要写"已充分验证"

### 11.3 图片

8. **截图只给路径，不要把图贴进对话。** 外部协作者（豆包）能自己读图验收
9. 唯一例外：**必须靠图才能自证 UI 变化**时，贴 1 张，且在报告里说明"为什么这张必须看图"
   （例：创造栏页签位置、tooltip 换行、粒子效果）

### 11.4 轮次边界

10. **一轮只做任务书里的事。** 顺手发现的问题写进报告的"隐患"，**不要顺手改**
11. 一轮的改动控制在 **3–6 个文件**。超过说明任务书拆得不够细，在报告里提出来，不要硬做
12. 上下文用量到 **60% 左右**时，主动把当前进展写进 `report.md` 并在回复里提示"建议开新会话"；
    不要等到被自动压缩——压缩会丢结论，而 `.loop/` 三件套让重开会话几乎零成本

### 11.5 为什么这么做

一次 22 轮的实测：上下文 205.6k 里，**助手自己的历史消息占 52%、工具结果占 23%**，而任务书和真实代码改动占比不到 5%。压缩触发 3 次、剪枝 32 次，直接导致"又把约定忘了"。把报告瘦到 4KB、截图只给路径、长输出外置之后，单轮上下文能降到 90–100k，每步延迟从 6s 降到 3–4s，且不再需要压缩。