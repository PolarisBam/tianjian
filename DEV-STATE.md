# DEV-STATE · 《天剑》核心模组

> 每轮开工先读这里，收工更新这里。**这是跨会话的唯一状态板。**

**更新时间**：2026-12-26
**当前阶段**：阶段 1（骨架就绪）→ MVP v0.0.1 进行中
**工程状态**：模板 `neoforgeItem` 已落位、改名完成；**断剑物品已注册并实机验证**

---

## 1. 现在在做什么

- [x] 决定只做一个自研模组（modid `tianjian`）
- [x] 锁定技术基线：MC 1.21.1 / NeoForge 21.1.248 / JDK 21 / ModDevGradle 2.0.149
- [x] 从模板仓库 `neoforgeItem` 生成工程骨架
- [x] 用 `tools/init-project.ps1` 改名到 `tianjian` / 「天剑」/ `com.polarisbam.tianjian`
- [x] `--offline` 构建通过，产物 `build\libs\tianjian-1.0.0.jar`
- [x] 修掉中文显示名二次编码问题（`mod_name` 用 `\u` 转义）
- [x] **MVP 第一件：断剑物品（`tianjian:broken_sword`，创造模式“战斗”页签，中英文本地化）**
- [ ] 两组数据 + 序列化（剑的灵性 / 品阶 / 契合度）
- [ ] 一条伤害链（服务端算，结果下发）
- [ ] `/tianjian stats` 调试命令
- [ ] 击杀改功德钩子

## 2. 下一步（唯一一件）

> **以 `.loop/next-task.md` 为准**（文件存在就照它做；本节的"下一步"只是概览，可能落后一轮）。

按 Obsidian 设计文档实现剑数据的 DataComponent 与序列化（灵性 / 品阶等，先确认字段与范围）。

> 不要在没有设计依据的情况下自定数值；与 AGENTS.md §5 一致：**DSH 不执行任何 commit / push**。

## 3. 已知问题 / 陷阱

| 问题 | 状态 | 备注 |
|---|---|---|
| 中文 `mod_name` 直接写汉字 → `mods.toml` 二次编码变乱码 | ✅ 已解决 | 必须写 `mod_name=\u5929\u5251`（Gradle 按 ISO-8859-1 读 properties） |
| `init-project.ps1` 不能重复跑 | ⚠️ 记住 | 第二次跑会把包名层层套娃；跑错就重置源码再来一次 |
| `-GroupId` 已是包名前缀，别再拼 modid | ⚠️ 记住 | 正确写法 `-GroupId com.polarisbam` → 包名 `com.polarisbam.tianjian` |
| DSH 的 `mcdata` 预设人格写死旧工程 | ⚠️ 未清 | **不要选它**，用 `standard` |
| 工具的 on-demand 模式让子代理工具名失效 | 待修 | 只影响旧预设的子代理 |
| 外网不可达 | ✅ 已绕过 | 依赖全在本地缓存，**一律 `--offline`**（AGENTS.md §2） |
| Gradle 配置缓存与 ModDevGradle 冲突 | 已知 | `configuration-cache=false` 不许删 |
| `tools/build.ps1` 找不到 JDK 21 | ✅ 已修 | Windows PowerShell 5.1 下 `java -version` 的 stderr 被 `$ErrorActionPreference='Stop'` 误判为异常，`Find-Jdk21` 内用 `try/finally` 临时放宽并保证还原 |
| 改 `tools/*.ps1` 后中文乱码 / 解析报错 | ⚠️ 记住 | 脚本必须保留 UTF-8 BOM，否则 PowerShell 5.1 按 ANSI 读取 |
| 断剑物品贴图 | ⚠️ 占位 | 模型暂引用 `minecraft:item/iron_sword` 纹理，待正式美术资源替换 |

## 4. 设计文档在哪

设计记忆全部在 Obsidian，**不在本仓库**：

- 设计库：`E:\myObsidian\myObsidian\02-项目\新整合包-从零设计\`
  （00 主页 / 07 剑·功德·心魔 / 08 剑的成长 / 09 剧情 / 10 双刀 / 11 任务书 / 12 战斗系统 / 15 主体模组规划）
- 开发知识库：`E:\myObsidian\myObsidian\03-知识库\MC开发\`
  （01 环境基线 / 02 离线构建 / 03 模板使用 / 05 踩坑台账 / 06 启动清单 / 07 实现要点）

改设计先改 Obsidian，再改代码；**代码不许擅自扩设计**。

## 5. 验证记录

| 日期 | 做了什么 | 结果 |
|---|---|---|
| 2026-12-26 | 模板落位 + `init-project.ps1 -ModId tianjian -ModName 天剑 -GroupId com.polarisbam` | ✅ 一致性自检全部通过 |
| 2026-12-26 | `gradlew build --offline` | ✅ BUILD SUCCESSFUL，产物 `tianjian-1.0.0.jar` |
| 2026-12-26 | `mods.toml` 展开校验 | ✅ `modId="tianjian"`；显示名用 `\u` 转义后字节为 `E5 A4 A9 E5 89 91`（真 UTF-8「天剑」） |
| 2026-12-26 | `build.ps1 -Run` 起客户端 | ⬜ 未跑（下一步开工时第一个验证） |
| 2026-12-26 | 注册 `broken_sword`、放入“战斗”创造模式页签、补 `zh_cn`/`en_us` 与占位物品模型 | ✅ `.\tools\build.ps1` BUILD SUCCESSFUL |
| 2026-12-26 | `.\tools\build.ps1 -Run` 进创造模式测试世界，搜索 `broken` / `断剑` | ✅ 创造物品栏显示 Broken Sword / 断剑（战斗 / 战斗用品）；日志无缺失模型、无本模组 ERROR；客户端正常退出（exit 0） |
| 2026-12-26 | R-002 清理改名残留：zh_cn/en_us 配置名 + `build.ps1` `Find-Jdk21` 改 `try/finally` | ✅ `BUILD SUCCESSFUL`；构建出的 jar 内 zh_cn 无「宝可梦交易台」、en_us 汉字数 0 |
