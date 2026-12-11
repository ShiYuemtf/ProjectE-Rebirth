# 更新日志

## 1.0.6 — 饰品生效范围修复 + 全量 bug 清扫

这一版把 1.0.2 之后所有实机反馈的问题集中处理，核心是「饰品在副手与饰品栏里不生效」这一类。

### 修复

**饰品与工具**

- **饰品放在副手或 Trinkets 饰品栏里完全没效果**。所有饰品原先把「激活槽位」写死成快捷栏 0–8（`slot < Inventory.getSelectionSize()`），副手槽 40 和饰品槽 -1 都被判为未激活，`inventoryTick` 直接返回。受影响的是疾风戒指（生存模式不能飞）、时间之表、点火环、身体宝石、灵魂宝石、生命宝石、念之宝石、奥法指环、零度指环。现在统一走 `ItemPE.isActiveSlot`，三个位置都认。
- **饰品/工具当合成材料会被吞掉**。上游 Forge 用 `IForgeItem#getCraftingRemainingItem` 在工作台里返还本体，vanilla 1.20.1 只认 `Item.Properties#craftingRemainingItem` 字段，移植时漏了这个字段。受影响：贤者之石、零度指环、奥法指环、永恒之潮护符、火山护符等。现在合成后返还。
- **墨丘利之眼存不住东西、永远找不到克莱因之星**。物品 capability 每次查询都会重建（`ItemCapabilityWrapper` 不缓存），两个槽的内容每次拿到的都是全新空库存。现在改为写进物品自身的 NBT，退出重进、放下拾起都保留。
- **副手拿贤者之石看不到转化叠加框**。渲染判断只看主手，补上副手。

**方块与容器**

- **丰收女神手持任何方块右键，会把 17×17 范围逐格铺满**（石头、泥土、木板都算）。上游靠 Forge 的 `IPlantable` 排除非植物；1.20.1 的 `canSurvive` 默认恒 true，直接放行 `Block.byItem` 就会无限铺。现在只放行树苗、甘蔗、仙人掌、竹子、海带、睡莲、蘑菇。
- **AOE 剪羊毛 / 剪树叶只掉东西不消方块**，同一格能一直剪。掉落前补 `removeBlock`。
- **漏斗在熔炉、收集器、反物质继电器、炼金箱上抽错槽**：`getSlotsForFace` 用的是按面 handler 的局部索引，`getItem` / `setItem` 用的是合并 handler 的全索引，两套索引错位，往下抽会抽到输入槽的物品。现在三个方法统一走合并索引，逐槽写权限由 `WrappedItemHandler` 的 WriteMode 自动生效（输出槽不可塞、输入槽不可抽）。

**命令与数据**

- **`/projecte showbag <颜色> <玩家>` 打开的是空背包**：从 `player.dat` 读 capability 时用的 key 是 `AlchBagImpl.Provider.NAME`，而存盘写的是 `Capability#getName()`（接口全限定名），读空。改用 `PECapabilities.ALCH_BAG_CAPABILITY.getName()`。
- **离线玩家的 EMC 与知识永远是空**：同一处 key 错配，`TransmutationOffline` 改用 `KNOWLEDGE_CAPABILITY.getName()`。

**其它**

- **时间之表的加速会误伤甘蔗**：甘蔗被当成可催熟作物推进，导致随机刻被吃掉却不长。补上 `SugarCaneBlock` 排除。
- **UUID 检查线程在网络不通时卡住启动，并打 FATAL 级别日志**（`Caught exception in UUID Checker thread!`），看起来像崩溃。现在加了 5 秒连接/读取超时，失败降为 debug 静默跳过。

### 新增 / 还原

- **`projecte:full_klein_star` 合成配方**：还原上游「克莱因之星合成需要装满 EMC」的判定，之前移植时退化成普通无序合成。
- **`craftableTome` 开关生效**：上游给炼金术士之书的两条配方挂了 `projecte:tome_enabled` 条件，Fabric 没有自定义配方条件，改为在配方表加载后按配置剔除（`RecipeGate`）。
- **剑的横扫范围随充能等级扩大**：上游走 `IForgeItem#getSweepHitBox`，vanilla 把横扫框写死成 `inflate(1.0, 0.25, 1.0)`。用 `PlayerSweepMixin` 按充能补差值。
- **AOE 破坏方块的放行**：`ServerPlayerGameModeMixin` 在 `destroyBlock` 起点承认「已消耗」动作，剪刀/工具的 AOE 才不会被 vanilla 再走一遍普通破坏。
- **数据包配方过滤**：`RecipeManagerMixin` 让禁用配方在 `RecipeManager` 层被剔除，EMC 推导不再读进被禁的配方。
- 补齐 `#forge:gravel`、`#forge:ores`、`#forge:raw_materials` 方块/物品标签，配方兼容其它模组的矿物标签。

### 已知限制

- 修复护符的「携带时自动修复」保持关闭。它每 tick 重写手持物品的 damage，vanilla 会把任何 NBT 变化当成重新装备，导致上抬动画一直重放（抖动）；1.20.1 Fabric 没有 Forge 的 `shouldCauseReequipAnimation` 可以压住，开启等于把抖动带回来。
- TNT 方块不会像上游那样被火/岩浆点燃，需要给方块加 `randomTick` 检测，本版未做。
- PETool 仍可被附魔书附魔，`#needs_dark_matter_tool` 标签判定对工具不生效；只影响「多给能力」，不影响正常玩法。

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
