# ProjectEF → MC 26.4 port: shared notes

本文件继承自 26.3 的移植笔记，26.4 的差异集中在 API 适配，无逻辑改动（mixin 11 个类中 10 个逐字节相同，
仅 `mixin/client/GemBootsFovMixin.java` 把 `Mth.clamp` 换成 `Math.clamp`）。

- Target: Minecraft **26.4**，loader 0.20.1，Fabric API 0.169.3+26.4，Trinkets 4.3.1+26.4，Java 25。
- `Mth.clamp` 删除 → `Math.clamp`。
- `net.minecraft.client.renderer.RenderPipelines` → `net.minecraft.client.renderer.pipeline.RenderPipelines`；
  `blit`/`blitSprite` 首参改 `net.minecraft.client.gui.GuiPipeline`（`GUI_TEXTURED` → `GuiPipeline.TEXTURED`）。
- `SoundType` → `net.minecraft.world.level.block.sounds.BlockSoundSets`（`BlockBehaviour.Properties#sound(ResourceKey<BlockSoundSet>)`）。
- 命令：`SharedSuggestionProvider` → `SuggestionProviders`（无 `suggest`）；`ResourceOrTagKeyArgument` → `ResourceOrTagArgument`；
  `ItemArgument` 移到 `net.minecraft.commands.arguments.item`，`item()` 无参。
- 26.4 在启动期校验命令树：`requires` 必须是 `PermissionProviderCheck`（见 `PEPermissions.CommandPermissionNode#providerCheck`），
  参数必须是 `SerializableArgument` 子类（`LongArgument`/`StringArgument`/`BooleanArgument`），建议器必须是
  `SuggestLiteralString` 或 `SuggestionProviders.serverOnly`。
- 客户端注册表化：`MenuScreens.register` 等改为 `Registry.register(BuiltInClientRegistries.X, ResourceKey.create(ClientRegistries.X, ...), v)`；
  Fabric 的 `EntityRendererRegistry` 已删除。
- GUI：`extractBackground(GuiGraphicsExtractor)`、`extractLabels(GuiGraphicsExtractor)` 单参；`extractTooltip` → `extractContents`；
  tooltip 用 `GuiGraphicsExtractor#setTooltipForNextFrame`。
- 发射器：`DispenserBlock.registerBehavior` 删除，改 `Item.Properties#dispensed(ResourceKey<List<DispenseBehavior>>)` +
  数据包 `data/<ns>/dispense_behavior/<name>.json`（本项目 `PEDispenseBehaviors` + `data/projecte/dispense_behavior/*.json`）。
- `Slot` 构造需 `Slot.Section`；`BlockEntity#getUpdateTag(HolderGetter.Provider)`；`Entity#onInsideBlock(BlockState, BooleanSupplier)`；
  `Fluid#is(TagKey)` 删除（用 `BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(...)`）；`Fluid#getBucket()` 返回 `ResourceKey<Item>`。
- `projecte.accesswidener` 精简：删除 26.4 已不存在的 `RegistryOps#lookupProvider` 条目。


## Hard constraints
- Target: Minecraft **26.3** (Mojang mappings only; yarn does not exist for 26.x). Java **25**.
- Mod **must not** depend on `forgeconfigapiport` or `fabric-permissions-api`. Both were replaced with in-project code
  (`moze_intel.projecte.api.config.ConfigSpec`, `moze_intel.projecte.PEPermissions`).
- No NeoForge imports anywhere (`net.neoforged.*` must never appear). Fabric API is allowed.
- `net.minecraft.resources.ResourceLocation` is renamed **`Identifier`** project-wide (already applied).

## Paths and tooling
- Project: `E:\移植\projecte\26.3` (gradle user home `.gradle-home`, wrapper 9.8.2)
- Decompiled vanilla 26.3 sources (**read these to check APIs**): `E:\移植\projecte\_mc\src`
- `E:\移植\projecte\jm.sh <fqcn> [grep-regex]` → `javap` against the merged 26.3 jar (fast signature check).
  Example: `cd E:/移植/projecte && ./jm.sh net.minecraft.world.level.block.entity.BlockEntity`
- Compile (lead only): `cd E:/移植/projecte/26.3 && export JAVA_HOME="C:/Program Files/Java/latest/jdk-25" && ./gradlew compileJava --no-daemon > /tmp/build.log 2>&1`
- Error helpers in `26.3/tools/`: `errs.py`, `show.py <regex>`, `override_methods.py`, `syms.py`.
- **Do not run gradle yourself** while other agents work (lock contention). Static-verify with `javap`/`_mc/src`.
- Bulk edits: python scripts with `re` over explicit file lists. Never rewrite files you do not own.

