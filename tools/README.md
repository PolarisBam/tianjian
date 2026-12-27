# tools 脚本说明

本工程只有一个脚本：`build.ps1`。

> 模板改名脚本 `init-project.ps1` **不在这里**——它属于模板母本
> [`E:\DSHWork\neoforgeItem`](https://github.com/PolarisBam/neoforgeItem)。
> 本工程已改名完成，再跑改名脚本会重命名包和资源目录，等于毁掉现有代码。

---

## `build.ps1` —— 一条命令构建

```powershell
.\tools\build.ps1              # 检查 + 构建（缓存齐全时全程离线）
.\tools\build.ps1 -Run         # 构建完直接启动客户端
.\tools\build.ps1 -Data        # 构建完跑数据生成（runData）
.\tools\build.ps1 -Online      # 强制联网（升 NeoForge / 加依赖时）
```

| 参数 | 作用 |
|---|---|
| `-Online` | 强制联网。默认"缓存齐全就离线" |
| `-Run` | 构建完成后 `runClient` |
| `-Data` | 构建完成后 `runData` |
| `-Dir <路径>` | 工程根目录，默认当前目录 |

### 它做三件事

1. **查 JDK 21** —— 找不到就直接报错，不会偷偷退回 JDK 8/17
2. **查离线缓存** —— `~\.gradle\caches\modules-2` 里的 NeoForge 构件、`neoformruntime\assets` 里的资源；缺了自动放弃 `--offline` 并提示缺什么
3. **构建** → `build` → `prepareClientRun` → 打印产物 jar 路径

### 常见失败

| 现象 | 处理 |
|---|---|
| `Could not resolve` / `No cached version ... available for offline mode` | 缓存缺件。把**完整缺失坐标**贴出来，加 `-Online` 补一次 |
| 构建卡住不动 | `.\gradlew.bat --stop` 再重试，**不要盲跑第三次** |
| JDK 版本不对 | 设 `$env:JAVA_HOME="E:\jdk21"` 再跑 |
| 两个客户端互相抢 run 目录 | 一次只允许**一个** `runClient` |

离线构建的原理、缓存备份与迁移见 [`../docs/离线构建指南.md`](../docs/离线构建指南.md)。
