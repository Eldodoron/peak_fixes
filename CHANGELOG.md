# PEAK Fixes Changelog

**Target Platform:** Minecraft `1.21.1` / NeoForge `21.1.265`
**Current Build:** `v1.0.46` (`105` Mixins / `94` config toggles in `config/peak_fixes-mixins.properties`)
**Author:** `eldodoron`

---

## `v1.0.46` - 2027-01-02

### JEI 19.76 Legacy Cooking Category Compatibility
- **JEI (`19.76.1.484`) - `JeiAbstractCookingCompatMixin` (`fix.jei.legacy_cooking_category_extras`):** Restores the `addExperience(IRecipeExtrasBuilder, RecipeHolder)` and `addCookTime(IRecipeExtrasBuilder, RecipeHolder)` overloads on `AbstractCookingCategory` (delegating to the new private `float, boolean` and `int` methods) so addons compiled against older JEI releases (such as Avaritia's Delight `1.6.3` `ExtremeStoveRecipeCategory`) no longer crash with `NoSuchMethodError`.

### Build & Config
- Added `jei-1.21.1-neoforge-19.76.1.484.jar` as a `compileOnly` dependency (via `resolveCompileJar`) in `build.gradle`.
- Added config toggle `fix.jei.legacy_cooking_category_extras` (default `true`).

---

## `v1.0.45` - 2027-01-02

### Relics Non-Blocking Fluid Collision
- **Relics (`0.10.7.8`) - `RelicsFluidCollisionMixin` + `RelicsFluidCollisionFastPath` (`fix.relics.nonblocking_fluid_collision`):** Priority-1500 mixin rewriting Relics' merged `EntityMixin.fluidCollision` handler on `Entity` in `PeakFixesMixinPlugin.postApply` (generalized into `rewriteBlockingFluidCollision` alongside LionfishAPI). Eliminates per-call `int[12][3]` and `BlockPos` allocations, caches the chunk across the 12 probes, reads fluid states via non-blocking `ChunkSource.getChunkNow(cx, cz)` to prevent `ServerChunkCache$MainThreadExecutor.managedBlock` stalls on the server thread, and keeps `FluidCollisionEvent` behavior identical.
- **Verified Benchmarks:** Relics `fluidCollision` dropped from `4,624 ms` (`4,620 ms` `managedBlock`) to `8-16 ms` (`0 ms` `managedBlock`). Overworld `Y=200` flight Server MSPT 1m improved `228.14 -> 93.21 ms` (`-59.1%`), `median=115.71 -> 46.31 ms`, `p95=672.59 -> 242.14 ms`. Client heap check showed `ClientLevel=1`, `LocalPlayer=1` (`3,918.7 MB`, zero leak).

### Build & Config
- Added `relics-1.21.1-0.10.7.8.jar` as a `compileOnly` dependency (via `resolveCompileJar`) in `build.gradle`.
- Added config toggle `fix.relics.nonblocking_fluid_collision` (default `true`).

---

## `v1.0.44` - 2027-01-02

### LionfishAPI Non-Blocking Fluid Collision & Punchy Render/Tick Fast Paths
- **LionfishAPI (`3.1`) - `LionfishFluidCollisionMixin` + `LionfishFluidCollisionFastPath` (`fix.lionfishapi.nonblocking_fluid_collision`):** Priority-1500 mixin rewriting LionfishAPI's merged `EntityMixin.fluidCollision` handler on `Entity` in `PeakFixesMixinPlugin.postApply`. Deduplicates the original 12 offsets (which collapsed to 6 unique integer `BlockPos` offsets), eliminates the per-call `double[12][3]` and `BlockPos` allocations, caches the chunk across the 6 probes, and reads fluid states via non-blocking `ChunkSource.getChunkNow(cx, cz)` so unloaded chunks never block the server thread inside `ServerChunkCache$MainThreadExecutor.managedBlock`. Adds a fast AABB pre-check before constructing `VoxelShape` objects while preserving identical `StandOnFluidEvent` behavior for Ignitium boots.
- **Punchy (`3.2c`) - `PunchyArmCaptureSkipRenderMixin` (`fix.punchy.skip_arm_capture_model_render`):** Redirects `ModelPart.render` inside `PunchyArmRenderer.renderArmBase` to return immediately when the consumer returned by `ArmCapture.getBuffer` is Punchy's `NoVertices` sink, avoiding redundant EMF model traversal during pose capture while keeping pose recording and arm overlays intact.
- **Punchy (`3.2c`) - `PunchyConfigBlacklistCacheMixin` + `PunchyApiRegistryCacheMixin` + `PunchyBlacklistCache` (`fix.punchy.cache_blacklist_checks`):** Memoizes `PunchyConfig.findBlacklistMatch` by `Item` (skipped when TACZ virtual gun keys are active, invalidated on `load`/`applyAndSave`) and caches `ApiRegistry.handLeftToMinecraft` per client tick and hand using primitive keys only (no strong `Player`/`Level` references).
- **Verified Benchmarks:** LionfishAPI `fluidCollision` dropped from `2,156 ms` OW / `5,148 ms` multi-dim (`managedBlock` stalls) to `12-44 ms` (`0 ms` `managedBlock`). Punchy `PunchyArmRenderer.renderArmBase` dropped from `824 ms` to `148 ms` (`-82.0%`), and `isBlacklistedForArm` / `shouldSuppressVanillaHandBob` dropped below the `25 ms` sample threshold.

### Build & Config
- Added `lionfishapi-3.1.jar` as a `compileOnly` dependency in `build.gradle`.
- Added config toggles `fix.lionfishapi.nonblocking_fluid_collision`, `fix.punchy.skip_arm_capture_model_render`, and `fix.punchy.cache_blacklist_checks` (all default `true`).

---

## `v1.0.43` - 2026-12-31

### Meridian 1.0.6 Migration
- **Ported 10 Meridian Mixins to `1.0.6` remapped classes and descriptors:**
  - `MeridianLiveStructurePlacementMixin`: `obf.asw` -> `obf.bcf` (`obf.bcc`, `obf.bcg`)
  - `MeridianLivePlacementFallbackMixin`: `obf.abi` -> `obf.ajl` (`obf.bcb`)
  - `MeridianStructureFilterMixin`: `obf.abj` -> `obf.ajm`
  - `MeridianVirtualBlockBudgetMixin`: `obf.abn` -> `obf.ajq`
  - `MeridianStructureMergeBudgetMixin`: `obf.jp` -> `obf.oi` (`obf.aad`, `obf.ok`, `obf.oh`, `obf.od`)
  - `MeridianTreeCrownGuardMixin`: `obf.hl` -> `obf.ln` (`obf.lf`, `obf.zy`)
  - `MeridianNonTreeEmitterMixin`: `obf.ij` -> `obf.mn` (`obf.mw`, `obf.qh`)
  - `MeridianAsyncLoginSyncMixin`: `obf.wc` -> `obf.adp` (`obf.aqa`, `obf.aqa$a`, `obf.agj`, `obf.vr`), injecting directly at the `adp.a(MinecraftServer)` call site inside `a(MinecraftServer, ServerPlayer, Consumer)`
  - `MeridianImposterCarvingMaskMixin`: `obf.zz` -> `obf.aic`
  - `MeridianMapExportGuardMixin`: `obf.ahl` -> `obf.aqi`
- **Retired for `1.0.6` (kept pinned to exact `1.0.4`):**
  - `MeridianAquiferVoidGuardMixin`: Upstream `1.0.6` widened `obf.baq.b(II)I` arithmetic to `long` and clamped with `Math.min(2147483647L, ...)`.
  - `MeridianOverhangColumnGuardMixin`: Upstream `1.0.6` refactored overhang material storage from `hm[]` to `lq[]` / `lt` geometry records; left pinned to `1.0.4` pending in-game verification of foliage rendering.
- **Build:** Updated `compileOnly` reference in `build.gradle` to `meridian-1.21.1-NeoForge-1.0.6.jar`.

---

## `v1.0.42` - 2026-12-30

### HealthBars Redirect Signature Fix
- **HealthBars (`21.1.1`) - `HealthBarsLevelTextBatchMixin`:** Added `@Coerce` to `peakFixes$skipPerStringFlush(@Coerce GuiGraphics instance)` to fix the `InvalidInjectionException` thrown when `CustomGuiGraphics` loaded in-world.

---

## `v1.0.41` - 2026-12-30

### HealthBars Batching, Simply More Holder Cache & Shine Reload Cache Fix
- **HealthBars (`21.1.1`) - `HealthBarsLevelTextBatchMixin` (`fix.healthbars.batch_level_text`):** Redirects per-string `CustomGuiGraphics.flush()` inside both `drawString` overloads so in-level mob health bar labels batch across entities instead of forcing `BatchableBufferSource.endBatch()` on every label (`4.9%` / `2,824 ms` active Render thread in Spark `hA7LooZpEH`).
- **Simply More (`1.3.0_alpha`) - `SimplyMoreStatusEffectCacheMixin` (`fix.simplymore.cache_status_effect_holders`):** Caches `StatusEffectRegistry.getReference()` `Holder<MobEffect>` lookups in a `ConcurrentHashMap` to avoid repeated Architectury registry map lookups on every `Mob.getTarget()` check (`1.5%` / `752 ms` active Server thread across 53 call sites in Spark `hA7LooZpEH`).
- **Shine (`2.0.2`) - `ShineUniformCacheReloadMixin` + `ShineUniformCacheCleaner` (`fix.shine.clear_uniform_cache_on_reload`):** Reflection-based helper invoked at the tail of `GameRenderer.reloadShaders` to clear `ColoredLightRenderer`'s `UNIFORM_LOCATIONS` map and cached program/upload state, preventing stale OpenGL uniform locations from triggering post-reload `GL_INVALID_OPERATION` errors on `rendertype_translucent:default`.

### Config
- Added config toggles `fix.healthbars.batch_level_text`, `fix.simplymore.cache_status_effect_holders`, and `fix.shine.clear_uniform_cache_on_reload` (all default `true`).

---

## `v1.0.40` - 2026-12-30

### Alex's Caves World-Switch Biome Holder Fix
- **Alex's Caves (`2.0.10`) - `AlexsCavesBiomeHolderGuard` (`fix.alexscaves.reset_biome_holder`):** Reflection-based server lifecycle guard with zero hard runtime dependency on `alexscaves`. Resets `ACBiomeMapHolder` and `ACWorldSeedHolder` on `ServerStoppedEvent` (at `LOWEST` priority, after the departing server has shut down) and explicitly resets and refreshes both holders from the new server's `RegistryAccess` and world seed on `ServerAboutToStartEvent` (at `HIGHEST` priority). Prevents stale `Holder<Biome>` references from a prior singleplayer world from being serialized with ID `-1` inside chunk packets (`IllegalArgumentException: No value with id -1` at `LevelChunkSection.read`).

### Config
- Added config toggle `fix.alexscaves.reset_biome_holder` (default `true`).

---

## `v1.0.39` - 2026-12-30

### Migrated Gameplay Feature to PEAKCore
- Moved Twilight Forest unique boss trophy deduplication (`ApothicEnchantingUniqueTrophyMixin`, `ApothicTrophyDeduplicator`, and config toggle `fix.apothic_enchanting.unique_twilight_trophies`) to `PEAKCore` (`peak_core`), keeping `peak_fixes` focused on performance, stability, and leak fixes.

---

## `v1.0.38` - 2026-12-29

### Placebo Brewing Mixes Concurrency Fix
- **Placebo (`9.9.4`) - `PlaceboMixRegistryThreadSafetyMixin` (`fix.placebo.threadsafe_potion_mixes`):** Common mixin targeting `dev.shadowsoffire.placebo.systems.mixes.MixRegistry`. Replaces `MixRegistry.makeMutable(PotionBrewing)`'s plain `ArrayList` copies of `containerMixes` and `potionMixes` with `CopyOnWriteArrayList`. Fixes `ConcurrentModificationException` during `clientbound/minecraft:update_recipes` encoding when Netty threads iterate `MinecraftServer.potionBrewing()` (via Immersive Engineering's `PotionHelper.applyToAllPotionRecipes`) while the client processes Placebo's `brewing_mixes` sync.