## Verified 26.3 API facts (do not re-derive)
### Items
- `Item.Properties`: `stacksTo`, `durability(int)`, `repairable(Item|TagKey<Item>)`, `enchantable(int)`,
  `equippable(EquipmentSlot)`, `equippableUnswappable(EquipmentSlot)`, `component(DataComponentType<T>, T)`,
  `food(...)`, `rarity`, `fireResistant`, `craftRemainder(Item|ItemStackTemplate)`, `tool(ToolMaterial, ...)`,
  `pickaxe(ToolMaterial, float attackDamageBaseline, float attackSpeedBaseline)`, `sword(ToolMaterial, float, float)`.
- **Removed item classes**: `ArmorItem`, `Tier`, `SwordItem`, `PickaxeItem`, `ShovelItem`, `AxeItem`, `HoeItem`,
  `DiggerItem`. Behaviour now lives in components: `DataComponents.TOOL` (`Tool` record),
  `DataComponents.ENCHANTABLE`, `DataComponents.EQUIPPABLE`, `DataComponents.ATTRIBUTE_MODIFIERS`.
- `net.minecraft.world.item.ToolMaterial` = record `(TagKey<Block> incorrectBlocksForDrops, int durability, float speed,
  float attackDamageBonus, int enchantmentValue, TagKey<Item> repairItems)`; constants `WOOD/STONE/COPPER/IRON/DIAMOND/GOLD/NETHERITE`.
- `Item` (overridable): `useOn(UseOnContext)->InteractionResult`, `use(Level,Player,InteractionHand)->InteractionResult`,
  `finishUsingItem(ItemStack,Level,LivingEntity)->ItemStack`, `getDestroySpeed(ItemStack,BlockState)->float`,
  `hurtEnemy(ItemStack,LivingEntity,LivingEntity)`, `mineBlock(ItemStack,Level,BlockState,BlockPos,LivingEntity)->boolean`,
  `isCorrectToolForDrops(ItemStack,BlockState)->boolean`, `inventoryTick(ItemStack,ServerLevel,Entity,EquipmentSlot)`,
  `getUseDuration(ItemStack,LivingEntity)->int`, `releaseUsing(...)`, `getUseAnimation(ItemStack)->ItemUseAnimation`,
  `appendHoverText(ItemStack,Item.TooltipContext,TooltipDisplay,Consumer<Component>,TooltipFlag)`,
  `interactLivingEntity(ItemStack,Player,LivingEntity,InteractionHand)->InteractionResult`,
  `isBarVisible/getBarWidth/getBarColor(ItemStack)`, `getName(ItemStack)`, `components()->DataComponentMap`.
  Methods **gone from Item**: `isEnchantable`, `getEnchantmentValue`, `getDefaultAttributeModifiers`,
  `onRandomTick`-style helpers, `getAttributeModifiers`.
### Interaction / inventory
- `InteractionResult` is a **sealed interface** with constants `SUCCESS`, `SUCCESS_SERVER`, `CONSUME`, `FAIL`, `PASS`,
  `TRY_WITH_EMPTY_HAND`. `InteractionResultHolder` and `ItemInteractionResult` are gone.
  Old `sidedSuccess(level.isClientSide)` → `level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME`.
  `InteractionResult.Success` supports `heldItemTransformedTo(stack)`, `withoutItem()`.
- Block `useItemOn(...)` returns `InteractionResult`; `useWithoutItem(...)` too.
- `ClickType` → `net.minecraft.world.inventory.ContainerInput`.
- `Inventory`: `items`/`selected` private → `getNonEquipmentItems()`, `getSelectedSlot()`, `setSelectedSlot(int)`.
### Persistence
- `BlockEntity`: `saveAdditional(ValueOutput)`, `loadAdditional(ValueInput)` (old `(CompoundTag, HolderLookup.Provider)` gone).
- `Entity`: `readAdditionalSaveData(ValueInput)`, `addAdditionalSaveData(ValueOutput)`.
- `ValueInput`: `read(name, Codec)`, `getInt/getIntOr/getLong/getLongOr/getBoolean/getBooleanOr/getFloat/getDouble/
  getString/getStringOr`, `child(name)`, `childrenList(name)`, `list(name, codec)`, `getIntArray`.
