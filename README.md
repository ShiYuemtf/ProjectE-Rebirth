# ProjectE: Rebirth — 26.x 分支

等价交换：重生 (ProjectE: Rebirth) 的 Minecraft 26.x 移植分支。

- `main` 分支：Minecraft 1.20.1（1.0.x 系列，当前 1.0.6，见 [Releases](https://github.com/ShiYuemtf/ProjectE-Rebirth/releases)）
- `26.x` 分支（本分支）：Minecraft 26.1.2 / 26.2 / 26.3 / 26.4 / 26.4.1（从 1.0.0 起）

每条 Minecraft 版本线独立计数版本号，同一个版本号对应五个 26.x 的 Minecraft 版本（1.0.4 起含 26.4，26.4.1 为其补丁版本）。

Mod ID 保持 `projecte`，与 1.20.1 版本共用配置目录 `config/projecte`。

## 目录

| 目录 | Minecraft | Fabric Loader | Fabric API |
|---|---|---|---|
| `26.4.1/` | 26.4.1 | 0.20.1 | 0.170.0+26.4.1 |
| `26.4/` | 26.4 | 0.20.1 | 0.169.3+26.4 |
| `26.3/` | 26.3 | 0.20.1 | 0.166.2+26.3 |
| `26.2/` | 26.2 | 0.19.3 | 0.161.0+26.2 |
| `26.1.2/` | 26.1.2 | 0.19.5 | 0.155.3+26.1.2 |

五个目录是各自独立的 Gradle 工程，构建方法相同。

## 构建

需要 JDK 25。

```bash
cd 26.4.1        # 或 26.4 / 26.3 / 26.2 / 26.1.2
./gradlew build
```

产物在 `<版本>/build/libs/`：

- `ProjectE-Rebirth-<mc版本>-<mod版本>.jar` — 装进 `mods/` 的游戏本体
- `ProjectE-Rebirth-<mc版本>-<mod版本>-api.jar` — 给附属模组编译用的 API
- `ProjectE-Rebirth-<mc版本>-<mod版本>-sources.jar` — 源码

## 下载

不想自己构建的话，去 [Releases](https://github.com/ShiYuemtf/ProjectE-Rebirth/releases) 下载对应 Minecraft 版本的 jar，放进 `.minecraft/mods/`。

## 依赖

- [Fabric Loader](https://fabricmc.net/use/installer/) 0.19.0 或更高
- [Fabric API](https://modrinth.com/mod/fabric-api)
- 可选：[JEI](https://modrinth.com/mod/jei)（EMC 配方查看）

## 协议

MIT，见 [LICENSE](LICENSE)。