### Config
- Added config toggle `fix.placebo.threadsafe_potion_mixes` (default `true`).

---

## `v1.0.37` - 2026-12-29

### Meridian Aquifer Void Guard Fix
- **Meridian (`1.0.4`) - `MeridianAquiferVoidGuardMixin` (`fix.meridian.aquifer_void_guard`):** Fixed dimension `minY` resolution to read `aiq.c()` (`-64` in Overworld, `0` in The End) instead of `ari.a` (which is `seaLevel`, `63` in Overworld). Also tracks `overflowFloor = Math.min(dimMinY, seaLevel)` for the `arh.b(int, int)` overflow guard. Prevents Overworld ocean and valley columns from clamping above sea level and falling back from `java-graph` to `generator`.

---

## `v1.0.36` - 2026-12-29

### Meridian Chunk Upgrade & Worldgen Export Fixes
- **Meridian (`1.0.4`) - `MeridianImposterCarvingMaskMixin` (`fix.meridian.imposter_carving_mask`):** Common mixin targeting `com.leclowndu93150.meridian.obf.zz`. Redirects `ProtoChunk.getCarvingMask(GenerationStep.Carving)` in `zz.a(ChunkAccess)` to return `null` when the chunk is an `ImposterProtoChunk`. Prevents `UnsupportedOperationException: Meaningless in this context` during fixed-feature generation on chunks wrapping already-loaded spawn chunks. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianMapExportGuardMixin` (`fix.meridian.map_export_guard`):** Common mixin targeting `com.leclowndu93150.meridian.obf.ahl`. Guards `ahl.a(Map, Map)` against `UnsupportedOperationException` thrown by map implementations such as ModernFix's `ItemMesherMap.entrySet()`, allowing multiplayer worldgen sync export to complete instead of aborting. Pinned to exact version `1.0.4`.

### Config
- Added config toggles `fix.meridian.imposter_carving_mask` and `fix.meridian.map_export_guard` (both default `true`).

---

## `v1.0.35` - 2026-12-29

### Meridian Multiplayer Join Freeze Fixes
- **Meridian (`1.0.4`) - `MeridianAquiferVoidGuardMixin` (`fix.meridian.aquifer_void_guard`):** Common mixin targeting `com.leclowndu93150.meridian.obf.arh`. Clamps `arh.b(int, int)` preliminary surface return values that overflowed `Integer.MAX_VALUE + ari.f + 1` back to `Integer.MAX_VALUE`, and clamps `minY` in `arh.a(aio, int, int, int, int)` to the dimension's real `minY`. Prevents infinite loops in void dimensions with `aquifers_enabled: true` (such as `minecraft:the_end` with `the_beyond`) on both the server thread and singleplayer background workers. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianAsyncLoginSyncMixin` (`fix.meridian.async_login_sync`):** Common mixin targeting `com.leclowndu93150.meridian.obf.wc`. Moves Meridian's first multiplayer `ym.a(MinecraftServer)` dimension-sampler preparation and worldgen sync payload build onto `tn.a()` (`Util.backgroundExecutor()`) instead of blocking the server thread synchronously when a second player joins. Pinned to exact version `1.0.4`.

### Config
- Added config toggles `fix.meridian.aquifer_void_guard` and `fix.meridian.async_login_sync` (both default `true`).

---

## `v1.0.34` - 2026-12-29

