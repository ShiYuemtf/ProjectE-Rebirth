# 更新日志

## 1.0.7

### 修复

- 进地狱门、末地返回、跨维度后转化桌里的物品全部消失，退出游戏重进才恢复；切维度后放物品只显示 EMC 数值、物品不回来。现在切维度后转化桌内容会立刻恢复，不用重进游戏。

## 1.0.6

### 修复

- 饰品放在副手或饰品栏里没效果，现在都生效了。疾风戒指（生存模式可以飞）、时间之表、点火环、身体宝石、灵魂宝石、生命宝石、念之宝石、奥法指环、零度指环。
- 饰品和工具当合成材料会被吞掉，现在合成完会还回来。贤者之石、零度指环、奥法指环、永恒之潮护符、火山护符。
- 墨丘利之眼存不住东西，也找不到克莱因之星。
- 丰收女神拿任何方块右键都会铺满一片，现在只种植物。
- 剪刀范围剪羊毛、剪树叶不掉方块。
- 漏斗从熔炉、收集器、反物质继电器里抽错东西。
- `/projecte showbag` 打开背包是空的。
- 离线玩家的 EMC 和知识是空的。
- 时间之表加速会把甘蔗卡住不长。
- 联网检查失败时启动卡住，还打崩溃级别的日志。

### 新增

- 克莱因之星合成需要装满 EMC。
- `craftableTome` 开关生效。
- 剑的横扫范围随充能等级变大。
- 补了矿物相关标签，方便和其它模组联动。

### 已知问题

- 修复护符不会自动修手里的东西（会和抬手动作打架）。
- TNT 方块不会被火或岩浆点燃。
- 工具还能被附魔书附魔。

## 1.0.2 — 自定义价格修复 + Trinkets 饰品栏

### 修复

- **`/projecte setemc` 完全失效**，三条独立原因：
  - 客户端注册了名为 `projecte` 的根命令（`DumpMissingEmc`）。Fabric 会把客户端命令注册进与服务端同一棵树，并先跑客户端那一半，所以根节点 `projecte` 被客户端独占总住，服务端的所有子命令（`setemc` / `removeemc` / `resetemc` …）全部落到 `dispatcherUnknownArgument`。现在客户端命令改用独立根名，不再与服务端争夺 `projecte`。
  - `pregenerated_emc.json` 一旦可读就会短路所有 mapper，导致 `custom_emc.json` 里的自定义值被丢弃。现在检测到自定义条目时跳过 pregen 快照。
  - 数据包默认的 `#forge:gems/diamond` 等标签 EMC（`CustomConversionMapper`）后于 `CustomEMCMapper` 执行，覆盖了玩家显式写的值。现在 `CustomEMCMapper` 以 `priority = -1000` 最后执行，玩家显式值优先。
- 改价后**无需 `/reload`**：`setemc` / `removeemc` / `resetemc` 现在当场 flush `custom_emc.json` 并重建 EMC 表，同步给所有在线玩家。
- 命令权限放开：`setemc` / `removeemc` / `resetemc` 改为 `LEVEL_ALL`，单人存档无 OP 也能用（该值只影响本地存档）。

### 新增

- **Trinkets 饰品栏支持**（可选依赖，未安装则无影响）。19 件饰品按 5 个槽位注册：
  - `chest/necklace`：永恒之潮护符、火山护符、修复护符、生命宝石、灵魂宝石、身体宝石
  - `chest/klein_star`：克莱因之星 6 级（专属槽位与贴图）
  - `legs/belt`：修复护符、时间之表
  - `hand/ring` 与 `offhand/ring`：大天使之戒、黑洞指环、永恒密度宝石、点火环、飓风之戒、虚空戒指、零度戒指
- Trinkets 槽位放行依赖 `data/trinkets/tags/items/<group>/<slot>.json` 二级路径（Trinkets 的 `trinkets:tag` 谓词按 `group + "/" + name` 拼标签 ID），8 个数据文件已随包提供。

### 移除

- 删除 `data/projecte/curios/**`（Curios 格式的槽位数据，Trinkets 不识别，留着只会产生误导）。

## 1.0.1 — 首个公开版本

Minecraft 1.20.1 / Fabric。首个公开版本命名为 **等价交换：重生（ProjectE: Rebirth）**，用于与官方 Forge 版区分。

### 内容

- 完整移植上游 ProjectE `mc1.20.x`（Forge）的全部方块、物品、实体、容器界面、命令、按键与 EMC 系统
- 20 种方块、65 件物品、9 种实体、15 个容器界面、11 条命令子命令、6 个按键绑定
- 1369 条基础 EMC 值，支持数据包自定义 EMC 与转化配方
- JEI 联动（EMC / 转化配方查看）
- Trinkets 联动（19 件饰品，可选依赖）
- 简体中文完整翻译（376 个键，覆盖宝石盔甲、命令、模式、EMC 数量级后缀）
- 中英双语显示名：中文「等价交换：重生」、英文「ProjectE: Rebirth」（创造模式标签页与模组列表均按当前语言显示）

### 修复

- 补充 **128×128 正方形模组图标**（`icon.png`，从上游横幅裁出克莱因之星）与资源包图标 `pack.png`；此前 `icon` 指向上游的 250×56 横幅 `logo.png`，在 Mod Menu 的方形槽位里显示不出来

### 移植说明

- 以 Forge 源码为基线，通过内置平台兼容层 `moze_intel.projecte.platform.*` 提供 capability / 事件 / 注册表 / 网络 / 配置文件 API
- Forge 事件改为 Fabric 事件回调 + Mixin（方块破坏、实体受伤、TNT 引爆、玩家存档、FOV、手持渲染等 8 处）
- 单人游戏加入「登录后 20/60 tick 重发 EMC 价目表」，修复移植版客户端不自行计算 EMC 表导致转化桌内容空的问题
- 玩家能力数据在 `SERVER_STOPPED` 阶段清理离线缓存，避免关停时二次存档写入空数据
- Nova 爆炸的方块移除顺序与 `wasExploded` 调用顺序对齐原版，恢复 TNT 连锁与特殊方块（含方块实体、床、门等）的爆炸行为

### 已知限制

- 未移植 Forge 专用集成：CraftTweaker、TOP、WTHIT
- Curios → Trinkets（未安装 Trinkets 时没有饰品栏，物品仍可正常使用）
- 少数 Forge 事件钩子（`ExplosionEvent.Start`、`EntityPlaceEvent`、`FluidPlaceBlockEvent`、`FinalizeSpawnEvent`）未对外暴露，影响其他模组的跨模组拦截
- `/projecte` 命令使用原版 OP 等级而非权限节点
