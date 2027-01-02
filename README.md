# PEAK Fixes

Targeted, version-aware performance and stability patches for the PEAK modpack (Minecraft `1.21.1`, NeoForge `21.1.265`).

See [CHANGELOG.md](CHANGELOG.md) for the full version history (`v1.0.0` through `v1.0.46`).

## Included Fixes

| Mod | Mixin | Effect |
|---|---|---|
| **JEI** (`19.76.1.484`) | `JeiAbstractCookingCompatMixin` | Client mixin restoring the legacy `AbstractCookingCategory.addExperience(IRecipeExtrasBuilder, RecipeHolder)` and `addCookTime(IRecipeExtrasBuilder, RecipeHolder)` overloads removed in JEI 19.76, fixing `NoSuchMethodError` crashes in addons such as Avaritia's Delight `1.6.3`. |
| **Relics** (`0.10.7.8`) | `RelicsFluidCollisionMixin` + `RelicsFluidCollisionFastPath` | Common priority-1500 patch rewriting `EntityMixin.fluidCollision` to eliminate `int[12][3]`/`BlockPos` allocations and read fluids via non-blocking `ChunkSource.getChunkNow`, eliminating synchronous `MainThreadExecutor.managedBlock` server-thread stalls while preserving `FluidCollisionEvent`. |
| **LionfishAPI** (`3.1`) | `LionfishFluidCollisionMixin` + `LionfishFluidCollisionFastPath` | Common priority-1500 patch rewriting `EntityMixin.fluidCollision` to check only the 6 unique integer offsets and read fluids via non-blocking `ChunkSource.getChunkNow` (zero `BlockPos`/array allocations), eliminating synchronous `MainThreadExecutor.managedBlock` server-thread stalls while preserving `StandOnFluidEvent`. |
| **Punchy** (`3.2c`) | `PunchyArmCaptureSkipRenderMixin` | Client mixin skipping redundant `ModelPart.render` calls inside `PunchyArmRenderer.renderArmBase` when the consumer is `NoVertices.INSTANCE` during `ArmCapture` pose recording, avoiding wasted EMF model traversal. |
| **Punchy** (`3.2c`) | `PunchyConfigBlacklistCacheMixin` + `PunchyApiRegistryCacheMixin` + `PunchyBlacklistCache` | Client mixin group caching `PunchyConfig.findBlacklistMatch` by `Item` (bypassed when TACZ is loaded, invalidated on load/save) and caching `ApiRegistry.handLeftToMinecraft` per client tick and hand using primitive keys only. |
| **HealthBars** (`21.1.1`) | `HealthBarsLevelTextBatchMixin` | Client mixin skipping per-string `CustomGuiGraphics.flush()` inside both `drawString` overloads so in-level mob health bar labels batch across entities instead of flushing `BatchableBufferSource.endBatch()` per label. |
| **Simply More** (`1.3.0_alpha`) | `SimplyMoreStatusEffectCacheMixin` | Common mixin caching Architectury `Holder<MobEffect>` lookups in `StatusEffectRegistry.getReference()` to eliminate repeated registry lookups during `Mob.getTarget()` checks. |
| **Shine** (`2.0.2`) | `ShineUniformCacheReloadMixin` + `ShineUniformCacheCleaner` | Client mixin clearing `ColoredLightRenderer`'s `UNIFORM_LOCATIONS` map and cached program/upload state at the tail of `GameRenderer.reloadShaders`, preventing post-reload `GL_INVALID_OPERATION` errors on reused program IDs. |
| **Placebo** (`9.9.4`) | `PlaceboMixRegistryThreadSafetyMixin` | Common mixin replacing plain `ArrayList` backing in `MixRegistry.makeMutable` with `CopyOnWriteArrayList`, preventing `ConcurrentModificationException` during concurrent `update_recipes` packet encoding and `brewing_mixes` sync. |
| **Meridian** (`1.0.6`) | `MeridianImposterCarvingMaskMixin` | Common mixin returning `null` for `ImposterProtoChunk.getCarvingMask` inside `obf.aic.a(ChunkAccess)`, preventing `UnsupportedOperationException` chunk-upgrade crashes with fixed features enabled. Pinned to exact `1.0.6`. |
| **Meridian** (`1.0.6`) | `MeridianMapExportGuardMixin` | Common mixin guarding `obf.aqi.a(Map, Map)` against `UnsupportedOperationException` from `ItemMesherMap.entrySet()`, allowing multiplayer worldgen sync export to finish. Pinned to exact `1.0.6`. |
| **Meridian** (`1.0.4`) | `MeridianAquiferVoidGuardMixin` | Common mixin clamping `Integer.MAX_VALUE + margin + 1` overflow in `obf.arh.b(int, int)` (against `min(dimMinY, seaLevel)`) and clamping `minY` in `obf.arh.a(...)` to true dimension `minY` (`aiq.c()`), preventing infinite loops in void dimensions with aquifers enabled (such as The End with The Beyond). Pinned to exact `1.0.4` (fixed upstream in `1.0.6`). |
| **Meridian** (`1.0.6`) | `MeridianAsyncLoginSyncMixin` | Common mixin moving Meridian's first multiplayer dimension-sampler preparation (`obf.adp`) off the server thread onto `Util.backgroundExecutor()`, preventing multi-second login freezes when a player joins LAN/Essential hosts. Pinned to exact `1.0.6`. |
| **Minecraft** (`1.21.1`) | `MapItemBiomePreviewMixin` | Samples explorer-map biome previews directly from `BiomeSource.getNoiseBiome` instead of calling `ServerLevel.getBiome`, avoiding synchronous chunk loads across up to 1,024 distant chunks on the server thread. |
| **Iron's Spellbooks** (`3.16.5`) | `IronsSpellbooksClientMagicDataMixin` | Reuses `ClientMagicData.emptySyncedData` for non-player, non-`IMagicEntity` living entities instead of allocating a fresh `SyncedSpellData` every render frame. |
| **GnKinetics** (`1.0m`) | `GnKineticsVisualCompat` | Registers GnKinetics' existing `CustomCogWheelVisual` with Flywheel (`skipVanillaRender` for non-hollow cogs; hollow cogs fall back cleanly to vanilla `CustomCogWheelRenderer`), eliminating immediate-mode `CustomCogWheelRenderer.renderSafe` (`3,088 ms` / `10.7%` Render thread -> `0 ms`). |
| **Apokinetics** (`1.0.12`) | `ApokineticsGemRuntimeMixin` + `ApokineticsGemEffectsMixin` + `ApokineticsFastSocketHelper` | Short-circuits `adjustKineticSpeed`, `bonus`, and `levelValue` via `getExistingDataOrNull` when a Create machine (or linked crushing wheel pair/belt controller) has no socketed gems. |
| **Additional Attributes** (`1.2.3`) | `AdditionalAttributesISEventsMixin` | Skips premature `MappedRegistry.freeze()` calls during Iron's Spellbooks `RegisterEvent` passes so `BuiltInRegistries.ATTRIBUTE` freezes once in `GameData.freezeData()` after `CommonHooks.modifyAttributes()`, removing `1,224` false `Entity <id> has no attributes` startup errors. |
| **Veil** (`4.3.2`) | `VeilShaderFeatureMixin` | Injects `#extension GL_ARB_shader_image_load_store : enable` before `#extension GL_ARB_shader_storage_buffer_object : require` in `ShaderFeature.modifyShader`, fixing `readonly`/`writeonly` reserved-word compile errors in `veil:light/indirect_sphere` on OpenGL 3.3/4.0/4.1 core contexts. |
| **TerraBlender** (`4.1.0.8`) | `TerraBlenderLockfreeAreaMixin` + `TerraBlenderThreadLocalAreaContextMixin` + `TerraBlenderLocalAreaCache` | Replaces `Area.get`'s shared `StampedLock` cache with a lock-free thread-local direct-mapped cache and isolates `AreaContext`'s `rval` PRNG state per thread, eliminating cross-thread contention and PRNG races during worldgen. |
| **Biolith** (`3.0.14`) | `BiolithRTreeLastLeafMixin` + `BiolithFastTerraBlenderCompatMixin` + `BiolithFastVanillaCompatMixin` + `BiolithFastSearchHelper` | Routes `TerraBlenderCompatNeoForge` and `VanillaCompat` biome lookups through vanilla's allocation-free `Climate.RTree.search` whenever sub-biome border blending (`penultimate`) is unused. |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesFastStructureGuardMixin` + `AlexsCavesFastGetBiomesWithinMixin` + `AlexsCavesStructureCheck` | Pre-checks Alex's Caves' `ACBiomeRarity.getACBiomeForPosition` Voronoi grid before `ac_findGenerationPoint` hooks on `RuinedPortalStructure`, `MineshaftStructure`, `ShipwreckStructure`, and `JigsawStructure` call 3D `BiomeSource.getBiomesWithin`, eliminating multi-second `structure_starts` stalls away from Alex's Caves biomes. |
| **Shine** (`2.0.2`) | `ShineResourceDefaultsMixin` | Replaces the synchronized monitor in `version()` with a `volatile` read, eliminating lock contention across Sodium chunk-meshing workers and the Render thread particle loop. |
| **Shine** (`2.0.2`) | `BloomSelectionMixin` + `BloomConfigMixin` + `ShineBloomState` | Short-circuits bloom strength lookups to `0.0` via a `volatile` state cache when bloom is disabled, and triggers `LevelRenderer.allChanged()` when toggled back on. |
| **Distant Horizons** (`3.5.0`) | `DhChunkPosHashMixin` | Replaces `Objects.hash(x, z)` in `DhChunkPos.hashCode()` with allocation-free `31 * (31 + x) + z`. |
| **Distant Horizons** (`3.5.0`) | `DhPriorityTaskPickerQueueMixin` | Replaces `ConcurrentLinkedQueue` inside `PriorityTaskPicker$Executor` with `SizingConcurrentLinkedQueue` for O(1) `size()`. |
| **Distant Horizons** (`3.5.0`) | `DhQueueSpinThrottleMixin` | Parks `DH-Chunk Update Queue` for 2 ms when `preUpdateQueue` is empty and `updateQueue` cannot dispatch due to debounce or executor backpressure, eliminating 100%-core busy-wait spinning. |
| **Distant Horizons** (`3.5.0`) | `DhClientLevelWrapperUnloadMixin` + `DhLodQuadTreeCloseMixin` + `DhClientLeakCleaner` | Calls `ClientLevelWrapper_neoforge.tryUnloadFromWorld()` (plus `AbstractDhWorld.unloadLevel` safety net) before removing the wrapper ref, clears `blockColorCacheByBlockState`, clears retained `LodQuadTree` section/tick-holder lists on close, and purges stale entries from `ClientApi`, `KeyedClientLevelManager_neoforge`, and `SharedApi.WORLD_CHUNK_UPDATE_MANAGER`. |
| **Punchy** (`3.2c`) | `PunchyClientMixin` | Suppresses redundant early retry and delayed settle reload passes triggered from the client tick handler, and logs elapsed time of the single legitimate `onResourceReloadBase` call. |
| **Punchy** (`3.2c`) | `PunchyResourceCacheMixin` | Wraps `ResourceManager` during `onResourceReloadBase` with `CachingPunchyResourceManager` to cache repeated directory stack listings and log per-path scan timings. |
| **Punchy** (`3.2c`) | `PunchyArmLooksMixin` + `PunchyArmLooksCleaner` | Nulls cached `player`, model, and render references on static `ArmLooks.DRAW` during `clear()`, level unload, player clone, and logout. |
| **Simply Swords** (`1.70.2`) | `HivemindSwarmManagerMixin` | Tracks active `SimplySwordsBeeEntity` counts per level via NeoForge events and skips full-entity iteration in `hasActive(ServerLevel)` when zero bees are loaded. |
| **Sable** (`2.0.6`) | `SubLevelPhysicsSystemMixin` + `Rapier*Mixin` | Skips `tickPipelinePhysics` and `ForgeSablePostPhysicsTickEvent` dispatch in dimensions with zero sublevels, contraptions, pending collisions/wake-ups, ropes, and boxes. |
| **Mowzie's Mobs** (`1.8.2`) | `MowzieModelAnimatorMixin` + `MowzieAnimatorTracker` | Clears retained `MMModelAnimator.entity` references held on singleton entity renderers when their `ClientLevel` unloads or on logout. |
| **Citadel** (`2.7.6`) | `CitadelModelAnimatorMixin` + `CitadelAnimatorTracker` | Clears retained `ModelAnimator.entity` references held on singleton entity renderers (Alex's Mobs, Alex's Caves, Ice and Fire, and other Citadel mods) on dimension unload, 60-tick post-unload sweep, and logout, and guards `setAnimation` against null `entity`. |
| **Unusual End** (`2.3.1-neo`) | `UnusualEndQueueMixin` + `UnusualEndClientWorkQueue` | Routes client-thread calls to `UnusualEnd.queueServerWork` onto a dedicated client tick queue (cleared on unload/logout), fixing the singleplayer server crash under C2ME strict random access when `EndstoneGolemEntityDiesProcedure` (and 58 other procedures) invokes `ClientLevel.playLocalSound` on the server thread. |
| **Cataclysm / Mowzie's / BoMD / Loot Beams** | `BossRendererLeakCleaner` | Clears stale entity references held by singleton boss renderers (`Wadjet_Model.tail`, `ModelNaga.tail`, `RenderUmvuthi`, `RenderGeomancyBase`, `GeckoItemlayer`, `GauntletEnergyRenderer`, `GauntletOverlay`, `ObsidilithArmorRenderer`, `ObsidilithBoneLight`, `NoRedOnDeathOverlay`, `VoidBlossomBoneLight`), Mowzie's `BossMusicPlayer` (`BOSS_MUSICS`/`currentMusic`) and `ClientProxy` (`referencedMob`/`sunblockSounds`), and invalidates `LBItemEntityCache` on dimension unload, 60-tick post-unload sweep, and logout. |
| **Hollowmarch** (`1.4.0`) | `HollowmarchBlessingMixin` | Checks for an enchanted helmet before `BlessingOfTheTidesHandler` calls `isInWaterRainOrBubble()` on every loaded entity. |
| **Twilight Forest** (`4.8.3345`) | `TravellersGearEventsMixin` | Skips Traveller's Gear per-tick modifier and data-attachment checks on unarmored non-player mobs (with a single cleanup tick on unequip). |
| **Caelus** (`7.0.1`) | `CaelusEventsMixin` | Skips `FALL_FLYING` attribute allocation and `canElytraFly` checks on non-player mobs with empty chest slots (with a single cleanup tick on unequip). |
| **Touch'n Motion** (`1.0.4`) | `RemainingClientLeakCleaners` | Calls `EntityStates.clearAll()` on dimension unload, player clone, and logout so entity state maps release old `LocalPlayer` instances. |
| **Perception** (`0.2.1`) | `RemainingClientLeakCleaners` | Purges `EntityShakeSource` entries from `ShakeManager.SHAKES` on dimension unload, player clone, and logout. |
| **EMF Compat: Core** (`2.4.0`) | `RemainingClientLeakCleaners` | Removes `SubLevelHeight.RIDES` entries whose `level` matches the unloaded `ClientLevel`, breaking the `WeakHashMap` value-key cycle. |
| **Remnant Bosses** (`2.2.0`) | `AltarPlacementGuideRendererMixin` + `AltarGuideCache` | Replaces the per-frame 49x13x49 `findNearestIncompleteAltar` block scan with a throttled (10-tick / 4-block move), chunk-section palette-pruned cache cleared on level unload/logout. |
| **Create: Sky** (`0.1.2`) | `CreateSkySurfaceMapMixin` + `CreateSkyCache` | Caches `BlockState` tag/motion checks in a `Reference2ByteOpenHashMap`, skips redundant unknown-chunk `glTexSubImage2D` uploads, and spaces background refreshes to 1 every 4 frames. |
| **FancyMenu** (`3.9.14`) | `FancyMenuSeamlessCaptureMixin` | Increases the interval between synchronous `glGetTexImage` seamless world loading screenshot captures from 1 s to 15 s. |
| **Cosy Critters** (`0.3.3`) | `CosyCrittersMothMixin` | Checks time-of-day and block light level at HEAD of `trySpawnMoth` before performing the noise biome lookup. |
| **Visuality: Reforged** (`3.0.0`) | `VisualityEmitterCacheMixin` + `VisualityCache` | Caches resolved ambient particle emitters per `Block` instance to avoid linear tag scans inside `Block.animateTick`. |
| **Hollowmarch** (`1.4.0`) | `HollowmarchSeaObeliskMixin` | Replaces the chunk-loading `SeaObeliskLogic.isPlayerInRadius` scan with a non-loading, build-height-guarded, chunk-section palette-pruned check. |
| **Spatial GUI** (`1.9.1`) | `SpatialGuiEssentialCompatMixin` | Short-circuits `EssentialCompat.isEssentialCaller()` `StackWalker` traversal when Essential is not installed. |
| **Curios API** (`9.6.1`) | `CuriosItemCacheKeyMixin` + `CuriosKeyCache` | Caches default `ItemStack` instances and `Curios.itemCacheKey()` strings per `Item` inside `CurioInventoryCapability.findCurios(Item)` and `findFirstCurio(Item)`. |
| **Northstar** (`0.6.6`) | `NorthstarSpaceSuitArmMixin` + `NorthstarPunchyCompat` | Skips Northstar's static duplicate space-suit first-person arm when Punchy is loaded with `renderArmorArmsFP` enabled, keeping Punchy's animated arm. |
| **Flywheel** (`1.0.6`) | `RemainingClientLeakCleaners` | Invalidates unloaded `ClientLevel` keys in `LevelAttached` at `EventPriority.LOWEST` and runs a one-shot next-tick sweep to catch post-unload re-insertions. |
| **Immersive Engineering** (`12.4.2`) | `RemainingClientLeakCleaners` | Clears `GlobalWireNetwork.lastClientNet` and `lastClientWorld` on dimension unload and logout (fixing IE's broken `LevelAccessor == WeakReference` check). |
| **FancyMenu** (`3.9.14`) | `RemainingClientLeakCleaners` | Clears stale `VanillaWidgetElement`, `vanillaWidgetElements`, `cachedScreenWidgetMetas`, and `cachedTabNavigationBar` references from inactive `ScreenCustomizationLayer` instances on dimension unload, player clone, and logout. |
| **Sophisticated Core** (`1.5.1`) | `RemainingClientLeakCleaners` | Nulls `LinkerCraftingDiagnostics.lastRequestedMenu` and resets diagnostic state on dimension unload, player clone, and logout (fixed upstream in `1.21.1-1.5.51.2541`; auto-skips cleanly once updated). |
| **Sounds** (`2.4.22`) | `RemainingClientLeakCleaners` | Nulls `MixinStatics.CURRENT_SLOT` and `DELETE_ITEM_SLOT` on dimension unload, player clone, and logout. |
| **Minecraft** (`1.21.1`) | `SharedZipFileAccessMixin` + `FilePackResourcesIndexMixin` + `ZipPackDirectoryIndex` | Builds one immutable, lock-free directory tree index per open `SharedZipFileAccess` (shared across base packs and all overlays) to serve `getResource`, `getNamespaces`, and `listResources` without repeated `ZipFile.entries()` central-directory scans or monitor contention. Preserves `FilePackResources.prefix` for 1.21.1 pack overlays and empty-path root enumeration. |
| **Veil** (`4.3.2`) | `VeilVanillaShaderCompilerMixin` | Parallelizes `VanillaShaderCompiler.reload()` to `max(orig, min(4, max(1, cores / 2)))` normal-priority worker threads (up from `max(1, cores / 6)` at `MIN_PRIORITY`), synchronizes task polling to avoid iterator races, and filters malformed double-prefixed `shaders/core/shaders/core/` shader source paths. |
| **Reliquary** (`2.0.77`) | `ReliquaryPotionMapMixin` | Replaces O(n^2) `PotionMap.loadPotionCombinations` / `loadUniquePotions` loops with O(1) hash-key deduplication and pre-checks `seenIngredients` before reflective `combineIngredients` calls (keeps exact 3,465 combinations, 1,235 unique essences, 1,235 unique potions). |
| **Multiplayer Bosses** (`1.0.0`) | `MultiplayerBossesConfigMixin` | Updates `ClientConfig.validateLootbagTints` to accept both inner 3-string entries and outer lists of 3-element entries, stopping the repeated startup config rewrite and `.bak` loop. |
| **Create: Gears n' Kinetics** (`1.0m`) | `GearsRemapperMixin` | Replaces `remapItem`/`remapBlock` with allocation-free `@Overwrite` methods backed by a `volatile` empty fast-path and `IdentityHashMap` snapshots built after `buildItemRemap`/`buildBlockRemap`. |
| **Vanilla Backport** (`1.1.7.10`) | `VanillaBackportEmissiveModelMixin` | Replaces full baked-model iteration with O(1) `containsKey`-guarded direct lookups for `EMISSIVE_BLOCKS` during `ModifyBakingResult`. |
| **Alex's Mobs** (`1.22.17`) | `AlexsMobsModelBakeMixin` | Replaces full baked-model string matching with O(1) `containsKey`-guarded direct lookups for `alexsmobs:ghostly_pickaxe`. |
| **Twilight Forest** (`4.8.3345`) | `TwilightForestModelBakeMixin` | Redirects `Set.stream()` inside `bakeCustomModels` to iterate registered leaves/bush/oreberry blocks and items with `containsKey` checks instead of scanning all 100k+ baked models. |
| **Mekanism** (`10.7.19`) | `MekanismModelBakeMixin` | Iterates `customModels` directly (and cancels early when empty) instead of calling `models.replaceAll(...)` across every baked model. |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesModelBakeMixin` | Replaces the `models.keySet()` stream scan in `bakeModels` with `containsKey`-guarded `BuiltInRegistries` lookups matching `FULLBRIGHTS` prefixes. |
| **Hollowmarch** (`1.4.0`) | `HollowmarchTravelerObeliskMixin` | Replaces `TravelerObeliskLogic.isPlayerInRadius`'s chunk-loading scan with the shared non-loading, palette-pruned `HollowmarchObeliskHelper` check. |
| **Hollowmarch** (`1.4.0`) | `HollowmarchLevitationObeliskMixin` | Replaces `LevitationLogic.isPlayerInRadius`'s chunk-loading scan with the shared non-loading, palette-pruned `HollowmarchObeliskHelper` check. |
| **Simply More** (`1.3.0_alpha`) | `SimplyMoreItemUseMixin` | Skips per-tick `HashMap` and `Usage` allocations in `PlayerItemUseManager.tick` when no players are tracked or actively using an item. |
| **Sophisticated Backpacks** (`3.26.27`) | `SophisticatedBackpacksRenderInfoMixin` + `SophisticatedBackpacksRenderCache` | Bounded LRU cache (256 entries, cleared on unload/logout) mapping immutable `RENDER_INFO_TAG` components to deserialized `BackpackRenderInfo` instances. |
| **Spatial GUI** (`1.9.1`) | `SpatialGuiCaptureFastPathMixin` | Checks `hookedScreen == Minecraft.screen` before calling `SpatialGUIClient.shouldHookScreen(hookedScreen)` in `shouldCapture()`. |
| **Twilight Forest** (`4.8.3345`) | `TwilightForestRainCheckMixin` | Adds a `WORLD_SURFACE` heightmap fast-exit and reuses a single `MutableBlockPos` inside `BlockHooks.isRainingAt`, removing the vertical air scan and per-step `BlockPos` allocations. |
| **Whitecap** (`2.4.3`) | `WhitecapDimensionMixin` | Stands Whitecap down outside the Overworld when `oceanOnly` is enabled (and no manual wave test is running), skipping frame and tick work in the Nether, Twilight Forest, and other non-ocean dimensions. |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesMovingBlockCollisionMixin` + `AlexsCavesMovingBlockTracker` | Tracks active `AbstractMovingBlockEntity` counts per level and skips `MagnetUtil.getMovingBlockCollisions` entity scans when none exist. |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesMagnetPoiCacheMixin` + `AlexsCavesPoiManagerMixin` + `AlexsCavesMagnetCache` | Caches 3x3 chunk `PoiManager.getInChunk` magnet checks (40-tick TTL, instant invalidation on matching magnet POI add/remove). |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesLockfreeSeedMixin` | Keeps lock-free fast paths when `worldSeed` and `currentDimension` are unchanged and synchronizes slow-path mutations with `ACWorldSeedHolder.reset()`. |
| **Alex's Caves** (`2.0.10`) | `AlexsCavesBiomeHolderGuard` | Reflection-based server lifecycle guard that resets `ACBiomeMapHolder` and `ACWorldSeedHolder` on `ServerStoppedEvent` (`LOWEST`) and refreshes both from the new server's `RegistryAccess` and seed on `ServerAboutToStartEvent` (`HIGHEST`), preventing stale biome holder ID `-1` disconnects after switching singleplayer worlds. |
| **Sable** (`2.0.6`) | `SableEmptyEntityGetterMixin` + `SableFastPath` | Delegates `SubLevelInclusiveLevelEntityGetter.get` directly to the vanilla getter when a level has zero active sublevels (uses constant-folded `static final` `MethodHandle`s). |
| **Sable** (`2.0.6`) | `SableEmptyContainerMixin` | Short-circuits `SubLevelContainer.getPlot` and `queryIntersecting` when `allSubLevels.isEmpty()`. |
| **Simply Swords** (`1.70.2`) | `SimplySwordsIncapacitatedMixin` | Replaces the synchronized monitor and `Stream` scan in `IncapacitatingStatusEffectRegistry.isIncapacitated` with a `volatile` snapshot set and empty-effects fast-exit. |
| **Simply Swords** (`1.70.2`) | `SimplySwordsAwakeningFastPathMixin` | Returns `false` immediately from `AwakeningApi.isAbilityUnlocked(ItemStack)` on empty stacks. |
| **Twilight Forest** (`4.8.3345`) | `TwilightForestPotentialSpawnsMixin` + `TwilightForestSpawnCache` | Per-level negative chunk cache skipping `structureSpecialSpawns` `startsForStructure` lookups in chunks with zero `ControlledSpawns` starts while keeping structure chunks dynamic. |
| **Cataclysm: Spellbooks** (`1.1.15-1.21`) | `CataclysmSpellbooksEffectEventsMixin` | Checks the specific effect being removed or expired in `ServerEvents.onEffectRemove` / `onEffectExpire`, reads the matching `FORGONE_RAGE` / `KINGS_WRATH` stack attachment before resetting it, and defers follow-up debuffs onto the server task queue to prevent `ConcurrentModificationException` crashes (e.g. drinking milk) and repeated `Curse of Desert` re-application loops. |
| **Cataclysm: Spellbooks** (`1.1.15-1.21`) | `PharaohsWrathSpellMixin` + `SandstormSpellMixin` + `ForgoneRageSpellMixin` | Caps spell duration and sandstorm entity lifespan to 30 seconds (`600` ticks) and aligns `PharaohsWrathSpell` / `ForgoneRageSpell` tooltip duration values with their actual `* 40` tick multiplier. |
| **Create: Compat Core** (`1.0.0`) | `CreateCompatCoreGlassShardMixin` | Replaces `GlassShardDropProcedure.onBlockBreak` so it respects canceled break events, Creative mode, and Silk Touch (passing `LootContextParamSets.BLOCK` with `TOOL` to `minecraft:blocks/glass_drop`), and drops shards via `Block.popResource` with normal despawn lifetime. |
| **FTB Chunks / YAGM** (`2101.1.21` / `0.3.3`) | `FtbChunksYagmGraveMixin` | Allows players to interact with and break active YAGM graves that pass `GraveStoneBlockEntity.canBeAccessedBy(player)` inside claimed FTB Chunks territory, while keeping decorative graves and locked graves protected. |
| **Loot Beams Refork** (`3.4.7`) | `LootBeamsCacheSizeMixin` + `LootBeamsHookerFastPathMixin` + `LootBeamsFastPath` | Raises `LBItemEntityCache` max size from `200` to `4096`, skips per-frame nametag event/matrix allocation for items the player is not looking at (when not crouching), and caches `RenderState.REJECT` immediately for non-beam items even while bouncing in bubble columns. |
| **Apotheosis** (`8.9.1`) | `ApotheosisAffixItemEffectMixin` | Skips redundant `setData(AFFIX_EFFECT_RENDER_STARTED, false)` writes on every dropped item every frame when the attachment is absent or already `false`. |
| **Whitecap** (`2.4.3`) | `WhitecapEntityBobFastPathMixin` + `WhitecapEntityBobCleaner` | Short-circuits `EntityBob.offsetOf` when no bobbing ramps exist and no ocean tiles are loaded (inland streams and bubble columns), and clears `EntityBob.INSTANCE.ramps` on dimension unload and logout. |
| **Leaky** (`3.8`) | `LeakyItemLeakCleaner` | Clears stale `ItemUpdateMixin.closePlayer` references when players change dimensions or log out, and clears `ItemClusterManager` maps on `ServerLevel` unload. |
| **Meridian** (`1.0.6`) | `MeridianLiveStructurePlacementMixin` + `MeridianLivePlacementFallbackMixin` + `MeridianStructureFilterMixin` + `MeridianStructurifyCompat` | Routes `random_spread` structure sets (`obf.bcf`/`obf.ajl`/`obf.ajm`) through Meridian's live `StructurePlacement` delegate, enforces Structurify `originalPlacementChunksOnly` during lookups (preventing `placement_attempts > 1` floods like `nova_structures:shrine_tower`), applies Structurify global/per-structure disable and world-center distance checks before building distant geometry, suppresses excluded-set fallback, and guards worker-thread placement calls. Pinned to exact `1.0.6`. |
| **Meridian** (`1.0.6`) | `MeridianVirtualBlockBudgetMixin` + `MeridianStructureMergeBudgetMixin` | Raises Meridian's virtual structure block budget (`obf.ajq.setBlock`) from `524,288` to `2,097,152` blocks and aligns the terrain-merge budgets (`obf.oi.a`: `524,288` -> `2,097,152` blocks, `4,194,304` -> `16,777,216` volume cells, `65,536` -> `131,072` columns) so large structures (such as `alexscaves:ocean_trench`) render completely in distant terrain. Pinned to exact `1.0.6`. |
| **Meridian** (`1.0.6` / `1.0.4`) | `MeridianTreeCrownGuardMixin` + `MeridianNonTreeEmitterMixin` + `MeridianOverhangColumnGuardMixin` | Rejects crownless tree templates in `obf.ln.a` (`1.0.6`, such as `twilightforest:hollow_stump` and `twilightforest:fallen_hollow_log`), skips procedural fallback pillars in `obf.mn.a` (`1.0.6`) for leafless or non-tree decorations, and skips coarse (`step > 4`) 4x4 overhang column stretches in `obf.ii.a` (pinned to exact `1.0.4`) for non-opaque foliage materials while preserving solid buildings like towers. |

## Configuration

Generated at `config/peak_fixes-mixins.properties` on first launch. All toggles default to `true`:

```properties
fix.shine.lock_free_version=true
fix.shine.skip_when_bloom_disabled=true
fix.dh.fast_chunk_pos_hash=true
fix.dh.o1_priority_queue_size=true
fix.dh.throttle_queue_spin=true
fix.dh.fix_client_level_leak=true
fix.punchy.boot_dedup=true
fix.punchy.cache_resource_scans=true
fix.punchy.fix_arm_looks_leak=true
fix.simplyswords.fast_hivemind_check=true
fix.sable.skip_empty_physics=true
fix.mowziesmobs.fix_animator_leak=true
fix.citadel.fix_animator_leak=true
fix.unusualend.safe_work_queue=true
fix.boss_renderers.clear_stale_entities=true
fix.hollowmarch.fast_blessing_check=true
fix.twilightforest.skip_unarmored_travellers_gear=true
fix.caelus.skip_empty_chest_mobs=true
fix.touch_n_motion.fix_entity_states_leak=true
fix.perception.fix_shake_leak=true
fix.emf_compat_core.fix_sublevel_height_leak=true
fix.remnant_bosses.cache_altar_guide=true
fix.createsky.fast_surface_scan=true
fix.fancymenu.throttle_seamless_capture=true
fix.cosycritters.fast_moth_check=true
fix.visuality.cache_block_emitters=true
fix.hollowmarch.fast_sea_obelisk_check=true
fix.spatial_gui.skip_absent_essential_stackwalk=true
fix.curios.cache_item_lookup_keys=true
fix.northstar.skip_duplicate_punchy_arm=true
fix.flywheel.fix_stale_level_leak=true
fix.immersiveengineering.fix_client_wire_network_leak=true
fix.fancymenu.fix_widget_cache_leak=true
fix.sophisticatedcore.fix_linker_diagnostics_leak=true
fix.sounds.fix_static_slot_leak=true
fix.minecraft.index_zip_resource_packs=true
fix.veil.parallel_vanilla_shader_compile=true
fix.veil.ssbo_memory_qualifiers=true
fix.additional_attributes.defer_attribute_registry_freeze=true
fix.reliquary.fast_potion_map=true
fix.multiplayerbosses.fix_config_validator=true
fix.gnkinetics.fast_remapper=true
fix.gnkinetics.use_flywheel_custom_cog_visual=true
fix.apokinetics.fast_unsocketed_machines=true
fix.vanillabackport.fast_emissive_model_bake=true
fix.alexsmobs.fast_model_bake=true
fix.twilightforest.fast_model_bake=true
fix.mekanism.fast_model_bake=true
fix.alexscaves.fast_model_bake=true
fix.hollowmarch.fast_traveler_obelisk_check=true
fix.hollowmarch.fast_levitation_obelisk_check=true
fix.simplymore.fast_item_use_tick=true
fix.sophisticatedbackpacks.cache_render_info=true
fix.spatial_gui.fast_should_capture=true
fix.twilightforest.fast_rain_check=true
fix.whitecap.skip_non_ocean_dims=true
fix.alexscaves.fast_moving_block_collisions=true
fix.alexscaves.cache_magnet_pois=true
fix.sable.fast_empty_entity_getter=true
fix.simplyswords.fast_incapacitated_check=true
fix.simplyswords.fast_awakening_empty_check=true
fix.alexscaves.lockfree_world_seed=true
fix.alexscaves.reset_biome_holder=true
fix.twilightforest.cache_controlled_spawns=true
fix.sable.fast_empty_container=true
fix.cataclysm_spellbooks.safe_effect_events=true
fix.cataclysm_spellbooks.cap_spell_durations=true
fix.create_compat_core.fix_glass_shard_silk_touch=true
fix.ftbchunks.allow_own_yagm_grave=true
fix.lootbeams.optimize_item_rendering=true
fix.apotheosis.avoid_item_attachment_churn=true
fix.whitecap.fast_entity_bob=true
fix.leaky.clear_stale_item_refs=true
fix.meridian.live_structure_placement=true
fix.meridian.raise_virtual_block_budget=true
fix.meridian.fix_tree_pillars=true
fix.meridian.aquifer_void_guard=true
fix.meridian.async_login_sync=true
fix.meridian.imposter_carving_mask=true
fix.meridian.map_export_guard=true
fix.alexscaves.fast_structure_biome_check=true
fix.terrablender.lockfree_area_cache=true
fix.biolith.fast_biome_search=true
fix.minecraft.no_chunkload_map_preview=true
fix.irons_spellbooks.reuse_empty_synced_data=true
fix.placebo.threadsafe_potion_mixes=true
fix.healthbars.batch_level_text=true
fix.simplymore.cache_status_effect_holders=true
fix.shine.clear_uniform_cache_on_reload=true
fix.lionfishapi.nonblocking_fluid_collision=true
fix.relics.nonblocking_fluid_collision=true
fix.punchy.skip_arm_capture_model_render=true
fix.punchy.cache_blacklist_checks=true
fix.jei.legacy_cooking_category_extras=true
```

## Safety on Mod Updates

`PeakFixesMixinPlugin` combines three layers before applying any patch:

1. **Version-range gating (`ModVersionRange`)**: Supports SemVer, Maven-style bounds (`[min,max)`, `(,max)`, `[exact]`, `*`), and Minecraft mod version formats (`3.2c`, `1.21.1-1.5.53.2551`, `2.0.2+1.21.1-neoforge`, `1.70.2-1.21.1`). Patches for bugs fixed upstream can be kept gated to `(,fixedVersion)` so older modpacks still get the fix while updated packs skip it cleanly. When a mod refactors a class while keeping a bug, a V1 (`(,refactor)`) and V2 (`[refactor,)`) Mixin can coexist under the same config toggle.
2. **Pure-ASM bytecode verification (`AsmTargetVerifier`)**: Without loading target classes into the JVM, inspects `@Shadow` fields/methods, `@Overwrite` methods, `@Inject`/`@Redirect`/`@ModifyArgs`/`@ModifyConstant`/`@ModifyVariable` target methods, `INVOKE`/`NEW` targets, constants, and reflective helper classes. The temporary `ClassNode` cache is cleared right after Mixin loading in `PeakFixesMod`.
3. **Atomic multi-Mixin groups**: Coupled Mixins (such as `sable_empty_physics`, `mc_zip_index`, and `terrablender_lockfree_area_cache`) are evaluated together; if any member is disabled, absent, out of range, or fails bytecode verification, the entire group skips together.

Runtime-only cleaners in `ClientLeakCleanup` also use `ModVersionRange` (for example, Sophisticated Core is gated to `(,1.5.51)`), and event trackers like `SimplySwordsTracker` only register when their backing Mixin actually applied.

Startup prints a concise summary line:

```text
[PEAK Fixes] Initialized (applied=93, skipped_absent=12, skipped_version=0, skipped_signature=0, disabled=0).
```

## Building

Requires JDK 21 and Gradle (9.2.1 tested locally):

```powershell
gradle build
```

Output JAR: `build/libs/peak_fixes-1.0.46.jar`
