# ProjectEF → MC 26.3 port: shared notes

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