### Mega-Base & Spell-Combat Performance Fixes
- **Minecraft (`1.21.1`) - `MapItemBiomePreviewMixin` (`fix.minecraft.no_chunkload_map_preview`):** Redirects `ServerLevel.getBiome(BlockPos)` inside `MapItem.renderBiomePreviewMap` to sample directly from `BiomeSource.getNoiseBiome(...)` using `QuartPos`. Prevents explorer-map creation (such as `integrated_api`'s `MerchantMapUpdating.updateMap`, which stalled the server thread for `4,952 ms` and triggered `14,936 ms` of `ServerChunkCache.getChunk` waits in Spark `aBuStDSFuX`) from synchronously loading or generating up to 1,024 distant chunks.
- **Iron's Spellbooks (`3.16.5`) - `IronsSpellbooksClientMagicDataMixin` (`fix.irons_spellbooks.reuse_empty_synced_data`):** Reuses the shared `ClientMagicData.emptySyncedData` singleton for non-player, non-`IMagicEntity` living entities instead of allocating a new `SyncedSpellData` object on every render frame.
- **Mega-Base Benchmark (`megabase_stress_bench`, `QpDBYd1cbw` / `aBuStDSFuX` -> `vSrZCdA43b` / `uftyilrdJH`):** Avg FPS `27.8 -> 39.3` (`+41.4%`), 1% low `3.2 -> 11.5` (`3.6x`), max spike `1,062.14 ms -> 206.24 ms` (`5.1x` lower), `gt100ms` spikes `11 -> 2`, GC pauses `40 / 1,018 ms -> 28 / 621 ms`, server `mspt_1m.max` `4,803 ms -> 1,073 ms`. *(Note: villager explorer-map offers had already been generated and persisted during the baseline run, so `MerchantMapUpdating.updateMap` did not re-fire in the follow-up capture.)*

### Config
- Added config toggles `fix.minecraft.no_chunkload_map_preview` and `fix.irons_spellbooks.reuse_empty_synced_data` (both default `true`).

---

## `v1.0.33` - 2026-12-29

### Batch 1: Correctness & Concurrency Fixes
- **TerraBlender (`4.1.0.8`) - `TerraBlenderThreadLocalAreaContextMixin` (atomic group `terrablender_lockfree_area_cache`):** Moves `AreaContext`'s mutable `rval` PRNG state into a `ThreadLocal<long[]>` so concurrent cache misses under `TerraBlenderLockfreeAreaMixin` no longer race on shared PRNG state and cache wrong region or biome IDs. Grouped atomically with `TerraBlenderLockfreeAreaMixin` under `fix.terrablender.lockfree_area_cache`.
- **Alex's Caves (`2.0.10`) - `AlexsCavesLockfreeSeedMixin`:** Keeps the lock-free fast paths when `worldSeed`/`currentDimension` are unchanged, and synchronizes slow-path writes on the same `ACWorldSeedHolder.class` monitor used by upstream `ACWorldSeedHolder.reset()` to prevent TOCTOU races between `initialized`, `worldSeed`, and `currentDimension`.
- **Alex's Caves (`2.0.10`) - `AlexsCavesStructureCheck` + `AlexsCavesFastStructureGuardMixin` + `AlexsCavesFastGetBiomesWithinMixin`:** Lowered the Voronoi pre-check `GRID_STEP` from `24` to `8` (2 quarts) so warped cave biome boundaries at `cave_biome_width_randomness = 0.75` cannot slip between sample points. Replaced the `depth` counter with direct per-call context assignment and `BiomeSource` identity verification so an exception inside `findGenerationPoint` cannot permanently wedge the thread's guard state.
- **Distant Horizons (`3.5.0`) - `SizingConcurrentLinkedQueue`:** Fixed `size` underflow drift under concurrency. `removeIf()` now iterates and decrements only after `super.remove(element)` succeeds; `iterator().remove()` now removes via `super.remove(target)` and decrements only when removal returns `true` (throwing `IllegalStateException` when called improperly). Added `Objects.requireNonNull` checks in `removeIf`, `removeAll`, and `retainAll`.
- **Sable (`2.0.6`) - `SableBodyTracker` + `RapierBoxHandleMixin` + `RapierRopeHandleMixin`:** Replaced non-atomic `computeIfAbsent`/`remove` sequences with atomic `ConcurrentHashMap.compute` and `computeIfPresent` calls so live rope/box handles cannot be orphaned during concurrent add/remove, and moved handle untracking hooks in `RapierBoxHandleMixin` and `RapierRopeHandleMixin` from `@At("HEAD")` to `@At("RETURN")`.

### Batch 2: Leaks & Multiplayer Fixes
- **Distant Horizons (`3.5.0`) - `DhClientLeakCleaner`:** Calls `AutoCloseable.close()` on removed `ChunkUpdateQueueManager` instances during client dimension unload so their `DH-Chunk Update Queue` thread terminates instead of leaking. Also clears `KeyedClientLevelManager_neoforge` cache entries and closes client `ClientLevelWrapper` queue managers on client logout while leaving integrated-server wrappers untouched.
- **Apothic Enchanting (`1.6.4`) - `peak_fixes.mixins.json` + `ApothicEnchantingUniqueTrophyMixin` + `ApothicTrophyDeduplicator`:** Moved `ApothicEnchantingUniqueTrophyMixin` from `"client"` to `"mixins"` (common) so dedicated servers enforce the single-trophy-per-boss enchanting cap in sync with clients. Converted `ApothicTrophyDeduplicator` to a re-entrant `ThreadLocal<ArrayDeque<Set<String>>>` stack with automatic cleanup on exit.
- **FTB Chunks (`2101.1.21`) - `FtbChunksYagmGraveMixin`:** Added `chunk == null` and `player instanceof FakePlayer` guards so the YAGM grave access override never bypasses `noWilderness` or `ALLOW_FAKE_PLAYERS=CHECK` on expired/public graves.
- **Leaky (`3.8`) - `LeakyItemLeakCleaner`:** When clearing a departed player's `ItemEntity.closePlayer` reference, reassigns to the nearest live non-departed player within 32 blocks when one exists. Also rebinds nearby `closePlayer == null` items on player login and dimension entry so items do not stay permanently throttled or fast-despawning.
- **Sophisticated Backpacks (`3.26.27`) - `SophisticatedBackpacksRenderInfoMixin` + `SophisticatedBackpacksRenderCache`:** Clears the cached `BackpackRenderInfo.backpack` supplier to an empty-stack supplier before storing (preventing strong `ItemStack` retention; skips caching if clearing fails), removed `NULL_KEY` caching so legacy backpacks lacking `RENDER_INFO_TAG` migrate normally without aliasing, and replaced `ThreadLocal<Object>` with a re-entrant `ThreadLocal<ArrayDeque<Object>>` stack.

### Batch 3: Visuals & Polish Fixes
- **GnKinetics (`1.0m`) - `GnKineticsVisualCompat`:** Routes the 4 hollow custom cogwheels (`CustomCogWheelBlock.isHollowed()`) to a no-op Flywheel visual and falls back to vanilla `CustomCogWheelRenderer`, avoiding phantom `(0,0,0)` shafts and shaft-direction defects from upstream `CustomCogWheelVisual`, while keeping all 14 non-hollow custom cogwheels instanced in Flywheel.
- **Shine (`2.0.2`) - `BloomConfigMixin` + `BloomSelectionMixin` + `ShineBloomState` (atomic group `shine_skip_disabled_bloom`):** Tracks Bloom enabled state via `volatile` fields updated from `BloomConfig.set`/`load`, and schedules `LevelRenderer.allChanged()` when Bloom transitions from disabled back to enabled so previously meshed chunks recover bloom without pressing F3+A.
- **Punchy (`3.2c`) - `PunchyClientMixin`:** Tracks `peakFixes$reloadAttempted` on `onResourceReloadBase` so early pre-reload tick passes are still suppressed without permanently disabling retry after a real reload failure, and gates delayed settle suppression on `RESOURCES_READY`.
- **Sable (`2.0.6`) - `SubLevelPhysicsSystemMixin`:** Checks `arbitraryObjects` and `queuedWakeUps` emptiness alongside `getAllSubLevels()` and `peakFixes$isIdle()`, and runs `container.processSubLevelRemovals()` before canceling `tickPipelinePhysics`.
- **Sable (`2.0.6`) - `SableEmptyEntityGetterMixin`:** Restores Sable's `aabb.getSize() <= 100000.0D` safety guard so oversized AABBs fall through to upstream `logError(aabb)` instead of querying `this.delegate.get(...)`.
- **Docs Cleanliness:** Replaced the two remaining en-dashes in older `CHANGELOG.md` entries with plain ASCII hyphens.

---

## `v1.0.32` - 2026-12-29

### Create Mega-Factory Performance (GnKinetics, Apokinetics, Sable)
- **GnKinetics (`1.0m`) - `GnKineticsVisualCompat` (`fix.gnkinetics.use_flywheel_custom_cog_visual`):** Registers GnKinetics' existing `CustomCogWheelVisual` with Flywheel (`skipVanillaRender=true`) during `FMLClientSetupEvent` for `GearsBETypes.CUSTOM_COGWHEELS` (18 custom cogwheel blocks). Gears n' Kinetics ships a complete Flywheel visual class but omitted `.visual(...)`, forcing every custom cogwheel into immediate-mode rendering via `ShadeSeparatingSuperByteBuffer.renderInto`. In Create mega-factory Spark profiling (`4YSY24Gpe4 -> lozc4yIslS`), `CustomCogWheelRenderer.renderSafe` dropped from `3,088 ms` (`10.7%` of Render thread) to `0 ms` (absent), `SafeBlockEntityRenderer.render` dropped `3,104 ms -> 752 ms` (`4.1x`), and `ShadeSeparatingSuperByteBuffer.renderInto` dropped `1,592 ms -> 36 ms` (`44x`).
- **Apokinetics (`1.0.12`) - `ApokineticsGemRuntimeMixin` + `ApokineticsGemEffectsMixin` + `ApokineticsFastSocketHelper` (`fix.apokinetics.fast_unsocketed_machines`, atomic group `apokinetics_fast_unsocketed`):** Short-circuits `MachineGemRuntime.adjustKineticSpeed`, `MachineGemEffects.bonus`, and `MachineGemEffects.levelValue` when the target block entity (or connected crushing wheel pair/belt controller) has zero socketed gems using `getExistingDataOrNull`, avoiding redundant `MachineSocketTarget.resolve` calls, `MachineCompatibility` scans, and `getData()` attachment allocations. Eliminated `408-460 ms` (`5.3-6.0%`) on Server thread and reduced `832 ms` (`2.9%`) on Render thread down to `80 ms` in `hasCrushingWheelSockets` (`msR5HveGx7 -> 30KpVJVfz5`, `4YSY24Gpe4 -> lozc4yIslS`).
- **Sable (`2.0.6`) - `RapierPhysicsPipelineMixin` (`fix.sable.skip_empty_physics`):** Removed `activeContraptions` from blocking `peakFixes$isIdle()` when `activeSubLevels`, `recentCollisions`, `queuedWakeUps`, and extra bodies are all empty. Kinematic Create contraptions need no Rapier steps until a dynamic body enters the dimension. Eliminated `332-352 ms` (`4.6%` of active Server thread) in `SubLevelPhysicsSystem.tickPipelinePhysics` / `Rapier3D.step` (`msR5HveGx7 -> 30KpVJVfz5`).

### Config & Build
- Added `compileOnly` dependencies for `apokinetics-1.0.12.jar` and `create-1.21.1-6.0.10.jar`.
- Updated `PeakFixesMod` constructor to accept NeoForge `IEventBus` for client setup visual registration.
- Added config toggles `fix.gnkinetics.use_flywheel_custom_cog_visual` and `fix.apokinetics.fast_unsocketed_machines` (both default `true`).

---

## `v1.0.31` - 2026-12-29

### Startup Log Cleanliness & OpenGL 3.3 Shader Compatibility
- **Additional Attributes (`1.2.3`) - `AdditionalAttributesISEventsMixin` (`fix.additional_attributes.defer_attribute_registry_freeze`):** Skips the two premature `MappedRegistry.freeze()` calls inside `ISEvents.registerAttributes(RegisterEvent)` (fired during Iron's Spellbooks `SpellRegistry` and `SchoolRegistry` registration). NeoForge already unfreezes registries before `postRegisterEvents()` and freezes them once in `GameData.freezeData()` after `CommonHooks.modifyAttributes()` populates `FORGE_ATTRIBUTES`. Eliminated all `1,224` false `Entity <id> has no attributes` `ERROR` lines on both `PEAK-Lite` (`1,347 -> 123` total `/ERROR]` lines) and `PEAK-dev` (`130` total `/ERROR]` lines) and restored real post-`modifyAttributes()` validation.
- **Veil (`4.3.2`) - `VeilShaderFeatureMixin` (`fix.veil.ssbo_memory_qualifiers`):** Injects `#extension GL_ARB_shader_image_load_store : enable` alongside `#extension GL_ARB_shader_storage_buffer_object : require` in `ShaderFeature.modifyShader`. Fixes `ERROR: 0:24: 'readonly' : reserved word` / `Failed to create shader veil:light/indirect_sphere` on GLSL versions below 420 (such as OpenGL 3.3 core). Verified `0` `indirect_sphere` errors across both `PEAK-Lite` and `PEAK-dev`.

### Config
- Added config toggles `fix.additional_attributes.defer_attribute_registry_freeze` and `fix.veil.ssbo_memory_qualifiers` (both default `true`).

---

## `v1.0.30` - 2026-12-29

### World Generation & Biome Lookup Performance
- **GnKinetics (`1.0m`) - `GearsRemapperBlockFieldMixin` + `GearsRemapperItemFieldMixin` + `GearsRemapperMixin` (`fix.gnkinetics.fast_remapper`, atomic group `gnkinetics_fast_remapper`):** Stores the remap target directly on nullable fields added to `Block` (`PeakRemappableBlock`) and `Item` (`PeakRemappableItem`), replacing `IdentityHashMap.get()` on every `BlockState.getBlock()`, `Block.defaultBlockState()`, and `ItemStack.getItem()` call with a single field read. Also adds `HEAD` fast paths to `remapBlockState` and `remapItemStack`. Eliminated `25,380 ms` (`9.9%` of `c2me-worker`) in Chunky Overworld profiling (`qsr3TW9cVM -> ig6Rnog4AA`).
- **TerraBlender (`4.1.0.8`) - `TerraBlenderLockfreeAreaMixin` + `TerraBlenderLocalAreaCache` (`fix.terrablender.lockfree_area_cache`):** Replaces the shared `StampedLock`-guarded cache inside `terrablender.worldgen.noise.Area.get(int, int)` with a lock-free thread-local direct-mapped cache (up to 2,048 entries per area). Dropped `c2me-worker` `StampedLock` time from `6,296 ms` to `24 ms` (`262x` reduction).
- **Biolith (`3.0.14`) - `BiolithRTreeLastLeafMixin` + `BiolithFastTerraBlenderCompatMixin` + `BiolithFastVanillaCompatMixin` + `BiolithFastSearchHelper` (`fix.biolith.fast_biome_search`, atomic group `biolith_fast_biome_search`):** Routes `TerraBlenderCompatNeoForge.getBiome` and `VanillaCompat.getBiome` through vanilla's allocation-free `Climate.RTree.search` whenever sub-biome border blending (`subBiomeRequests` / `penultimate`) is not active for the matched biome, using cached `MethodHandle`s for `search()` and `BiolithFittestNodes(Leaf, long)`. Cut `c2me-worker` biome search time from `31,088 ms` (`12.2%`) to `10,620 ms` (`5.3%`, `2.9x` faster) and Overworld spawn prep from `27.9s` to `4.6s`.

### Build
- Added `compileOnly` dependency for `TerraBlender-neoforge-1.21.1-4.1.0.8.jar`.

---

## `v1.0.29` - 2026-12-29

### World Generation & Chunk Loading
- **Alex's Caves (`2.0.10`) - `AlexsCavesFastStructureGuardMixin` + `AlexsCavesFastGetBiomesWithinMixin` + `AlexsCavesStructureCheck` (`fix.alexscaves.fast_structure_biome_check`, atomic group `alexscaves_fast_structure_biome_check`):** Pre-checks Alex's Caves' O(1) Voronoi grid (`ACBiomeRarity.getACBiomeForPosition`) on a 24-block grid before allowing `ac_findGenerationPoint` hooks on `RuinedPortalStructure` (radius 80), `MineshaftStructure` (radius 50), `ShipwreckStructure` (radius 29, `ABYSSAL_CHASM` only), and `JigsawStructure` (radius 50) to run full 3D `BiomeSource.getBiomesWithin` scans through Biolith/TerraBlender. Eliminates massive `structure_starts` stalls when generating Overworld chunks away from Alex's Caves biomes (in Spark `vZNbkKnfhR`, these hooks consumed `37.5s` / `15.6%` of all `c2me-worker` CPU and caused a `61.4s` single-chunk stall).
- **Meridian (`1.0.4`) - `MeridianLivePlacementFallbackMixin` (`fix.meridian.live_structure_placement`):** Removed `synchronized (this)` monitors around `StructurePlacement.isStructureChunk` calls since Structurify's `StructurePlacementResolver.USE_ORIGINAL_PLACEMENT_CHUNKS_ONLY` is already a `ThreadLocal<Boolean>` and `isStructureChunk` is thread-safe. Dropped `Meridian-Structures` CPU from `46,740 ms` to `484 ms` (`96.6x` faster) in flight Spark comparisons (`vZNbkKnfhR` vs `x0CuwUpAu3`).

---

## `v1.0.28` - 2026-12-29

### Distant Terrain & Structure Accuracy
- **Meridian (`1.0.4`) - `MeridianTreeCrownGuardMixin` (`fix.meridian.fix_tree_pillars`):** Rejects crownless tree templates returned by `obf.hl.a` when zero leaf clusters are produced (such as `twilightforest:hollow_stump` and `twilightforest:fallen_hollow_log`), preventing bare vertical trunk poles. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianNonTreeEmitterMixin` (`fix.meridian.fix_tree_pillars`):** Cancels Meridian's procedural fallback tree emitter (`obf.ij.a`) when a species has no leaves block or matches non-tree ground decorations (`hollow_stump`, `fallen_hollow_log`, `fallen_log`, `dead_log`), stopping crownless fallback poles from spawning in distant terrain. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianOverhangColumnGuardMixin` (`fix.meridian.fix_tree_pillars`):** Skips Meridian's coarse (`step > 4`) solid 4x4 overhang column stretch inside `obf.ii.a(int, int, int, ln)` when the overhang material is non-opaque (translucent or cutout foliage), eliminating vertical leaf-pillar walls in dense forests such as the Twilight Forest while preserving solid building overhangs like towers. Pinned to exact version `1.0.4`.

---

## `v1.0.27` - 2026-12-29

### Distant Terrain & Structure Accuracy
- **Meridian (`1.0.4`) - `MeridianStructureMergeBudgetMixin` (`fix.meridian.raise_virtual_block_budget`):** Raises Meridian's hardcoded structure terrain-merge budgets inside `obf.jp.a` (`524,288` -> `2,097,152` blocks, `4,194,304` -> `16,777,216` volume cells, and `65,536` -> `131,072` columns) so they align with `MeridianVirtualBlockBudgetMixin` and prevent `Structure terrain merge exceeds the block budget` failures on large structures like `alexscaves:ocean_trench`. Pinned to exact version `1.0.4`.

---

## `v1.0.26` - 2026-12-28

### Distant Terrain & Structure Accuracy
- **Meridian (`1.0.4`) / Structurify (`2.0.43`) - `MeridianStructurifyCompat` (`fix.meridian.live_structure_placement`):** Adds an optional runtime bridge to Structurify (isolated in a nested `Bridge` class so it loads safely when Structurify is absent).
- **Meridian (`1.0.4`) - `MeridianLivePlacementFallbackMixin` (`fix.meridian.live_structure_placement`):** Wraps both `StructurePlacement.isStructureChunk` call sites (the `(0, 0)` probe and runtime lookup) with `StructurePlacementResolver.setUseOriginalPlacementChunksOnly(true)` (restored in `finally`). Fixes Structurify's `placement_attempts > 1` expansion flooding every chunk in a spread region with distant structures (such as `nova_structures:shrine_tower`).
- **Meridian (`1.0.4`) - `MeridianStructureFilterMixin` (`fix.meridian.live_structure_placement`, atomic group `meridian_live_structures`):** Injects at `HEAD` of `obf.abj.a` to enforce Structurify's `disableAllStructures`, per-structure `isDisabled()`, and `StructureDistanceFromWorldCenterCheck` rules before Meridian builds distant structure geometry. Pinned to exact version `1.0.4`.

### Build
- Added `compileOnly` dependency for `structurify-neoforge-2.0.43+mc1.21.1.jar`.

---

## `v1.0.25` - 2026-12-28

### Distant Terrain & Structure Accuracy
- **Meridian (`1.0.4`) - `MeridianLiveStructurePlacementMixin` (`fix.meridian.live_structure_placement`, atomic group `meridian_live_structures`):** Redirects the placement-type check inside `obf.asw` so `random_spread` structure sets use Meridian's live `StructurePlacement` delegate (`obf.abi`) instead of unpatched static math, allowing runtime placement Mixins (Structurify, Create: Structures Arise, Structure Essentials) to govern distant LOD structure placement. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianLivePlacementFallbackMixin` (`fix.meridian.live_structure_placement`, atomic group `meridian_live_structures`):** Suppresses fallback to unpatched static placement when a structure set is absent from an initialized `ChunkGeneratorStructureState`, and synchronizes/guards `StructurePlacement.isStructureChunk` calls on Meridian worker threads with once-per-class error logging. Pinned to exact version `1.0.4`.
- **Meridian (`1.0.4`) - `MeridianVirtualBlockBudgetMixin` (`fix.meridian.raise_virtual_block_budget`):** Raises Meridian's virtual structure block budget in `obf.abn.setBlock` from `524,288` to `2,097,152` blocks so large structures (such as `create_sky_village:highwind_village` and `betteroceanmonuments:ocean_monument`) render completely in distant terrain. Pinned to exact version `1.0.4`.

### Build & Config
- Added `compileOnly` dependency for `meridian-1.21.1-NeoForge-1.0.4.jar`.
- Added config toggles `fix.meridian.live_structure_placement` and `fix.meridian.raise_virtual_block_budget` (both default `true`).

---

## `v1.0.24` - 2026-12-28

### Gameplay & Enchanting Rules
- **Apothic Enchanting (`1.6.4`) - `ApothicEnchantingUniqueTrophyMixin` + `ApothicTrophyDeduplicator` (`fix.apothic_enchanting.unique_twilight_trophies`):** Limits each Twilight Forest boss trophy (`twilightforest:*_trophy` and `*_wall_trophy`) to at most one counted contribution per enchanting table inside `EnchantmentTableStats.gatherStats`, preventing players from stacking duplicate trophies for extra Eterna, Quanta, Arcana, or Clues. Ignores `twilightforest:trophy_pedestal`.

### Config
- Added config toggle `fix.apothic_enchanting.unique_twilight_trophies` (default `true`).

---

## `v1.0.23` - 2026-12-28

### Performance Patches & Leak Fixes (Dropped Items)
- **Loot Beams Refork (`3.4.7`) - `LootBeamsCacheSizeMixin` (`fix.lootbeams.optimize_item_rendering`):** Raises `LBItemEntityCache`'s Guava LRU `maximumSize` from `200` to `4096` entries, preventing continuous cache eviction and rarity recomputation when more than 200 distinct item stacks sit on the ground.
- **Loot Beams Refork (`3.4.7`) - `LootBeamsHookerFastPathMixin` + `LootBeamsFastPath` (`fix.lootbeams.optimize_item_rendering`, atomic group `lootbeams_item_perf`):** Skips `renderLootInformation` event and matrix allocation on every dropped item the player is not looking at (when not crouching) or when tooltips-only mode is active, and immediately marks failed `checkRenderable` items as `RenderState.REJECT` even while airborne or bouncing in bubble columns.
- **Apotheosis (`8.9.1`) - `ApotheosisAffixItemEffectMixin` (`fix.apotheosis.avoid_item_attachment_churn`):** Skips redundant `ItemEntity.setData(AFFIX_EFFECT_RENDER_STARTED, false)` writes in `AffixItemEffectRenderer.render` when the attachment is already absent or `false`, avoiding per-frame `AttachmentHolder` map allocations on non-affix and airborne dropped items.
- **Whitecap (`2.4.3`) - `WhitecapEntityBobFastPathMixin` + `WhitecapEntityBobCleaner` (`fix.whitecap.fast_entity_bob`):** Short-circuits `EntityBob.offsetOf` when no bobbing ramps are active and Whitecap is standing down or has zero loaded ocean tiles (preventing per-item work around inland water streams and bubble columns), and clears `EntityBob.INSTANCE.ramps` on dimension unload and logout.
- **Leaky (`3.8`) - `LeakyItemLeakCleaner` (`fix.leaky.clear_stale_item_refs`):** Clears stale `ItemUpdateMixin.closePlayer` references on `ServerLevel` `ItemEntity` instances when a player changes dimensions or logs out, and clears `ItemClusterManager` maps (`clusterSpatialStorage`, `clusterStorage`, `toRemove`) on `ServerLevel` unload so departed players and unloaded items are released immediately.

### Build & Config
- Added `compileOnly` dependency for `Loot Beams Refork-neoforge-1.21.1-3.4.7.jar`.
- Added config toggles `fix.lootbeams.optimize_item_rendering`, `fix.apotheosis.avoid_item_attachment_churn`, `fix.whitecap.fast_entity_bob`, and `fix.leaky.clear_stale_item_refs` (all default `true`).

---

## `v1.0.22` - 2026-12-28

### Bug & Crash Fixes
- **Cataclysm: Spellbooks (`1.1.15-1.21`) - `CataclysmSpellbooksEffectEventsMixin` (`fix.cataclysm_spellbooks.safe_effect_events`):** Fixed `ServerEvents.onEffectRemove` and `onEffectExpire` to check the specific effect being removed (`event.getEffect()`) or expired (`event.getEffectInstance().getEffect()`) instead of `hasEffect(...)`, read `FORGONE_RAGE` / `KINGS_WRATH` stacks before resetting them to `0`, and defer follow-up debuffs via `MinecraftServer.tell(new TickTask(...))`. Prevents `ConcurrentModificationException` crashes when drinking milk or when effects expire, and stops the infinite `cataclysm:curse_of_desert` re-application loop while `King's Wrath` is active.
- **Cataclysm: Spellbooks (`1.1.15-1.21`) - `PharaohsWrathSpellMixin`, `SandstormSpellMixin`, `ForgoneRageSpellMixin` (`fix.cataclysm_spellbooks.cap_spell_durations`):** Caps spell effect durations and spawned `Sandstorm_Entity` lifespans to 30 seconds (`600` ticks) instead of scaling uncapped with multiplied spell power attributes (which reached ~70 minutes on endgame builds). Also aligns `PharaohsWrathSpell.getUniqueInfo` and `ForgoneRageSpell.getUniqueInfo` tooltip durations with the actual `* 40` tick multiplier.
- **Create: Compat Core (`1.0.0`) - `CreateCompatCoreGlassShardMixin` (`fix.create_compat_core.fix_glass_shard_silk_touch`):** Fixes `GlassShardDropProcedure.onBlockBreak` to skip canceled break events and Creative mode, check `event.getState()` directly, roll `minecraft:blocks/glass_drop` with `LootContextParamSets.BLOCK` (supplying `ORIGIN`, `BLOCK_STATE`, `TOOL`, and `THIS_ENTITY`) so Silk Touch blocks shard drops, and spawn drops via `Block.popResource` instead of `setUnlimitedLifetime()`.
- **FTB Chunks / YAGM (`2101.1.21` / `0.3.3`) - `FtbChunksYagmGraveMixin` (`fix.ftbchunks.allow_own_yagm_grave`):** Overrides `ProtectionPolicy` to `ALLOW` inside `ClaimedChunkManagerImpl.shouldPreventInteraction` for `EDIT_BLOCK`, `INTERACT_BLOCK`, and `EDIT_AND_INTERACT_BLOCK` when targeting an active (non-decorative) YAGM grave that passes `GraveStoneBlockEntity.canBeAccessedBy(player)`. Keeps decorative graves and other players' protected graves locked.

### Build & Config
- Added `compileOnly` dependencies for `cataclysm_spellbooks-1.1.15-1.21.jar`, `irons_spellbooks-1.21.1-3.16.5.jar`, `aces_spell_utils-1.2.7.5-1.21.1.jar`, and `L_Ender's Cataclysm 1.21.1-3.33.jar`.
- Added config toggles `fix.cataclysm_spellbooks.safe_effect_events`, `fix.cataclysm_spellbooks.cap_spell_durations`, `fix.create_compat_core.fix_glass_shard_silk_touch`, and `fix.ftbchunks.allow_own_yagm_grave` (all default `true`).

---

## `v1.0.21` - 2026-12-27

### Performance Patches
- **Alex's Caves (`2.0.10`) - `AlexsCavesLockfreeSeedMixin` (`fix.alexscaves.lockfree_world_seed`):** Extended the lock-free `ACWorldSeedHolder` patch to also cover `setDimension(ResourceKey<Level>)`, removing its global `synchronized` monitor and skipping redundant volatile `currentDimension` writes and `ThreadLocal.set` updates when the dimension is unchanged (`allthemodium:the_other` `amHTcrMQFD -> 5IAu9fxam7`: `ACWorldSeedHolder.setDimension` `2,944 ms -> 0 ms`; combined `setSeed` + `setDimension` `12,928 ms -> 0 ms` vs `qGJdtvmZLK`).

---

## `v1.0.20` - 2026-12-27

### Performance Patches
- **Alex's Caves (`2.0.10`) - `AlexsCavesLockfreeSeedMixin` (`fix.alexscaves.lockfree_world_seed`):** Removes the global `synchronized` monitor on `ACWorldSeedHolder.setSeed(long)` and skips redundant volatile writes when `initialized && worldSeed == seed`. Eliminated lock contention and cache-line bouncing on every `WorldOptions.seed()` call across server, client, and worldgen threads (`allthemodium:the_other` `qGJdtvmZLK -> amHTcrMQFD`: `10,300 ms / 45.4%` active server -> `0 ms`; active server time `22,708 ms -> 11,844 ms`, `-47.8%`; MSPT mean `25.31 -> 16.20`, p95 `86.15 -> 48.08`).
- **Twilight Forest (`4.8.3345`) - `TwilightForestPotentialSpawnsMixin` + `TwilightForestSpawnCache` (`fix.twilightforest.cache_controlled_spawns`):** Per-level negative chunk cache (capped at 16,384 entries, cleared on `LevelEvent.Unload`) skipping `structureSpecialSpawns` `startsForStructure` checks in generated chunks verified to contain zero `ControlledSpawns` structure starts. Structure chunks continue running the original check dynamically so `isConquered()` boss-defeat and bounding-box rules stay exact. (`tf_forest` server MSPT `16.81 -> 14.16`, `-15.8%`; `tf_swamp` active server `13,700 ms -> 8,620 ms`, `-37.1%`.)
- **Sable (`2.0.6`) - `SableEmptyContainerMixin` (`fix.sable.fast_empty_container`) + `SableFastPath`:** Short-circuits `SubLevelContainer.getPlot(int, int)`, `getPlot(ChunkPos)`, and `queryIntersecting(BoundingBox3dc)` when `allSubLevels.isEmpty()`, avoiding plot-bounds math and filter-iterator allocations. Also moved `SableFastPath` `MethodHandle` fields into a lazy `static final` holder class so C2 inlines `invokeExact` without `invokeExact_MT` overhead.

### Build & Config
- Added config toggles `fix.alexscaves.lockfree_world_seed`, `fix.twilightforest.cache_controlled_spawns`, and `fix.sable.fast_empty_container` (all default `true`).

---

## `v1.0.19` - 2026-12-27

### Performance Patches
- **Alex's Caves (`2.0.10`) - `AlexsCavesMovingBlockCollisionMixin` + `AlexsCavesMovingBlockTracker` (`fix.alexscaves.fast_moving_block_collisions`):** Tracks active `AbstractMovingBlockEntity` counts per level and skips `MagnetUtil.getMovingBlockCollisions` entity scans when a level holds zero moving blocks.
- **Alex's Caves (`2.0.10`) - `AlexsCavesMagnetPoiCacheMixin` + `AlexsCavesPoiManagerMixin` + `AlexsCavesMagnetCache` (`fix.alexscaves.cache_magnet_pois`):** Caches 3x3 chunk `PoiManager.getInChunk` magnet checks with a 40-tick TTL and instant invalidation on matching magnet POI add/remove (atomic group `alexscaves_magnet_poi_cache`).
- **Sable (`2.0.6`) - `SableEmptyEntityGetterMixin` + `SableFastPath` (`fix.sable.fast_empty_entity_getter`):** Delegates `SubLevelInclusiveLevelEntityGetter.get` directly to the underlying vanilla getter when the level has zero active sublevels, skipping `getContaining`, `BoundingBox3d`, `Matrix4d`, and `getAllIntersecting` allocations.
- **Simply Swords (`1.70.2`) - `SimplySwordsIncapacitatedMixin` (`fix.simplyswords.fast_incapacitated_check`):** Removes the global `synchronized` monitor and `Stream` allocations from `IncapacitatingStatusEffectRegistry.isIncapacitated`, replacing them with a `volatile` `Set<ResourceLocation>` snapshot and an empty-effects fast-exit.
- **Simply Swords (`1.70.2`) - `SimplySwordsAwakeningFastPathMixin` (`fix.simplyswords.fast_awakening_empty_check`):** Early `false` return in `AwakeningApi.isAbilityUnlocked(ItemStack)` for empty stacks.

### Verified Multi-Dimension Results (vs `v1.0.18` Round 1)
- `tf_forest`: `39.3 -> 54.8` avg FPS (`+39.4%`, `461` vs `437` ents), `gt50ms` `54 -> 30` (`-44%`).
- `nether_wastes`: `47.2 -> 59.3` avg FPS (`+25.6%`, `261` vs `266` ents), 1% low `15.9 -> 22.9` (`+44%`), `gt50ms` `20 -> 6` (`-70%`).
- `nether_incendium`: `40.0 -> 49.3` avg FPS (`+23.3%`, `332` vs `195` ents), `gt50ms` `32 -> 12` (`-62.5%`).
- `tf_dark_forest`: `43.3 -> 48.9` avg FPS (`+12.9%`, `219` vs `220` ents), `gt50ms` `62 -> 41` (`-34%`).
- `otherside_echoing` / `otherside_deeplands`: `59.2 / 59.1` avg FPS, 1% low `+13% / +23%`, `gt50ms` `-38% / -56%`.
- End-of-sweep Overworld leak audit (`83zxVMBOmv`): `ClientLevel=1` (from `2`), `LocalPlayer=1` (from `2`), `LevelChunk=5` (from `1,441`).

---

## `v1.0.18` - 2026-12-26
Commit: `3ae0c91`

### Memory Leak Fixes
- **Mowzie's Mobs (`1.8.2`) - `BossMusicPlayer` & `ClientProxy` (`BossRendererLeakCleaner`):** Extended the boss cleanup routine to stop and clear `BossMusicPlayer.BOSS_MUSICS` / `currentMusic`, `BossMusicSound.boss`, `ClientProxy.referencedMob`, and `ClientProxy.sunblockSounds` on dimension unload, during the 60-tick post-unload sweep, and on logout. Previously, `BossMusic.stop()` never cleared `this.boss` and `BossMusicPlayer.tick()` skipped inactive tracks, pinning `EntityWroughtnaut` and its `ClientLevel` after multi-boss fights.
  - Verified live after fighting `ferrous_wroughtnaut`, `umvuthi`, and `frostmaw` together and hopping `overworld -> the_nether -> overworld`: `ClientLevel=1`, `LocalPlayer=1`, `LevelRenderer=1`, `ClientPacketListener=1`, `0` surviving Mowzie bosses, `LevelChunk=1,531`, `3,568.3 MB` accounted heap.

### Performance Patches
- **Twilight Forest (`4.8.3345`) - `TwilightForestRainCheckMixin` (`fix.twilightforest.fast_rain_check`):** Added a `WORLD_SURFACE` heightmap fast-exit and reused a single `MutableBlockPos` inside `BlockHooks.isRainingAt`, eliminating the vertical air scan and per-step `BlockPos` allocations (`16.7%` / `4,108 ms` of Twilight Forest Server thread -> `<0.2%`).
- **Whitecap (`2.4.3`) - `WhitecapDimensionMixin` (`fix.whitecap.skip_non_ocean_dims`):** Stands Whitecap down outside `minecraft:overworld` when `oceanOnly` is enabled and no manual wave test is active, skipping frame and tick work in non-ocean dimensions (Nether `1.8%` and Twilight Forest `4.2%` Render thread -> `<0.2%`).

### Build & Config
- Added `compileOnly` dependencies for `twilightforest-1.21.1-4.8.3345-universal.jar` and `whitecap-neoforge-1.21.1.jar`.
- Added config toggles `fix.twilightforest.fast_rain_check` and `fix.whitecap.skip_non_ocean_dims` (both default `true`).

---

## `v1.0.17` - 2026-12-26
Commit: `046a7a9`

### Crash Fixes
- **Unusual End (`2.3.1-neo`) - `UnusualEndQueueMixin` + `UnusualEndClientWorkQueue` (`fix.unusualend.safe_work_queue`):** Routes client-thread calls to `UnusualEnd.queueServerWork(...)` onto a dedicated client tick queue (cleared on dimension unload and logout). Fixes an integrated-server crash under C2ME strict `CheckedThreadLocalRandom` ownership checks when `EndstoneGolemEntityDiesProcedure` (and 58 other MCreator procedures) invoked `ClientLevel.playLocalSound` on the Server thread.

### Memory Leak Fixes
- **Cataclysm / Mowzie's Mobs / Bosses of Mass Destruction / Loot Beams Refork - `BossRendererLeakCleaner` (`fix.boss_renderers.clear_stale_entities`):** Clears stale entity references retained by singleton boss renderers and caches on dimension unload, during the 60-tick post-unload sweep, and on logout:
  - **Cataclysm (`3.33`):** `Wadjet_Model.tail` (`LionfishAPI` `DynamicChain.entity`).
  - **Mowzie's Mobs (`1.8.2`):** `ModelNaga.tail` (`DynamicChain.entity`), `RenderUmvuthi.entity`/`source`, `RenderGeomancyBase.entity`/`multiBufferSource`, and `GeckoItemlayer.entity`.
  - **Bosses of Mass Destruction (`1.3.3`):** `SimpleLivingGeoRenderer` delegates (`GauntletEnergyRenderer`, `GauntletOverlay`, `ObsidilithArmorRenderer`, `ObsidilithBoneLight`, `NoRedOnDeathOverlay`, `VoidBlossomBoneLight`).
  - **Loot Beams Refork (`3.4.7`):** Invalidates `LBItemEntityCache.cache` (strong `ItemStack` keys holding `entityRepresentation -> ItemEntity -> ClientLevel`).
- Verified in a 116-entity boss arena and mob sweep: `0` crashes, `0` surviving `Wadjet`, `Naga`, `Umvuthi`, `Gauntlet`, or `VoidBlossom` entities post-unload.

---

## `v1.0.16` - 2026-12-26
Commit: `7c3c31e`

### Memory Leak Fixes
- **Citadel (`2.7.6`) - `CitadelModelAnimatorMixin` + `CitadelAnimatorTracker` + `PeakFixesCitadelAnimator` (`fix.citadel.fix_animator_leak`):** Tracks each `ModelAnimator` in a `WeakHashMap`, clears retained `entity` and `correctAnimation` references on `LevelEvent.Unload`, during the 60-tick post-unload sweep, and on logout, and guards `setAnimation` against null `entity` (upstream `ModelAnimator.setAnimation` lacked a null check).
- Eliminated the final cross-dimension `ClientLevel` / `LocalPlayer` leak retained through singleton renderers (Alex's Mobs `RenderEmu`, Alex's Caves, Ice and Fire, and other Citadel mods): after 6 dimension hops plus death/respawn, `ClientLevel` dropped `2 -> 1`, `LocalPlayer` `2 -> 1`, and `LevelChunk` `3,010 -> 2,216` (`-26.4%`).

---

## `v1.0.15` - 2026-12-26
Commit: `10539e9`

### Performance Patches
- **Hollowmarch (`1.4.0`) - `HollowmarchObeliskHelper` + `HollowmarchTravelerObeliskMixin` + `HollowmarchLevitationObeliskMixin`:** Extracted shared non-loading (`getChunkNow`), build-height-guarded, chunk-section palette-pruned obelisk lookup logic and applied it to `TravelerObeliskLogic.isPlayerInRadius` (`2,404 ms / 14.19%` active -> `16 ms / 0.13%`, `-99.3%`) and `LevitationLogic.isPlayerInRadius` (`12 ms -> 4 ms / 0 ms`). Refactored `HollowmarchSeaObeliskMixin` onto the same helper.
- **Simply More (`1.3.0_alpha`) - `SimplyMoreItemUseMixin` (`fix.simplymore.fast_item_use_tick`):** Added an idle fast-path in `PlayerItemUseManager.tick` to skip per-tick `HashMap` and `Usage` allocations when no players are tracked or actively using an item (`184 ms / 116 ms self -> 76 ms / 12 ms self`, `-90%` self time).
- **Sophisticated Backpacks (`3.26.27`) - `SophisticatedBackpacksRenderInfoMixin` + `SophisticatedBackpacksRenderCache` (`fix.sophisticatedbackpacks.cache_render_info`):** Added a bounded 256-entry LRU cache (cleared on unload/logout) mapping immutable `RENDER_INFO_TAG` components to deserialized `BackpackRenderInfo` instances. Reduced `fromPhysicalStack` by `-92%` to `-95%` (`560 ms -> 44 ms`, `256 ms -> 12 ms`), `ItemOverrideList.resolve` by `-86%` to `-89%`, and `renderByItem` by `-44%` to `-47%`.
- **Spatial GUI (`1.9.1`) - `SpatialGuiCaptureFastPathMixin` (`fix.spatial_gui.fast_should_capture`):** Checks `hookedScreen == Minecraft.screen` before calling `SpatialGUIClient.shouldHookScreen(hookedScreen)` inside `shouldCapture()` (`140 ms / 120 ms -> 0 ms`, `-100%`).

### Memory Leak Fixes
- **Delayed Post-Unload Sweep (`ClientLeakCleanup` + `RemainingClientLeakCleaners.sweepStaleEmfRides`):** Added a multi-stage 60-tick post-unload sweep to catch late-retained references (reducing `EMF Compat` logout cleanup entries `3 -> 1` and dropping active server load by `-26.4%` in Overworld flight and `-25.7%` in mob stress tests).

---

## `v1.0.14` - 2026-12-26
Commit: `5bedbc8`

### Multi-Version Safety & Guard Layer (`com.eldodoron.peakfixes.guard`)
- **`ModVersionRange`:** Parses SemVer and Maven-style version ranges (`*`, `[v]`, `[min,max)`, `(,max)`, `(,max]`, `[min,)`) and normalizes Minecraft mod version formats (`3.2c`, `1.21.1-1.5.53.2551`, `2.0.2+1.21.1-neoforge`, `1.70.2-1.21.1`). Verified with 31 standalone assertion checks.
- **`AsmTargetVerifier`:** Pure-ASM bytecode verifier (zero JVM classloading) validating `@Shadow` fields/methods (including hierarchy), `@Overwrite` methods, injector targets, `INVOKE`/`NEW` references, `@ModifyConstant` constants, and reflective helper classes before applying any Mixin. Clears its temporary `ClassNode` cache in `PeakFixesMod` right after Mixin loading.
- **Atomic Multi-Mixin Groups (`PeakFixesMixinPlugin`):** Evaluates coupled Mixin groups (`sable_empty_physics` and `mc_zip_index`) together so partial application cannot happen if any member is disabled, missing, out of range, or fails verification.
- **Version-Gated Runtime Cleaners & Conditional Listeners:** `ClientLeakCleanup` gates Sophisticated Core cleanup to `(,1.5.51)` (auto-skips cleanly at `INFO` level on `1.5.53+`), gates Mixin-coupled cleanup hooks on `isConfigPatchApplied(...)`, and `PeakFixesMod` registers `SimplySwordsTracker` only when `HivemindSwarmManagerMixin` applied.
- Added concise startup summary log: `[PEAK Fixes] Initialized (applied=..., skipped_absent=..., skipped_version=..., skipped_signature=..., disabled=...).`

---

## `v1.0.13` - 2026-12-26
Commit: `999cb66`

### Boot-Speed Optimization Patches
- **Reliquary (`2.0.77`) - `ReliquaryPotionMapMixin` (`fix.reliquary.fast_potion_map`):** Replaced O(n^2) `PotionMap.loadPotionCombinations` / `loadUniquePotions` loops with O(1) hash-key deduplication and `seenIngredients` pre-checks before reflective `combineIngredients` calls. Preserves the exact `3,465` combinations, `1,235` unique essences, and `1,235` unique potions while cutting startup time from `5.93 s` (`11.7 GB` allocations) to `184-605 ms`.
- **Multiplayer Bosses (`1.0.0`) - `MultiplayerBossesConfigMixin` (`fix.multiplayerbosses.fix_config_validator`):** Fixed `ClientConfig.validateLootbagTints` to accept both inner 3-string entries and outer lists of 3-element entries, eliminating the `75x` startup config rewrite and `.bak` file loop.
- **Create: Gears n' Kinetics (`1.0m`) - `GearsRemapperMixin` (`fix.gnkinetics.fast_remapper`):** Replaced `remapItem` and `remapBlock` with allocation-free `@Overwrite` methods backed by a `volatile` empty fast-path and `IdentityHashMap` snapshots.
- **O(1) `ModifyBakingResult` Model Bake Lookups:** Replaced full 100k+ baked-model scans with direct `containsKey`-guarded lookups across five mods:
  - **Vanilla Backport (`1.1.7.10`) - `VanillaBackportEmissiveModelMixin` (`fix.vanillabackport.fast_emissive_model_bake`)**
  - **Alex's Mobs (`1.22.17`) - `AlexsMobsModelBakeMixin` (`fix.alexsmobs.fast_model_bake`)**
  - **Twilight Forest (`4.8.3345`) - `TwilightForestModelBakeMixin` (`fix.twilightforest.fast_model_bake`)**
  - **Mekanism (`10.7.19`) - `MekanismModelBakeMixin` (`fix.mekanism.fast_model_bake`)** - iterates `customModels` directly and cancels early when empty, removing the `models.replaceAll(...)` warning and scan.
  - **Alex's Caves (`2.0.10`) - `AlexsCavesModelBakeMixin` (`fix.alexscaves.fast_model_bake`)**

### Bug Fixes
- **`PeakFixesConfig` Persistence Fix:** Loads existing properties before inserting missing defaults so newly introduced toggles are always persisted into `config/peak_fixes-mixins.properties`.

---

## `v1.0.10` - 2026-12-26
Commit: `7ef9de6`

### Boot-Speed & Shader Compilation Patches
- **Minecraft (`1.21.1`) - `SharedZipFileAccessMixin` + `FilePackResourcesIndexMixin` + `ZipPackDirectoryIndex` (`fix.minecraft.index_zip_resource_packs`):** Builds a single immutable, lock-free directory tree index per open `SharedZipFileAccess` shared across base packs and all 1.21.1 pack overlays. Eliminates repeated `ZipFile.entries()` central-directory scans and `ZipFile` monitor contention (`45,778 ms` JFR wait), preserving `FilePackResources.prefix` and empty-path root enumeration.
  - Cut `PEAK-dev` cold boot from `201.94 s` -> `88.75-90.80 s` (`2.28x` faster), dynamic model loading `34.28 s -> 4.53 s` (`7.6x`), model baking `2.88 s -> 0.57 s` (`5.1x`), and `Punchy` reload `11.37 s -> 1.76 s` (`scanTime` `2,915 ms -> 157 ms`).
- **Veil (`4.3.2`) - `VeilVanillaShaderCompilerMixin` (`fix.veil.parallel_vanilla_shader_compile`):** Scales `VanillaShaderCompiler.reload()` to `max(orig, min(4, max(1, cores / 2)))` normal-priority worker threads (up from `max(1, cores / 6)` at `MIN_PRIORITY`), synchronizes task polling to prevent iterator races, and filters malformed `shaders/core/shaders/core/` shader source paths (reducing double-prefixed shader errors `104 -> 0`).

---

## `v1.0.9` - 2026-12-25
Commit: `06d51ed`

### Memory Leak Fixes
- **Distant Horizons (`3.5.0`) - `DhLodQuadTreeCloseMixin` + `DhClientLeakCleaner.clearClosedQuadTree`:** Clears `enabledSections`, `altEnabledSections`, `debugNodeList`, `beaconList`, and `tickNodeHolder` under their respective locks when `LodQuadTree.close()` runs, preventing pending `CompletableFuture` continuations from pinning closed `LodRenderSection`s and unloaded dimensions.
- **Sophisticated Core (`1.5.1`) - `RemainingClientLeakCleaners` (`fix.sophisticatedcore.fix_linker_diagnostics_leak`):** Clears `LinkerCraftingDiagnostics.lastRequestedMenu` and resets diagnostic state on dimension unload, player clone, and logout (fixed upstream in `1.21.1-1.5.51.2541`).
- **Sounds (`2.4.22`) - `RemainingClientLeakCleaners` (`fix.sounds.fix_static_slot_leak`):** Clears `MixinStatics.CURRENT_SLOT` and `DELETE_ITEM_SLOT` on dimension unload, player clone, and logout.

---

## `v1.0.8` - 2026-12-25
Commit: `57dc91b`

### Memory Leak Fixes
- **Distant Horizons (`3.5.0`) - `DhClientLeakCleaner` Unload Ordering Fix:** Calls `wrapper.tryUnloadFromWorld()` (with an `AbstractDhWorld.unloadLevel` safety net over `dhLevelByLevelWrapper` / `clientLevelWrapperSetByDhId`) before removing unloaded entries from `LEVEL_WRAPPER_REF_BY_CLIENT_LEVEL`, fixing the regression where unloaded wrappers remained pinned inside `DhClientServerWorld`.
- **Flywheel (`1.0.6`) - `RemainingClientLeakCleaners` (`fix.flywheel.fix_stale_level_leak`):** Invalidates unloaded `ClientLevel` keys in `LevelAttached` at `EventPriority.LOWEST` and schedules a one-shot next-tick sweep to catch post-unload re-insertions.
- **Immersive Engineering (`12.4.2`) - `RemainingClientLeakCleaners` (`fix.immersiveengineering.fix_client_wire_network_leak`):** Clears `GlobalWireNetwork.lastClientNet` and `lastClientWorld` on dimension unload and logout (bypassing IE's broken `LevelAccessor == WeakReference` check).
- **FancyMenu (`3.9.14`) - `RemainingClientLeakCleaners` (`fix.fancymenu.fix_widget_cache_leak`):** Clears stale `VanillaWidgetElement`, `vanillaWidgetElements`, `cachedScreenWidgetMetas`, and `cachedTabNavigationBar` references from inactive `ScreenCustomizationLayer` instances on dimension unload, player clone, and logout.
- **Event Ordering:** Moved `ClientLeakCleanup.onLevelUnload` to `EventPriority.LOWEST` so other mods complete teardown before cleanup runs. Reduced leaked `ClientLevel` / `LocalPlayer` instances after 11 dimension hops from `11 -> 3`.

---

## `v1.0.7` - 2026-12-25
Commit: `38cc14f`

### Compatibility & Performance Fixes
- **Northstar (`0.6.6`) - `NorthstarSpaceSuitArmMixin` + `NorthstarPunchyCompat` (`fix.northstar.skip_duplicate_punchy_arm`):** Skips Northstar's static duplicate space-suit first-person arm when Punchy is loaded with `renderArmorArmsFP` enabled (`424 ms` saved), fixing overlapping/twitching first-person hands while keeping Punchy's animated arm.

---

## `v1.0.6` - 2026-12-25
Commit: `4e1660b`

### Performance & Leak Fixes
- **Hollowmarch (`1.4.0`) - `HollowmarchSeaObeliskMixin` (`fix.hollowmarch.fast_sea_obelisk_check`):** Replaced the chunk-loading `SeaObeliskLogic.isPlayerInRadius` scan with a non-loading (`getChunkNow`), build-height-guarded, chunk-section palette-pruned check. Dropped Overworld Server thread usage from `33,600 ms` (`81.0%`) to `120 ms` (`0.08%`), raising TPS from `8.14 -> 19.86` and eliminating `14.5 s` freezes.
- **Spatial GUI (`1.9.1`) - `SpatialGuiEssentialCompatMixin` (`fix.spatial_gui.skip_absent_essential_stackwalk`):** Short-circuits `EssentialCompat.isEssentialCaller()` `StackWalker` traversal when Essential is not loaded (`1,216 ms -> 0.0 ms`).
- **Curios API (`9.6.1`) - `CuriosItemCacheKeyMixin` + `CuriosKeyCache` (`fix.curios.cache_item_lookup_keys`):** Caches default `ItemStack` instances and `Curios.itemCacheKey()` strings per `Item` inside `CurioInventoryCapability.findCurios(Item)` and `findFirstCurio(Item)` (`~904 ms -> 0.0 ms`).
- **Distant Horizons (`3.5.0`) - Expanded `DhClientLeakCleaner`:** Also purges unloaded `ClientLevel` entries from `LEVEL_WRAPPER_REF_BY_CLIENT_LEVEL`, `KeyedClientLevelManager_neoforge.keyedLevelsCache`, and `SharedApi.WORLD_CHUNK_UPDATE_MANAGER`.

---

## `v1.0.5` - 2026-12-25
Commit: `f04ca78`

### Render-Thread FPS Optimizations (`7,168 ms / 20.4% -> 132 ms / 0.22%`, `-98.2%`)
- **Remnant Bosses (`2.2.0`) - `AltarPlacementGuideRendererMixin` + `AltarGuideCache` (`fix.remnant_bosses.cache_altar_guide`):** Replaces the per-frame 49x13x49 `findNearestIncompleteAltar` block scan with a throttled (10-tick / 4-block move), chunk-section palette-pruned cache cleared on unload/logout (`2,972 ms -> 0.0 ms`).
- **Create: Sky (`0.1.2`) - `CreateSkySurfaceMapMixin` + `CreateSkyCache` (`fix.createsky.fast_surface_scan`):** Caches `BlockState` tag/motion checks in a `Reference2ByteOpenHashMap`, skips redundant unknown-chunk `glTexSubImage2D` uploads, and spaces background refreshes to 1 every 4 frames (`2,192 ms -> 80.0 ms`, `-98%`).
- **FancyMenu (`3.9.14`) - `FancyMenuSeamlessCaptureMixin` (`fix.fancymenu.throttle_seamless_capture`):** Raises the interval between synchronous `glGetTexImage` seamless world-loading screenshot captures from `1 s` to `15 s` (`1,040 ms -> 52.0 ms`, `-97%`).
- **Cosy Critters (`0.3.3`) - `CosyCrittersMothMixin` (`fix.cosycritters.fast_moth_check`):** Checks time-of-day and block light level at HEAD of `trySpawnMoth` before executing the noise biome lookup (`644 ms -> 0.0 ms`).
- **Visuality: Reforged (`3.0.0`) - `VisualityEmitterCacheMixin` + `VisualityCache` (`fix.visuality.cache_block_emitters`):** Caches resolved ambient particle emitters per `Block` instance to avoid linear tag scans inside `Block.animateTick` (`320 ms -> 0.0 ms`).

---

## `v1.0.4` - 2026-12-25
Commit: `1eaa02e`

### Memory Leak Fixes
- **Touch'n Motion (`1.0.4`) - `RemainingClientLeakCleaners` (`fix.touch_n_motion.fix_entity_states_leak`):** Calls `EntityStates.clearAll()` on dimension unload, player clone, and logout so entity state maps release old `LocalPlayer` instances.
- **Perception (`0.2.1`) - `RemainingClientLeakCleaners` (`fix.perception.fix_shake_leak`):** Purges stale `EntityShakeSource` entries from `ShakeManager.SHAKES` on dimension unload, player clone, and logout.
- **EMF Compat: Core (`2.4.0`) - `RemainingClientLeakCleaners` (`fix.emf_compat_core.fix_sublevel_height_leak`):** Removes `SubLevelHeight.RIDES` entries whose `level` matches the unloaded `ClientLevel`, breaking the `WeakHashMap` value-key cycle.

---

## `v1.0.3` - 2026-12-25
Commit: `76fe41e`

### Entity-Tick Optimizations
- **Hollowmarch (`1.4.0`) - `HollowmarchBlessingMixin` (`fix.hollowmarch.fast_blessing_check`):** Checks for an enchanted helmet before `BlessingOfTheTidesHandler` calls `isInWaterRainOrBubble()` on every loaded entity.
- **Twilight Forest (`4.8.3345`) - `TravellersGearEventsMixin` (`fix.twilightforest.skip_unarmored_travellers_gear`):** Skips Traveller's Gear per-tick modifier and data-attachment checks on unarmored non-player mobs (preserving 1 cleanup tick on unequip).
- **Caelus (`7.0.1`) - `CaelusEventsMixin` (`fix.caelus.skip_empty_chest_mobs`):** Skips `FALL_FLYING` attribute allocation and `canElytraFly` checks on non-player mobs with empty chest slots (preserving 1 cleanup tick on unequip).

---

## `v1.0.2` - 2026-12-25
Commit: `3412df2`

### Physics & Memory Leak Fixes
- **Sable (`2.0.6`) - `SubLevelPhysicsSystemMixin` + `Rapier*Mixin` + `SableBodyTracker` (`fix.sable.skip_empty_physics`):** Skips `tickPipelinePhysics` and `ForgeSablePostPhysicsTickEvent` dispatch in dimensions with zero sublevels, contraptions, pending collisions/wake-ups, ropes, and boxes. Dropped `ServerSubLevelContainer.tick` from `55.0%` -> `0.69%` active Server thread while waking cleanly when active contraptions enter a dimension (`6.3%` active under river Jenga test).
- **Distant Horizons (`3.5.0`) - `DhClientLevelWrapperUnloadMixin` + `DhClientLeakCleaner` (`fix.dh.fix_client_level_leak`):** Clears `blockColorCacheByBlockState` on wrapper unload and purges stale wrappers from `ClientApi` waiting queues on dimension unload/logout.
- **Punchy (`3.2c`) - `PunchyArmLooksMixin` + `PunchyArmLooksCleaner` (`fix.punchy.fix_arm_looks_leak`):** Nulls cached `player`, model, and render references on static `ArmLooks.DRAW` during `clear()`, level unload, player clone, and logout.
- **Mowzie's Mobs (`1.8.2`) - `MowzieModelAnimatorMixin` + `MowzieAnimatorTracker` (`fix.mowziesmobs.fix_animator_leak`):** Clears retained `MMModelAnimator.entity` references held on singleton entity renderers when their `ClientLevel` unloads or on logout.
- Combined leak-fix result: `AllTheLeaks` leaked `LevelChunk` dropped `7,343 -> 1` (`-99.99%`), total `LevelChunk` `13,495 -> 3,044` (`-77.4%`), accounted heap `4,430.9 MB -> 3,878.2 MB`.

---

## `v1.0.1` - 2026-12-25
Commit: `27aa303`

### Performance Patches
- **Distant Horizons (`3.5.0`) - `DhQueueSpinThrottleMixin` (`fix.dh.throttle_queue_spin`):** Parks `DH-Chunk Update Queue` for `2 ms` via `LockSupport.parkNanos` only when `preUpdateQueue` is empty and `updateQueue` cannot dispatch due to debounce or executor backpressure. Dropped queue thread CPU from `99.8%` (`24.6 s` active) -> `1.0%` (`104 ms`).
- **Punchy (`3.2c`) - `PunchyResourceCacheMixin` + `CachingPunchyResourceManager` (`fix.punchy.cache_resource_scans`):** Wraps `ResourceManager` during `onResourceReloadBase` to cache repeated directory stack listings and log per-path scan timings (`194 / 211` cache hits / `92%`, cutting reload time from `44.2 s -> 5.98 s`).

---

## `v1.0.0` - 2026-12-25
Commit: `fc738ef`

### Initial Release
- **Shine (`2.0.2`) - `ShineResourceDefaultsMixin` (`fix.shine.lock_free_version`):** Replaces the synchronized monitor in `version()` with a `volatile` read, eliminating lock contention across Sodium chunk-meshing workers and Render-thread particles (`12.4 s -> 0 ms`).
- **Shine (`2.0.2`) - `BloomSelectionMixin` (`fix.shine.skip_when_bloom_disabled`):** Early `0.0` return when `BloomConfig.get().enabled` is `false` (`7.5 s -> 8 ms`). Combined Shine fixes reduced Sodium chunk meshing from `22.2 s -> 356 ms` (`62x` faster).
- **Distant Horizons (`3.5.0`) - `DhChunkPosHashMixin` (`fix.dh.fast_chunk_pos_hash`):** Replaces `Objects.hash(x, z)` in `DhChunkPos.hashCode()` with allocation-free `31 * (31 + x) + z` (`14.6 s -> 0 ms`).
- **Distant Horizons (`3.5.0`) - `DhPriorityTaskPickerQueueMixin` + `SizingConcurrentLinkedQueue` (`fix.dh.o1_priority_queue_size`):** Replaces `ConcurrentLinkedQueue` inside `PriorityTaskPicker$Executor` with an O(1) size-tracking variant (`14.6 s -> 64 ms`).
- **Punchy (`3.2c`) - `PunchyClientMixin` (`fix.punchy.boot_dedup`):** Suppresses redundant early retry and delayed settle reload passes triggered from the client tick handler and logs `onResourceReloadBase` elapsed time.
- **Simply Swords (`1.70.2`) - `HivemindSwarmManagerMixin` + `SimplySwordsTracker` (`fix.simplyswords.fast_hivemind_check`):** Tracks active `SimplySwordsBeeEntity` counts per level via NeoForge events and skips full-entity iteration in `hasActive(ServerLevel)` when zero bees are loaded (`1.46 s -> 0 ms`).
