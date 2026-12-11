# ProjectEF → MC 26.2 port notes

26.3 is the reference implementation. This tree is a straight copy of `../26.3` with the
API drift re-applied by hand. Everything in `../26.3/PORTING_NOTES.md` about the mod's own
structure still holds; only the vanilla API differences are listed here.

## Toolchain

| item | 26.3 | 26.2 (this tree) |
|---|---|---|
| `minecraft_version` | 26.3 | **26.2** |
| `loader_version` | 0.20.1 | **0.19.3** |
| `fabric_version` | 0.166.2+26.3 | **0.161.0+26.2** |
| `minecraft_version_range` | `>=26.3 <27` | **`>=26.2 <27`** |

Loom 1.19.4 / Gradle 9.8.2 / Java 25 / `accessWidener v2 official` are unchanged.

## Extra tooling for this tree

- `E:\移植\projecte\jm262.sh <fqcn> [grep]` — `javap` against 26.2's `minecraft-merged.jar`
  (`26.2/.gradle-home/caches/fabric-loom/26.2/minecraft-merged.jar`).
- `tools/errs3.py <log> [root]` — like `errs.py` but keeps the `symbol:` / `location:` lines.
- `tools/gen_cp.py` → `C:/Users/Administrator/AppData/Local/Temp/cp262.txt` (96 entries).
- `tools/headless.py` — boots the client, expects `exit: TIMEOUT(reached menu)`.
- `tools/headless_world.py "<world name>"` — same plus `--quickPlaySingleplayer`, so the
  integrated server actually runs (this is what exercises EMC mapping and data packs).
- Build: `cd "E:/移植/projecte/26.2" && export JAVA_HOME="C:/Program Files/Java/latest/jdk-25" && ./gradlew build --no-daemon`
- Deploy: `cp -f build/libs/ProjectEF-26.2-PE1.4.0.jar "D:/PCL 正式版 2.10.8/.minecraft/versions/26.2-Fabric 0.19.3/mods/"`

## Vanilla API drift 26.3 → 26.2 (all verified with javap)

### Rendering
- `PoseStack.rotate(Quaternionfc)` does not exist; use **`mulPose(Quaternionfc)`**.
  (`rendering/ChestRenderer`, `EntitySpriteRenderer`, `LayerYue`, `PedestalRenderer`)

### Input
- `InputConstants.Type.KEYBOARD` → **`KEYSYM`**.
- `InputConstants.isKeyDown(int)` → **`isKeyDown(Window, int)`** (two args).
  `client/ClientKeyPressHandler` and `client/PECoreClient` route through
  `Minecraft.getInstance().getWindow()`.
- `LivingEntity.swing(hand, SwingAnimation, bool)` → **`swing(hand, bool)`**.

### Blocks / items
- `CampfireBlock.douse` → **`dowse`**.
- `PushReaction.IMMOVEABLE` → **`BLOCK`** (26.2 enum is `NORMAL/DESTROY/BLOCK/IGNORE/PUSH_ONLY`).
- `BlockTags.TURNS_INTO_DIRT_PATH` does not exist; read **`ShovelItem.FLATTENABLES`**
  (widened to `accessible` in `projecte.accesswidener`).
- `BonemealableBlock` has **no `BonemealSource` parameter** in 26.2 — every call takes
  one argument less (`WorldHelper`, `rings/HarvestGoddess`).
- `DataComponents.BLOCK_TRANSFORMER` and the `BlockTransformers` class do not exist.
  `PEAxe`/`PEHoe`/`PEShovel` therefore drop the `delayedComponent(...)` call and
  `ToolHelper` resolves strip/flatten/till states itself.
- `SignTextSlot` does not exist; `WorldHelper.copySignData` uses
  `getText(boolean)` / `setText(SignText, boolean)`.
- `PotDecorations` stores **`Optional<Item>`**, not `Optional<ItemStackTemplate>`
  (`DecoratedPotProcessor`, `special/DecoratedPotMapper`).

### Entities
- `Entity.setPermanentlyInvulnerable` → **`setInvulnerable`**.
- `Entity.pushFromExplosion(Vec3)` → **`push(Vec3)`**; `Entity.doTeamsAllowDamage` does not
  exist, `NovaExplosion` uses `!source.isAlliedTo(entity)`.
- `Player.isSwinging()` → **public field `swinging`**.
- `net.minecraft.util.Prediction` does not exist: `Player.drop(stack, bool)` and
  `Inventory.placeItemBackInInventory(stack)` (`TransmutationContainer`).

### Level / time / fuel
- `ServerClockManager.getInstance(Holder).totalTicks()` → **`getTotalTicks(Holder)`**
  (`rings/TimeWatch`).
- **Fuel is not a data component in 26.2.** There is no `CookingFuel`, no
  `DataComponents.COOKING_FUEL` and no `ResolvableInt`. Burn times live in
  `Level.fuelValues()`. The mod registers them through Fabric:
  `FuelValueEvents.BUILD.register((builder, ctx) -> PEItems.registerFuelValues(builder))`
  in `PECore`, and `DMFurnaceBlockEntity#getItemBurnTime` reads
  `level.fuelValues().burnDuration(stack)`.

### Brewing
- There is **no `BrewingRecipe`, no `BrewingInput` and no `RecipeType.BREWING`** in 26.2.
  `emc/mappers/BrewingMapper` was rewritten against `ServerLevel.potionBrewing()`:
  - reagents: every item where `potionBrewing.isPotionIngredient(stack)` is true
  - mixes: `potionBrewing.hasPotionMix(input, reagent)`
  - result: **`potionBrewing.mix(reagent, input)`** — note the argument order is the
    reverse of `hasPotionMix`, matching `BrewingStandBlockEntity#doBrew`.

### Recipes / data
- `TransmuteRecipe` has no `TransmuteResult`; its result is a plain
  `private final ItemStackTemplate result` (widened in `projecte.accesswidener`).
- `ContextMap.builder()` does not exist: `new ContextMap.Builder().withParameter(k, v).create(keySet)`.
- `LootContextParamSets.CONTAINER_PROCESS` does not exist (not needed any more, see fuel).

### Data pack format
26.2 is **older** than 26.3 here, so the 26.3 fixes had to be reverted:

| file | 26.2 format |
|---|---|
| `data/projecte/advancement/**.json` | `"recipe": "<id>"` (singular) — 26.2 `RecipeUnlockedTrigger$TriggerInstance` dispatches on `"recipe"`, 26.3 on `"recipes"` |
| `data/projecte/pe_world_transmutations/defaults.json` | block states are `{"Name": "...", "Properties": {...}}` — 26.2 `StateHolder.codec` dispatches on `"Name"` and nests under `"Properties"`, 26.3 uses flat `{"id": ..., ...}` |

Recipes (`ingredients: [...]`, `key: {"#": "item"}`) and loot tables (`"name"`) were
already identical between the two versions and needed no change.

## Verification status

- `./gradlew build --no-daemon` → BUILD SUCCESSFUL, `:validateAccessWidener` passes.
- `python tools/headless.py` → `exit: TIMEOUT(reached menu)`, no `projecte` exception,
  no `Mixin apply ... failed`, no `Missing tag` / `Missing texture`.
- `python tools/headless_world.py "新的世界"` → integrated server boots, data pack loads,
  `Registered 1454 EMC values`, no `Exception during Mapping Collection`, no
  `Failed to parse`.
- Remaining `EMC Exploit:` warnings: 5, and they are the same 5 that 26.3 emits
  (vanilla nugget/block rounding). The 8 potion-related ones that appeared before the
  brewing rewrite are gone.