- `ValueOutput`: `putInt/putLong/putBoolean/putByte/putShort/putFloat/putDouble/putString/putIntArray`,
  `store(name, codec, value)`, `storeNullable`, `child(name)`, `childrenList(name)`, `list(name, codec)`, `discard()`.
- `CompoundTag`: every typed getter returns `Optional<T>`; there are `getIntOr/getLongOr/getBooleanOr/getStringOr/
  getCompoundOrEmpty/getListOrEmpty`; `contains(String)` only (no `contains(key, type)`).
- `ItemStack` has no `save/parse`: use `ItemStack.CODEC` / `ItemStack.OPTIONAL_CODEC` /
  `ItemStack.CODEC.listOf()` with `RegistryOps.create(NbtOps.INSTANCE, provider)`.
### Registries / components
- `Registry<T>.get(Identifier)` → `Optional<Holder.Reference<T>>`; `getValue(ResourceKey)`; `getValueOrThrow(ResourceKey)`;
  `get(TagKey)` → `Optional<HolderSet.Named<T>>`; `getOrThrow(ResourceKey)` → `Holder.Reference<T>`.
  No `getHolder`/`getHolderOrThrow`/`getTag`.
- `ResourceKey<T>.identifier()` (was `location()`), `.registry()` → `Identifier`. `TagKey.location()` still exists.
- `DataComponentPatch.get(DataComponentGetter prototype, DataComponentType<? extends T>)`; pass `DataComponentMap.EMPTY`.
- `ItemStack.typeHolder()` replaced `getItemHolder()`.
### Blocks / state
- `BlockState.getValues()` → `Stream<Property.Value<?>>` (use `.findAny().isEmpty()`); `getBlockHolder()` → `typeHolder()`.
- `BlockBehaviour.Properties.of()/ofFullCopy(state)/ofLegacyCopy(state)`; `TntBlock.prime(...)` only (no `explode`).
- `Level.explode(Entity, x,y,z, float power, Level.ExplosionInteraction)`.
  `Explosion` subclasses: check `_mc/src/net/minecraft/world/level/Explosion.java` — `finalizeExplosion(boolean)` changed.
- Weather is `ServerLevel`-only: `setWeatherParameters`, `setRaining`, `setThundering` live on `ServerLevel`.
- `Level.isClientSide()` (field is private); `Level.getRandom()`.
### Misc renames already applied
`net.minecraft.util.Util`, `advancements.triggers.CriteriaTriggers`, `client.model.player.PlayerModel`,
`world.entity.animal.rabbit.Rabbit`, `world.entity.animal.sheep.Sheep`, `world.entity.projectile.arrow.Arrow`,
`world.entity.projectile.throwableitemprojectile.Snowball`, `world.item.equipment.ArmorMaterial`,
`world.item.equipment.trim.ArmorTrim`, `world.level.gamerules.GameRules`, `client.renderer.rendertype.RenderType`,
`world.item.ItemUseAnimation`, `world.entity.EntitySpawnReason`, `net.minecraft.world.entity.EntityTypes` (constants).
`GuiGraphics` is GONE → `net.minecraft.client.gui.GuiGraphicsExtractor` (`text`/`item`/`fill`/`pose()` returning
`org.joml.Matrix3x2fStack`); `MultiBufferSource`/`RenderStateShard`/`VertexFormat`/`PlayerRenderer` changed — check `_mc/src`.
### Permissions (26.3 native model)
- `net.minecraft.server.permissions.PermissionLevel` {ALL, MODERATORS, GAMEMASTERS, ADMINS, OWNERS}, `id()`, `byId(int)`.
- `CommandSourceStack.permissions()` → `PermissionSet`; `set.hasPermission(new Permission.HasCommandLevel(level))`.
- `Commands.LEVEL_*` constants are now `PermissionCheck`, not ints. No `source.hasPermission(int)`.

## Project-specific replacements already written
- `src/api/java/moze_intel/projecte/api/config/ConfigSpec.java` — self-contained TOML-subset config
  (`ConfigSpec.Builder`, `Type{COMMON,SERVER,CLIENT}`, `ConfigValue<T>`/`BooleanValue`/`IntValue`/`DoubleValue`/
  `FloatValue`/`LongValue`, `load()/save()/isLoaded()/setFile(Path)`).
