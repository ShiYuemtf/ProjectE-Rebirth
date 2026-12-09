# ProjectE 1.20.1 — Fabric 移植说明

把官方 Forge 分支 [`sinkillerj/ProjectE` @ mc1.20.x](https://github.com/sinkillerj/ProjectE/tree/mc1.20.x) 移植到 Fabric 1.20.1。
业务逻辑基本不动，Forge API 用一个自建的兼容层顶替。

## 目录

| 路径 | 说明 |
| --- | --- |
| `fabric/` | 移植产物，可构建的 Fabric 项目 |
| `upstream-forge/` | 官方 mc1.20.x 源码（只读参照，`git clone --depth 1`） |
| `ref-fabric/` | `wchiway/ProjectEF`（1.21.1 Fabric，只作实现思路参考） |

## 构建

需要 JDK 17 或 21（Gradle 8.12.1 不支持 JDK 25）：

```bash
cd projecte/fabric
export JAVA_HOME="C:/Program Files/Java/latest/jdk-21"
./gradlew build
```

产物：`build/libs/ProjectE-Fabric-1.20.1-1.0.1.jar`（`-api.jar` 是给附属模组编译用的 API 子集）。

运行开发环境：`./gradlew runClient` / `./gradlew runServer`（服务端需先建 `run/eula.txt` 写 `eula=true`）。

## 运行时依赖

* Fabric Loader ≥ 0.15.0
* Fabric API（`fabric_version=0.92.2+1.20.1`）
* Forge Config API Port **8.0.x**（`fcap_version=8.0.3`）—— 它提供 `net.minecraftforge.common.ForgeConfigSpec` 与 `net.minecraftforge.fml.config.ModConfig`，所以配置代码几乎原样保留
* 已 `include` 进 jar：Forge Config API Port、commons-math3

## 架构：compat 层

`src/api/java/moze_intel/projecte/compat/` 是整套 Forge API 替身，类名与 Forge 一致，放在 **api 源集**（api 源集自己也引用这些类型，放 main 会形成 api→main 循环依赖；main 已经 `compileClasspath += api.output`）。

| 包 | 顶替的 Forge API |
| --- | --- |
| `compat.capability` | `Capability` / `CapabilityToken` / `CapabilityManager` / `ICapabilityProvider` / `ICapabilitySerializable` / `ForgeCapabilities` |
| `compat.util` | `LazyOptional` / `NonNullLazy` / `NonNullSupplier` / `NonNullPredicate` / `INBTSerializable` |
| `compat.registry` | `DeferredRegister` / `RegistryObject` / `IForgeRegistry` / `ForgeRegistries` / `tags.{ITag,ITagManager}` |
| `compat.event` | `Event` / `EventBus` / `IEventBus` / `SubscribeEvent` / `Cancelable` / `EventPriority` / `MinecraftForge` / `BuildCreativeModeTabContentsEvent` |
| `compat.network` | `SimpleChannel` / `NetworkEvent` / `NetworkRegistry` / `NetworkHooks` / `PacketDistributor` / `IContainerFactory` |
| `compat.fluid` | `FluidStack` / `FluidType` / `IFluidHandler(FluidAction)` / `IFluidHandlerItem` / `IFluidBlock` |
| `compat.misc` | `Dist` / `DistExecutor` / `FMLEnvironment` / `FMLPaths` / `FakePlayer(Factory)` / `ForgeHooks` / `Tags` / `TierSortingRegistry` / `InterModComms` / `ToolAction(s)` / `ModList` / `ModContainer` / `ObfuscationReflectionHelper` / `ServerLifecycleHooks` / `IPlantable` / `IForgeShearable` / `CreativeModeTabRegistry` / `brewing.*` |
| `api.item_handlers` | `IItemHandler` / `IItemHandlerModifiable` / `ItemStackHandler` / `ItemHandlerHelper` / `SlotItemHandler` / `InvWrapper` / `SidedInvWrapper` / `RecipeWrapper` / `CombinedInvWrapper` / `RangedWrapper` / `ContainerItemHandler` / `StorageItemHandler` / `PlayerMainInvWrapper` / `EmptyItemHandler` |

与 Forge 不同的几处语义，改代码时注意：

* **注册没有阶段**。`DeferredRegister.register()` 在 mod 初始化时按调用顺序立刻 `Registry.register`。跨注册表依赖靠顺序保证（`PEBlocks` 先于 `PEItems`）。
* **`ItemStack`/`Player` 的能力查询要经 `moze_intel.projecte.capability.CapabilityHelper`**，不是在对象上调 `getCapability`。物品能力每次查询都重建 wrapper，状态必须落在物品 NBT 里（`ItemCapabilityWrapper` 就是这么序列化的）。
* **玩家能力表**由 `CapabilityHelper` 用 `UUID → Map<Capability, provider>` 维护，存档序列化走 `PlayerEvents` + `ServerPlayerMixin`（`projecte_capabilities`）。
* **`SimpleChannel` 自己带 index 前缀**。Fabric 的 raw `FriendlyByteBuf` channel 不含包 id，所以 send 时先写 varInt 索引，接收端按索引找注册项。
* **`ModConfigEvent` 自己造**，用 fcap 的 `ModConfigEvents.loading/reloading/unloading` 桥接。
* **`PEModConfig` 不再继承 `ModConfig`**：fcap 的 `ConfigTracker.trackConfig` 是包私有，自定义 handler 的 `ModConfig` 注册不进去。现在只持有 `ModConfig` 实例。

## 用 Flash 事件替掉的 Forge 钩子

| Forge | Fabric 侧实现 |
| --- | --- |
| `TagsUpdatedEvent` | `ServerLifecycleEvents.END_DATA_PACK_RELOAD` + `SERVER_STARTED` → `PECore.updateEmcMapping` |
| `ServerStarting/StoppingEvent` | `ServerLifecycleEvents.SERVER_STARTING/STOPPED` |
| `RegisterCommandsEvent` | `CommandRegistrationCallback.EVENT` |
| `BuildCreativeModeTabContentsEvent` | `ItemGroupEvents.MODIFY_ENTRIES_ALL` |
| `LivingHurtEvent` / `LivingDamageEvent` | `LivingEntityMixin`（`hurt` HEAD cancel + `actuallyHurt` `@ModifyVariable`） |
| `EntityItemPickupEvent` | `ItemEntityMixin`（`playerTouch` HEAD cancel） |
| `PlayerEvent.Clone` | `ServerPlayerEvents.COPY_FROM` / `AFTER_RESPAWN` |
| `AttachCapabilitiesEvent` | `CapabilityHelper.playerCapabilities` 懒建 + `ServerPlayConnectionEvents.JOIN` |
| `FillBucketEvent` / 流体拾取 | `BlackHoleBand` 直接调 `BucketPickup` |
| `EntityMobGriefingEvent`、`ExplosionEvent.Start` | 删除（无对应钩子） |
| `PlayerInteractEvent.LeftClickBlock/Empty` | `AttackBlockCallback` / `AttackEntityCallback` + `ClientPreAttackCallback` |
| `LivingJumpEvent` | `GemLegs` 在 `onArmorTick` 里用 `getDeltaMovement().y() > 0` 近似 |
| `STEP_HEIGHT_ADDITION` 属性 | `EntityMixin` 抬 `Entity.maxUpStep()` 到 1.0（`+0.4` 等价） |
| `BlockEvent.BreakEvent`（创造模式拆基座） | `PlayerBlockBreakEvents.BEFORE` + `Pedestal.handleCreativeBreak` |
| `PrimedTnt.explode()`（TNT 不可 override） | `PrimedTntMixin` 改写爆炸半径为 24/48 |

## 数据包改动

官方分支用 Forge 的条件配方与 `forge:` 通用标签，Fabric 没这些，处理方式：

* **`forge:conditional` 展平**：`gem_boots/gem_chestplate/gem_helmet/gem_leggings/tome/tome_alt` 的 recipe 与 advancement 由「条件分支数组」展平成单条（取不依赖 `projecte:` 条件的分支，其次取最后一个）。脚本 `tools/fix_datagen.py`。
* **`forge:partial_nbt` 消失**：那条「满 Klein Star 才能合成」的变体随展平一起丢弃，剩下的变体接受任意 Klein Star Omega（与原版两个分支都加载时的实际效果一致）。
* **`forge:` 标签自建**：`src/main/resources/data/forge/tags/items/` 下生成了 57 个标签文件，把 `forge:gems/diamond`、`forge:ingots/iron`、`forge:dyes/*`、`forge:chests/wooden` 等映射到原版物品；其他模组的金属/宝石标签（`forge:ingots/tin` 等）生成空标签，装了对应模组后自然生效。配方文本与 `pe_custom_conversions` 一行未改。
* `data/forge/tags/` 下 ProjectE 自己对外声明的工具/护甲标签保持原样。

## 已知退化（相对 Forge 版）

* **CraftTweaker 集成删除**（1.20.1 无 Fabric 版），`ZenRegister`/`ZenCodeType` 相关类整包移除。
* **Curios 集成删除**，`PlayerHelper.getCurios` 直接返回 `null`。Trinkets 槽位（Klein Star 饰品栏）**未接**。
* **JEI / Jade / WTHIT / TOP 集成删除**。JEI 的配方页跳转留了 `//shortcut:` 注释，重写时需要 `RecipeRegistryPlugin` + `RecipesGui` 的 Fabric 等价物。
* **AOE 工具整形（`ToolHelper.useAOE`）禁用**：依赖 Forge 的 `BlockState#getToolModifiedState`，1.20.1 无等价物。挖掘/剪切/耕地/去皮仍然工作（走 `ToolActions` 语义但为惰性 token）。
* **`harvest_goddess` 的种植表改为固定映射**（`HarvestGoddess.SEED_TO_CROP`）：1.20.1 没有 `IPlantable`，只能按种子物品查作物方块，模组自定义种子不会被种植。
* **`tome` 的「配置里禁用」失效**：`projecte:tome_enabled` 条件随 `forge:conditional` 一起被展平，Tome 始终可合成。
* **按键修饰符 / KeyConflictContext 消失**：头盔与靴子开关合并到同一个 X 键，`Shift` 区分（Fabric 无原生 modifier 概念）。
* **旧 Forge 存档的 `ForgeCaps` 数据不迁移**（NBT key 不同）。
* **无 IMC 通道**：`InterModComms` 是 no-op，附属模组请走 `ProjectEAPI`；`WorldTransmutations` 的默认条目改为在 `init()` 里直接填充。
* **自定义命令参数类型（`color` / `nss`）靠 `ArgumentTypeInfos.BY_CLASS` 注入**（1.20.1 没有 `ArgumentTypeInfos.registerByClass`，见 access widener）。
* **`No data fixer registered for <entity>` 日志**：Fabric 上注册 `EntityType` 不会顺手注册 data fixer，纯日志噪音，不影响功能。

## Access widener

`src/main/resources/projecte.accesswidener` 把 Forge 的 AT 翻译成了 mojmap 名字，另加了几处 1.20.1 必需项：`PotionBrewing$Mix`、`AbstractFurnaceBlockEntity.getFuel()`、`LevelChunk` 的 ticker 相关字段、`ExperienceOrb.value`、`ArgumentTypeInfos.BY_CLASS`、`SmithingTransformRecipe/SmithingTrimRecipe` 的三个字段。

## 已验证

* `./gradlew compileJava` → 0 error
* `./gradlew runServer` → `Done (11.043s)!`，9 个 EMC mapper + 5 个 NBT processor 全加载，`Registered 1369 EMC values`，70/70 熔炉配方、25/25 锻造配方处理成功
* `./gradlew build` → jar 正常产出，含 `fabric.mod.json`、`projecte.mixins.json`、`projecte.accesswidener`、内嵌依赖
* 客户端 `runClient` 首次运行需要下载 MC 资源；mixin 目标方法已用 `javap` 逐个核对（`getFieldOfViewModifier`、`playerTouch`、`hurt`/`actuallyHurt`、`addAdditionalSaveData`、`PrimedTnt.explode`、`Entity.maxUpStep`）

## 移植脚本

`tools/` 下是一次性迁移脚本，留档用：`port_imports.py`（Forge → compat 包名批量替换）、`fix_capability.py`（`getCapability` 调用点改 `CapabilityHelper`）、`fix_batch1..7.py`（编译错误驱动的批量修复）、`drop_overrides.py` / `restore_overrides.py`（`@Override` 清理与回填）、`parse_errors.py`（javac 输出归并）、`fix_datagen.py`（条件配方展平 + forge 标签生成）、`scan_forge_refs.py`（残留 forge 引用扫描）。
