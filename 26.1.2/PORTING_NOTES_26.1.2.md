# ProjectEF → MC 26.1.2 port notes

This tree started as a copy of `../26.2` (which itself is a copy of the finished `../26.3`
port). Everything in `../26.3/PORTING_NOTES.md` about the mod's own structure still holds;
`../26.2/PORTING_NOTES_26.2.md` covers everything that also applies here. Only the
differences that are **specific to 26.1.2** are listed below.

## Toolchain

| item | 26.3 | 26.2 | 26.1.2 (this tree) |
|---|---|---|---|
| `minecraft_version` | 26.3 | 26.2 | **26.1.2** |
| `loader_version` | 0.20.1 | 0.19.3 | **0.19.5** |
| `fabric_version` | 0.166.2+26.3 | 0.161.0+26.2 | **0.155.3+26.1.2** |
| `minecraft_version_range` | `>=26.3 <27` | `>=26.2 <27` | **`>=26.1.2 <27`** |

Loom 1.19.4 / Gradle 9.8.2 / Java 25 / `accessWidener v2 official` unchanged.

## Extra tooling for this tree

- `E:\移植\projecte\jm2612.sh <fqcn> [grep]` — `javap` against 26.1.2's `minecraft-merged.jar`.
- `tools/retarget.py` — rewrites the copied 26.2 headless helpers to point at
  `26.1.2-Fabric 0.19.5`, classpath file `cp2612.txt`, logs `headless2612*.log`.
- `tools/gen_cp.py` → `C:/Users/Administrator/AppData/Local/Temp/cp2612.txt` (83 entries).
- `tools/headless.py` / `tools/headless_world.py "<world>"` — same as the 26.2 tree.
- Build: `cd "E:/移植/projecte/26.1.2" && export JAVA_HOME="C:/Program Files/Java/latest/jdk-25" && ./gradlew build --no-daemon`
- Deploy: `cp -f build/libs/ProjectEF-26.1.2-PE1.4.0.jar "D:/PCL 正式版 2.10.8/.minecraft/versions/26.1.2-Fabric 0.19.5/mods/"`

## 26.1.2-only API drift (everything in the 26.2 notes also applies)

1. **`net.minecraft.world.entity.EntityTypes` does not exist.** The constants live on
   `EntityType` directly (`EntityType.PLAYER`, `EntityType.LIGHTNING_BOLT`).
   Affected: `PECore`, `gameObjs/entity/EntitySWRGProjectile`, `gameObjs/items/armor/GemHelmet`,
   `gameObjs/items/rings/SWRG`.
2. **`CriteriaTriggers` is in `net.minecraft.advancements`**, not
   `net.minecraft.advancements.triggers` (`utils/ToolHelper`).
3. **`Minecraft.screen` is a public field** again (`minecraft.gui.screen()` does not exist),
   see `client/ClientKeyPressHandler`.
4. **`LivingEntity.knockback` only has the `(double, double, double)` overload** — no
   `DamageSource`/`float` variant. This also changed the mixin target:
   `mixin/LivingEntityMixin` now injects `knockback(DDD)V` and its handler is
   `projecte$cancelFullSetKnockback(double power, double xd, double zd, CallbackInfo ci)`.
   `EntitySWRGProjectile` drops the extra arguments as well.
5. **`BlockEntityType`'s constructor and `BlockEntityType.BlockEntitySupplier` are private**,
   and there is no `BlockEntityType.Builder`. Registration must go through Fabric:
   `FabricBlockEntityTypeBuilder.<BE>create(factory, blocks).build()`
   (`gameObjs/registration/impl/BlockEntityTypeDeferredRegister`, with the explicit
   `<BE>` type witness — without it javac fails with
   `inference variable BE#1 has incompatible equality constraints`).
6. **No `ColorCollection` for banners**: `Blocks.BANNER` does not exist, only
   `WHITE_BANNER` … `BLACK_BANNER`, and `BannerBlock#byColor` is gone too. `DecoratedShieldProcessor`
   gained a `bannerByColor(DyeColor)` switch.

## Data pack format

Identical to 26.2, and both differ from 26.3:

- `data/projecte/advancement/**.json` uses the singular `"recipe"` key
  (verified: `RecipeUnlockedTrigger$TriggerInstance.<clinit>` does `ldc "recipe"`).
- `data/projecte/pe_world_transmutations/defaults.json` uses
  `{"Name": ..., "Properties": {...}}` (verified: `StateHolder.NAME_TAG = "Name"`,
  `StateHolder.PROPERTIES_TAG = "Properties"`).

`26.1.2/src/main/resources` is byte-identical to `26.2/src/main/resources`; all 464 data
JSONs and 250 item definitions parse cleanly and are present in the jar.

## Verification status

- `./gradlew build --no-daemon` → **BUILD SUCCESSFUL**, `:validateAccessWidener` passes,
  jar is 4 491 508 bytes and deployed.
- `tools/headless.py` → `exit: TIMEOUT(reached menu)` with no `projecte` exception and no
  `Mixin apply ... failed` (this run predates the knockback mixin fix; the jar now in
  `mods/` contains the corrected `knockback(DDD)V` handler — verified with
  `javap moze_intel.projecte.mixin.LivingEntityMixin` on the built jar).
- In-world headless run was interrupted by the user, who asked not to launch the game.
  Static checks were done instead: every mixin target verified against the 26.1.2 jar
  (`LivingEntity.isInvulnerableTo(ServerLevel, DamageSource)`,
  `LivingEntity.hurtServer(ServerLevel, DamageSource, float)`,
  `LivingEntity.getDamageAfterArmorAbsorb(DamageSource, float)`, `LivingEntity.knockback(DDD)`,
  `ItemStack.forEachModifier(EquipmentSlotGroup, TriConsumer)` +
  `(EquipmentSlot, BiConsumer)`, `AbstractClientPlayer.getFieldOfViewModifier(ZF)F`,
  `TntBlock.prime(Level, BlockPos)Z`, `FireBlock.checkBurnOut(Level, BlockPos, int, RandomSource, int)`,
  `ItemEntity.playerTouch(Player)`, `Player.tick()`, `Item.getCraftingRemainder()`).
- Brewing mapper fix was carried over from 26.2 (26.1.2 has the same `PotionBrewing` API:
  `isPotionIngredient`, `hasPotionMix`, and `mix(reagent, input)` argument order as seen in
  `BrewingStandBlockEntity#doBrew`), so the 26.2 result — 1454 EMC values, zero
  potion-related `EMC Exploit` warnings — is expected here too.
- One host-side problem found and fixed while setting up verification: the game's
  `assets/indexes/30.json` (the 26.1.2 asset index) was 548 391 zero bytes. It was
  re-downloaded from Mojang and verified against its SHA-1
  `2c17565f9cd7dbb95294e71fe258d65d6a8f0360`. This was broken before this port and would
  have broken any 26.1.2 launch, not just this mod.