- `src/main/java/moze_intel/projecte/config/ProjectEConfig.java` — loads `config/ProjectE/{server,common,client}.toml`.
- `src/main/java/moze_intel/projecte/PEPermissions.java` — node→level map from `config/ProjectE/permissions.json`,
  falls back to `CommandSourceStack.hasPermission`-style check via `PermissionSet`.
- `IntegrationHelper` is a no-op stub (curios/optional mods removed).

## Fluid walking + gem boot fov (2026-12-11)
- A tick handler zeroing velocity is **not** enough on 26.x: `LiquidBlock#getCollisionShape` returns empty unless
  `LivingEntity#getLiquidCollisionShape` is non-empty (only `Strider` overrides it) **and** `CollisionContext#isAbove`
  passes (`entityBottom > pos.getY() + shape.maxY - 1.0E-5`).
- `mixin/LivingEntityLiquidCollisionMixin.java` returns `Block.column(16, 0, 0.875)` for players with any fluid-walking
  item. 0.875 is the source-fluid render height, so the feet rest on the visible surface instead of inside it, and the
  vanilla `isAbove` check still hides the shape from a player who is under the water.
- `mixin/LivingEntityCanStandOnFluidMixin.java` + `InternalAbilities.canStandOnFluid` keep the player out of
  `shouldTravelInFluid`'s swimming physics. Sneak is checked there, so diving still works.
- `InternalAbilities.holdOnSurface` only snaps the position on the server and only when the player is more than 0.05
  under the surface (the collision shape is the primary hold; the snap is the fallback for flowing fluids).
- Gem boot fov: `mixin/client/AbstractClientPlayerMixin.java` lifts `getFieldOfViewModifier` to 1.5 when the boots are
  worn and vanilla came back lower. 1.5 is what `Camera#tickFov` clamps to, so it cannot over-widen, and when the item's
  `+1.0 ADD_MULTIPLIED_TOTAL` speed attribute does reach the entity the injection is a no-op.


## Gem boots speed: attribute component path was dead (2026-12-11 12:50)

`AbstractClientPlayerMixin`（把 fov 硬抬到 1.5）已删除 —— client 段从三版本 `projecte.mixins.json` 清空，类文件也删了。它掩盖了真 bug：
latest.log `12:39:19 ProjectE gem boots fov: vanilla=1.0 ... speed=0.10000000149011612` 证明鞋子的 +100% 速度 modifier 根本没到玩家属性表上。

真相：`GemFeet` 把 MOVEMENT_SPEED modifier 烘进 `DataComponents.ATTRIBUTE_MODIFIERS`，这条路在 26.3 上没走到实体。改成和流体行走加速同一条路径：
`InternalAbilities` 每 tick（服务端）`updateAttribute(player, MOVEMENT_SPEED, GEM_BOOTS_SPEED, GemFeet::wearing)`，
`GEM_BOOTS_SPEED = new AttributeModifier(PECore.rl("armor"), 1.0, ADD_MULTIPLIED_TOTAL)` —— 与组件里的 modifier 同 id，组件路径若正常则 `hasModifier` 直接命中不会双份；组件路径死了则由 transient modifier 顶上。
`GemFeet.wearing(Player)` 是新加的共用判定（FEET 槽是 GEM_BOOTS）。
诊断：`InternalAbilities.debugSpeed` 在穿鞋且 `MOVEMENT_SPEED < 0.19` 时每 5 秒打一条 warn，用来判断这版是否真的修好。

1.20.1 参照（反编译 `ProjectE-Rebirth-1.20.1-1.0.6.jar` 到 `E:\移植\.tmp\pe1201`）：
- `GemFeet` 属性表 `class_5134.field_23719 = new class_1322(MODIFIER, "Armor modifier", 1.0, class_1323.field_6331=MULTIPLY_TOTAL)` → base 0.1 变 0.2，与我们的 ADD_MULTIPLIED_TOTAL 1.0 等价。
- `CommonInternalAbilities` 的 `WATER_SPEED_BOOST = new class_1322("Walk on water speed boost", 0.15, field_6328=ADD_VALUE)` → 与 26.3 的 0.15 ADD_VALUE 完全一致。
- 所以 1.20.1 速度链：陆地 0.2，水上 0.35。fov 由 `(speed/0.1+1)/2` 得 1.5 / 2.25，再被 `Camera.tickFov` 的 `Mth.clamp(fovModifier, 0.1F, 1.5F)` 截到 1.5。数值叠加是真的，画面到 1.5 封顶。
