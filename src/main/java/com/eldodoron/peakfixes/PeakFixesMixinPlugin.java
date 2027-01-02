package com.eldodoron.peakfixes;

import com.eldodoron.peakfixes.guard.AsmTargetVerifier;
import com.eldodoron.peakfixes.guard.ModVersionRange;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Version-range-gated, ASM-signature-verified Mixin plugin.
 * Skips patches automatically when mods are absent, disabled by config, outside
 * their supported version range, or refactored upstream in an incompatible way.
 */
public class PeakFixesMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private enum Status {
        APPLIED,
        DISABLED,
        SKIPPED_ABSENT,
        SKIPPED_VERSION,
        SKIPPED_SIGNATURE
    }

    public record MixinRule(
            String mixinClass,
            String modId,
            String configKey,
            String testedVersion,
            ModVersionRange versionRange,
            String targetClass,
            String groupId,
            List<String> extraClasses
    ) {}

    private record Decision(Status status, String logLevel, String message) {
        boolean applied() {
            return this.status == Status.APPLIED;
        }
    }

    private static final Map<String, MixinRule> RULES = new LinkedHashMap<>();
    private static final Map<String, List<MixinRule>> GROUPS = new LinkedHashMap<>();
    private static final Map<String, Decision> DECISIONS = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> GROUP_RESULTS = new ConcurrentHashMap<>();
    private static final Set<String> LOGGED_GROUPS = ConcurrentHashMap.newKeySet();

    private static final String MINECRAFT_VERSION = "1.21.1";

    static {
        String pkg = "com.eldodoron.peakfixes.mixin.";

        register(pkg + "shine.ShineResourceDefaultsMixin",
                "shine", PeakFixesConfig.FIX_SHINE_LOCK_FREE_VERSION, "2.0.2", ModVersionRange.any(),
                "com.bloom.client.resource.ShineResourceDefaults", null, List.of());
        register(pkg + "shine.BloomSelectionMixin",
                "shine", PeakFixesConfig.FIX_SHINE_SKIP_DISABLED_BLOOM, "2.0.2", ModVersionRange.any(),
                "com.bloom.client.selection.BloomSelection", "shine_skip_disabled_bloom", List.of());
        register(pkg + "shine.BloomConfigMixin",
                "shine", PeakFixesConfig.FIX_SHINE_SKIP_DISABLED_BLOOM, "2.0.2", ModVersionRange.any(),
                "com.bloom.client.config.BloomConfig", "shine_skip_disabled_bloom", List.of());

        register(pkg + "dh.DhChunkPosHashMixin",
                "distanthorizons", PeakFixesConfig.FIX_DH_FAST_HASH, "3.5.0", ModVersionRange.any(),
                "com.seibel.distanthorizons.core.pos.DhChunkPos", null, List.of());
        register(pkg + "dh.DhPriorityTaskPickerQueueMixin",
                "distanthorizons", PeakFixesConfig.FIX_DH_O1_QUEUE_SIZE, "3.5.0", ModVersionRange.any(),
                "com.seibel.distanthorizons.core.util.threading.PriorityTaskPicker$Executor", null, List.of());
        register(pkg + "dh.DhQueueSpinThrottleMixin",
                "distanthorizons", PeakFixesConfig.FIX_DH_THROTTLE_QUEUE_SPIN, "3.5.0", ModVersionRange.any(),
                "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager", null, List.of());
        register(pkg + "dh.DhClientLevelWrapperUnloadMixin",
                "distanthorizons", PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK, "3.5.0", ModVersionRange.any(),
                "com.seibel.distanthorizons.common.wrappers.world.ClientLevelWrapper_neoforge", null, List.of());
        register(pkg + "dh.DhLodQuadTreeCloseMixin",
                "distanthorizons", PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK, "3.5.0", ModVersionRange.any(),
                "com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree", null, List.of());

        register(pkg + "punchy.PunchyClientMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_BOOT_DEDUP, "3.2c", ModVersionRange.any(),
                "punchy.client.PunchyClient", null, List.of());
        register(pkg + "punchy.PunchyResourceCacheMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_CACHE_RESOURCE_SCANS, "3.2c", ModVersionRange.any(),
                "punchy.client.PunchyClient", null, List.of());
        register(pkg + "punchy.PunchyArmLooksMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK, "3.2c", ModVersionRange.any(),
                "punchy.client.api.ArmLooks", null, List.of());

        register(pkg + "simplyswords.HivemindSwarmManagerMixin",
                "simplyswords", PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND, "1.70.2", ModVersionRange.any(),
                "net.sweenus.simplyswords.world.HivemindSwarmManager", null, List.of());

        register(pkg + "sable.SubLevelPhysicsSystemMixin",
                "sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem", "sable_empty_physics", List.of());
        register(pkg + "sable.RapierPhysicsPipelineMixin",
                "sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline", "sable_empty_physics", List.of());
        register(pkg + "sable.RapierRopeHandleMixin",
                "sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.physics.impl.rapier.rope.RapierRopeHandle", "sable_empty_physics", List.of());
        register(pkg + "sable.RapierBoxHandleMixin",
                "sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.physics.impl.rapier.box.RapierBoxHandle", "sable_empty_physics", List.of());

        register(pkg + "mowziesmobs.MowzieModelAnimatorMixin",
                "mowziesmobs", PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK, "1.8.2", ModVersionRange.any(),
                "com.bobmowzie.mowziesmobs.client.model.tools.MMModelAnimator", null, List.of());

        register(pkg + "citadel.CitadelModelAnimatorMixin",
                "citadel", PeakFixesConfig.FIX_CITADEL_ANIMATOR_LEAK, "2.7.6", ModVersionRange.any(),
                "com.github.alexthe666.citadel.client.model.ModelAnimator", null, List.of());

        register(pkg + "unusualend.UnusualEndQueueMixin",
                "unusualend", PeakFixesConfig.FIX_UNUSUALEND_SAFE_WORK_QUEUE, "2.3.1-neo", ModVersionRange.any(),
                "net.sweety.unusualend.UnusualEnd", null, List.of());

        register(pkg + "hollowmarch.HollowmarchBlessingMixin",
                "hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_BLESSING, "1.4.0", ModVersionRange.any(),
                "com.overyourhead.hollowmarch.common.enchantment.BlessingOfTheTidesHandler", null, List.of());
        register(pkg + "hollowmarch.HollowmarchSeaObeliskMixin",
                "hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_SEA_OBELISK, "1.4.0", ModVersionRange.any(),
                "com.overyourhead.hollowmarch.common.block.obelisk.SeaObeliskBlock$SeaObeliskLogic", null, List.of());

        register(pkg + "twilightforest.TravellersGearEventsMixin",
                "twilightforest", PeakFixesConfig.FIX_TF_SKIP_UNARMORED_TRAVELLERS, "4.8.3345", ModVersionRange.any(),
                "twilightforest.events.TravellersGearEvents", null, List.of());
        register(pkg + "twilightforest.TwilightForestModelBakeMixin",
                "twilightforest", PeakFixesConfig.FIX_TWILIGHTFOREST_FAST_MODEL_BAKE, "4.8.3345", ModVersionRange.any(),
                "twilightforest.client.event.ClientRegistrationEvents", null, List.of());

        register(pkg + "caelus.CaelusEventsMixin",
                "caelus", PeakFixesConfig.FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS, "7.0.1", ModVersionRange.any(),
                "com.illusivesoulworks.caelus.common.CaelusEvents", null, List.of());

        register(pkg + "remnantbosses.AltarPlacementGuideRendererMixin",
                "remnant_bosses", PeakFixesConfig.FIX_REMNANT_CACHE_ALTAR_GUIDE, "2.2.0", ModVersionRange.any(),
                "com.nightbeam.remnants.client.AltarPlacementGuideRenderer", null, List.of());

        register(pkg + "createsky.CreateSkySurfaceMapMixin",
                "createsky", PeakFixesConfig.FIX_CREATESKY_FAST_SURFACE_SCAN, "0.1.2", ModVersionRange.any(),
                "com.createsky.client.SurfaceMap", null, List.of());

        register(pkg + "fancymenu.FancyMenuSeamlessCaptureMixin",
                "fancymenu", PeakFixesConfig.FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE, "3.9.14", ModVersionRange.any(),
                "de.keksuccino.fancymenu.customization.global.SeamlessWorldLoadingHandler", null, List.of());

        register(pkg + "cosycritters.CosyCrittersMothMixin",
                "cosycritters", PeakFixesConfig.FIX_COSYCRITTERS_FAST_MOTH_CHECK, "0.3.3", ModVersionRange.any(),
                "pigcart.cosycritters.CosyCritters", null, List.of());

        register(pkg + "visuality.VisualityEmitterCacheMixin",
                "visuality", PeakFixesConfig.FIX_VISUALITY_CACHE_BLOCK_EMITTERS, "3.0.0", ModVersionRange.any(),
                "plus.dragons.visuality.config.BlockAmbientParticleConfig", null, List.of());

        register(pkg + "spatialgui.SpatialGuiEssentialCompatMixin",
                "spatial_gui", PeakFixesConfig.FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK, "1.9.1", ModVersionRange.any(),
                "org.tastytrash.spatialGUI.compat.EssentialCompat", null, List.of());

        register(pkg + "curios.CuriosItemCacheKeyMixin",
                "curios", PeakFixesConfig.FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS, "9.6.1", ModVersionRange.any(),
                "top.theillusivec4.curios.common.capability.CurioInventoryCapability", null, List.of());

        register(pkg + "northstar.NorthstarSpaceSuitArmMixin",
                "northstar", PeakFixesConfig.FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM, "0.6.6", ModVersionRange.any(),
                "com.lightning.northstar.client.renderer.armor.SpaceSuitFirstPersonRenderer", null, List.of());

        register(pkg + "minecraft.SharedZipFileAccessMixin",
                "minecraft", PeakFixesConfig.FIX_MC_INDEX_ZIP_PACKS, "1.21.1", ModVersionRange.exact("1.21.1"),
                "net.minecraft.server.packs.FilePackResources$SharedZipFileAccess", "mc_zip_index", List.of());
        register(pkg + "minecraft.FilePackResourcesIndexMixin",
                "minecraft", PeakFixesConfig.FIX_MC_INDEX_ZIP_PACKS, "1.21.1", ModVersionRange.exact("1.21.1"),
                "net.minecraft.server.packs.FilePackResources", "mc_zip_index", List.of());

        register(pkg + "veil.VeilVanillaShaderCompilerMixin",
                "veil", PeakFixesConfig.FIX_VEIL_PARALLEL_VANILLA_SHADERS, "4.3.2", ModVersionRange.any(),
                "foundry.veil.impl.client.render.dynamicbuffer.VanillaShaderCompiler", null, List.of());
        register(pkg + "veil.VeilShaderFeatureMixin",
                "veil", PeakFixesConfig.FIX_VEIL_SSBO_MEMORY_QUALIFIERS, "4.3.2", ModVersionRange.any(),
                "foundry.veil.api.client.render.shader.ShaderFeature", null, List.of());
        register(pkg + "additionalattributes.AdditionalAttributesISEventsMixin",
                "additional_attributes", PeakFixesConfig.FIX_ADDITIONAL_ATTRIBUTES_DEFER_FREEZE, "1.2.3", ModVersionRange.any(),
                "de.cadentem.additional_attributes.compat.irons_spellbooks.ISEvents", null,
                List.of("io.redspace.ironsspellbooks.api.registry.SpellRegistry"));

        register(pkg + "reliquary.ReliquaryPotionMapMixin",
                "reliquary", PeakFixesConfig.FIX_RELIQUARY_FAST_POTION_MAP, "2.0.77", ModVersionRange.any(),
                "reliquary.util.potions.PotionMap", null, List.of());

        register(pkg + "multiplayerbosses.MultiplayerBossesConfigMixin",
                "multiplayerbosses", PeakFixesConfig.FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR, "1.0.0", ModVersionRange.any(),
                "co.basin.multiplayerbosses.client.ClientConfig", null, List.of());

        register(pkg + "gnkinetics.GearsRemapperBlockFieldMixin",
                "gnkinetics", PeakFixesConfig.FIX_GNKINETICS_FAST_REMAPPER, "1.0m", ModVersionRange.any(),
                "net.minecraft.world.level.block.Block", "gnkinetics_fast_remapper", List.of());
        register(pkg + "gnkinetics.GearsRemapperItemFieldMixin",
                "gnkinetics", PeakFixesConfig.FIX_GNKINETICS_FAST_REMAPPER, "1.0m", ModVersionRange.any(),
                "net.minecraft.world.item.Item", "gnkinetics_fast_remapper", List.of());
        register(pkg + "gnkinetics.GearsRemapperMixin",
                "gnkinetics", PeakFixesConfig.FIX_GNKINETICS_FAST_REMAPPER, "1.0m", ModVersionRange.any(),
                "dev.lopyluna.gnkinetics.content.utils.GearsRemapper", "gnkinetics_fast_remapper", List.of());

        register(pkg + "apokinetics.ApokineticsGemRuntimeMixin",
                "apokinetics", PeakFixesConfig.FIX_APOKINETICS_FAST_UNSOCKETED, "1.0.12", ModVersionRange.any(),
                "com.fishguy129.apokinetics.content.socket.MachineGemRuntime", "apokinetics_fast_unsocketed",
                List.of("com.fishguy129.apokinetics.content.socket.MachineSocketData",
                        "com.fishguy129.apokinetics.content.socket.MachineSocketTarget",
                        "com.fishguy129.apokinetics.registry.AKRegistries",
                        "com.simibubi.create.content.kinetics.base.KineticBlockEntity"));
        register(pkg + "apokinetics.ApokineticsGemEffectsMixin",
                "apokinetics", PeakFixesConfig.FIX_APOKINETICS_FAST_UNSOCKETED, "1.0.12", ModVersionRange.any(),
                "com.fishguy129.apokinetics.content.socket.MachineGemEffects", "apokinetics_fast_unsocketed", List.of());

        register(pkg + "vanillabackport.VanillaBackportEmissiveModelMixin",
                "vanillabackport", PeakFixesConfig.FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE, "1.1.7.10", ModVersionRange.any(),
                "com.blackgear.vanillabackport.core.neoforge.emissive.EmissiveModelHandler", null,
                List.of("com.blackgear.vanillabackport.core.neoforge.emissive.EmissiveModelWrapper"));

        register(pkg + "alexsmobs.AlexsMobsModelBakeMixin",
                "alexsmobs", PeakFixesConfig.FIX_ALEXSMOBS_FAST_MODEL_BAKE, "1.22.17", ModVersionRange.any(),
                "com.github.alexthe666.alexsmobs.ClientProxy", null,
                List.of("com.github.alexthe666.alexsmobs.client.render.item.GhostlyPickaxeBakedModel"));

        register(pkg + "mekanism.MekanismModelBakeMixin",
                "mekanism", PeakFixesConfig.FIX_MEKANISM_FAST_MODEL_BAKE, "10.7.19", ModVersionRange.any(),
                "mekanism.client.ClientRegistration", null,
                List.of("mekanism.client.ClientRegistration$CustomModelRegistryObject"));

        register(pkg + "alexscaves.AlexsCavesModelBakeMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_FAST_MODEL_BAKE, "2.0.10", ModVersionRange.any(),
                "com.github.alexmodguy.alexscaves.client.ClientProxy", null,
                List.of("com.github.alexmodguy.alexscaves.client.model.baked.BakedModelShadeLayerFullbright"));

        register(pkg + "hollowmarch.HollowmarchTravelerObeliskMixin",
                "hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_TRAVELER_OBELISK, "1.4.0", ModVersionRange.any(),
                "com.overyourhead.hollowmarch.common.block.obelisk.TravelerObeliskBlock$TravelerObeliskLogic", null,
                List.of("com.overyourhead.hollowmarch.common.block.obelisk.TravelerObeliskBlock"));
        register(pkg + "hollowmarch.HollowmarchLevitationObeliskMixin",
                "hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_LEVITATION_OBELISK, "1.4.0", ModVersionRange.any(),
                "com.overyourhead.hollowmarch.common.block.obelisk.LevitationObeliskBlock$LevitationLogic", null,
                List.of("com.overyourhead.hollowmarch.common.block.obelisk.LevitationObeliskBlock"));

        register(pkg + "simplymore.SimplyMoreItemUseMixin",
                "simplymore", PeakFixesConfig.FIX_SIMPLYMORE_FAST_ITEM_USE, "1.3.0_alpha", ModVersionRange.any(),
                "net.rosemarythyme.simplymore.world.PlayerItemUseManager", null, List.of());

        register(pkg + "sophisticatedbackpacks.SophisticatedBackpacksRenderInfoMixin",
                "sophisticatedbackpacks", PeakFixesConfig.FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO, "3.26.27", ModVersionRange.any(),
                "net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo", null,
                List.of("net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents"));

        register(pkg + "spatialgui.SpatialGuiCaptureFastPathMixin",
                "spatial_gui", PeakFixesConfig.FIX_SPATIAL_GUI_FAST_SHOULD_CAPTURE, "1.9.1", ModVersionRange.any(),
                "org.tastytrash.spatialGUI.render.SpatialGUIRenderer", null, List.of());

        register(pkg + "twilightforest.TwilightForestRainCheckMixin",
                "twilightforest", PeakFixesConfig.FIX_TF_FAST_RAIN_CHECK, "4.8.3345", ModVersionRange.any(),
                "twilightforest.asmhooks.BlockHooks", null, List.of());

        register(pkg + "whitecap.WhitecapDimensionMixin",
                "whitecap", PeakFixesConfig.FIX_WHITECAP_SKIP_NON_OCEAN_DIMS, "2.4.3", ModVersionRange.any(),
                "dev.fallingcloud.whitecap.Whitecap", null, List.of());

        register(pkg + "alexscaves.AlexsCavesMovingBlockCollisionMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_FAST_MOVING_BLOCKS, "2.0.10", ModVersionRange.any(),
                "com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil", null,
                List.of("com.github.alexmodguy.alexscaves.server.entity.item.AbstractMovingBlockEntity"));

        register(pkg + "alexscaves.AlexsCavesMagnetPoiCacheMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_CACHE_MAGNET_POIS, "2.0.10", ModVersionRange.any(),
                "com.github.alexmodguy.alexscaves.server.entity.util.MagnetUtil", "alexscaves_magnet_poi_cache",
                List.of());
        register(pkg + "alexscaves.AlexsCavesPoiManagerMixin",
                "minecraft", PeakFixesConfig.FIX_ALEXSCAVES_CACHE_MAGNET_POIS, "1.21.1", ModVersionRange.exact("1.21.1"),
                "net.minecraft.world.entity.ai.village.poi.PoiManager", "alexscaves_magnet_poi_cache",
                List.of());

        register(pkg + "sable.SableEmptyEntityGetterMixin",
                "sable", PeakFixesConfig.FIX_SABLE_FAST_EMPTY_ENTITY_GETTER, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.util.SubLevelInclusiveLevelEntityGetter", null,
                List.of("dev.ryanhcode.sable.mixinterface.plot.SubLevelContainerHolder",
                        "dev.ryanhcode.sable.api.sublevel.SubLevelContainer"));

        register(pkg + "simplyswords.SimplySwordsIncapacitatedMixin",
                "simplyswords", PeakFixesConfig.FIX_SIMPLYSWORDS_FAST_INCAPACITATED, "1.70.2", ModVersionRange.any(),
                "net.sweenus.simplyswords.api.IncapacitatingStatusEffectRegistry", null, List.of());

        register(pkg + "simplyswords.SimplySwordsAwakeningFastPathMixin",
                "simplyswords", PeakFixesConfig.FIX_SIMPLYSWORDS_FAST_AWAKENING_EMPTY, "1.70.2", ModVersionRange.any(),
                "net.sweenus.simplyswords.api.AwakeningApi", null, List.of());

        register(pkg + "alexscaves.AlexsCavesLockfreeSeedMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_LOCKFREE_WORLD_SEED, "2.0.10", ModVersionRange.any(),
                "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder", null, List.of());

        register(pkg + "alexscaves.AlexsCavesFastStructureGuardMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK, "2.0.10", ModVersionRange.atLeast("2.0.0"),
                "net.minecraft.world.level.levelgen.structure.structures.RuinedPortalStructure", "alexscaves_fast_structure_biome_check",
                List.of("net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure",
                        "net.minecraft.world.level.levelgen.structure.structures.ShipwreckStructure",
                        "net.minecraft.world.level.levelgen.structure.structures.JigsawStructure",
                        "com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRarity",
                        "com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry",
                        "com.github.alexmodguy.alexscaves.server.level.biome.ACWorldSeedHolder"));
        register(pkg + "alexscaves.AlexsCavesFastGetBiomesWithinMixin",
                "alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK, "2.0.10", ModVersionRange.atLeast("2.0.0"),
                "net.minecraft.world.level.biome.BiomeSource", "alexscaves_fast_structure_biome_check",
                List.of());

        register(pkg + "terrablender.TerraBlenderLockfreeAreaMixin",
                "terrablender", PeakFixesConfig.FIX_TERRABLENDER_LOCKFREE_AREA_CACHE, "4.1.0.8", ModVersionRange.atLeast("4.0.0"),
                "terrablender.worldgen.noise.Area", "terrablender_lockfree_area_cache",
                List.of("terrablender.worldgen.noise.PixelTransformer"));
        register(pkg + "terrablender.TerraBlenderThreadLocalAreaContextMixin",
                "terrablender", PeakFixesConfig.FIX_TERRABLENDER_LOCKFREE_AREA_CACHE, "4.1.0.8", ModVersionRange.atLeast("4.0.0"),
                "terrablender.worldgen.noise.AreaContext", "terrablender_lockfree_area_cache",
                List.of());

        register(pkg + "biolith.BiolithRTreeLastLeafMixin",
                "biolith", PeakFixesConfig.FIX_BIOLITH_FAST_BIOME_SEARCH, "3.0.14", ModVersionRange.atLeast("3.0.0"),
                "net.minecraft.world.level.biome.Climate$RTree", "biolith_fast_biome_search",
                List.of("com.terraformersmc.biolith.api.biome.BiolithFittestNodes",
                        "com.terraformersmc.biolith.impl.biome.BiomeCoordinator",
                        "com.terraformersmc.biolith.impl.biome.DimensionBiomePlacement"));
        register(pkg + "biolith.BiolithFastTerraBlenderCompatMixin",
                "biolith", PeakFixesConfig.FIX_BIOLITH_FAST_BIOME_SEARCH, "3.0.14", ModVersionRange.atLeast("3.0.0"),
                "com.terraformersmc.biolith.impl.compat.TerraBlenderCompatNeoForge", "biolith_fast_biome_search",
                List.of());
        register(pkg + "biolith.BiolithFastVanillaCompatMixin",
                "biolith", PeakFixesConfig.FIX_BIOLITH_FAST_BIOME_SEARCH, "3.0.14", ModVersionRange.atLeast("3.0.0"),
                "com.terraformersmc.biolith.impl.compat.VanillaCompat", "biolith_fast_biome_search",
                List.of());

        register(pkg + "twilightforest.TwilightForestPotentialSpawnsMixin",
                "twilightforest", PeakFixesConfig.FIX_TF_CACHE_CONTROLLED_SPAWNS, "4.8.3345", ModVersionRange.any(),
                "twilightforest.events.EntityEvents", null,
                List.of("twilightforest.world.components.structures.util.ControlledSpawns"));

        register(pkg + "sable.SableEmptyContainerMixin",
                "sable", PeakFixesConfig.FIX_SABLE_FAST_EMPTY_CONTAINER, "2.0.6", ModVersionRange.any(),
                "dev.ryanhcode.sable.api.sublevel.SubLevelContainer", null, List.of());

        register(pkg + "cataclysmspellbooks.CataclysmSpellbooksEffectEventsMixin",
                "cataclysm_spellbooks", PeakFixesConfig.FIX_CATACLYSM_SPELLBOOKS_SAFE_EFFECT_EVENTS, "1.1.15-1.21", ModVersionRange.any(),
                "net.acetheeldritchking.cataclysm_spellbooks.events.ServerEvents", null,
                List.of("net.acetheeldritchking.cataclysm_spellbooks.registries.CSPotionEffectRegistry",
                        "net.acetheeldritchking.cataclysm_spellbooks.registries.CSAttachmentRegistry",
                        "net.acetheeldritchking.cataclysm_spellbooks.util.CSUtils",
                        "com.github.L_Ender.cataclysm.init.ModEffect"));
        register(pkg + "cataclysmspellbooks.PharaohsWrathSpellMixin",
                "cataclysm_spellbooks", PeakFixesConfig.FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS, "1.1.15-1.21", ModVersionRange.any(),
                "net.acetheeldritchking.cataclysm_spellbooks.spells.holy.PharaohsWrathSpell", null, List.of());
        register(pkg + "cataclysmspellbooks.SandstormSpellMixin",
                "cataclysm_spellbooks", PeakFixesConfig.FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS, "1.1.15-1.21", ModVersionRange.any(),
                "net.acetheeldritchking.cataclysm_spellbooks.spells.nature.SandstormSpell", null, List.of());
        register(pkg + "cataclysmspellbooks.ForgoneRageSpellMixin",
                "cataclysm_spellbooks", PeakFixesConfig.FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS, "1.1.15-1.21", ModVersionRange.any(),
                "net.acetheeldritchking.cataclysm_spellbooks.spells.ice.ForgoneRageSpell", null, List.of());

        register(pkg + "createcompatcore.CreateCompatCoreGlassShardMixin",
                "create_compat_core", PeakFixesConfig.FIX_CREATE_COMPAT_CORE_GLASS_SHARD_SILK_TOUCH, "1.0.0", ModVersionRange.any(),
                "net.mcreator.createcompatcore.procedures.GlassShardDropProcedure", null, List.of());

        register(pkg + "ftbchunks.FtbChunksYagmGraveMixin",
                "ftbchunks", PeakFixesConfig.FIX_FTBCHUNKS_ALLOW_OWN_YAGM_GRAVE, "2101.1.21", ModVersionRange.any(),
                "dev.ftb.mods.ftbchunks.data.ClaimedChunkManagerImpl", null,
                List.of("it.hurts.sskirillss.yagm.block.GraveStoneBlock",
                        "it.hurts.sskirillss.yagm.block.entity.GraveStoneBlockEntity"));

        register(pkg + "lootbeams.LootBeamsCacheSizeMixin",
                "lootbeams", PeakFixesConfig.FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING, "3.4.7", ModVersionRange.any(),
                "me.clefal.lootbeams.data.lbitementity.LBItemEntityCache", "lootbeams_item_perf",
                List.of());
        register(pkg + "lootbeams.LootBeamsHookerFastPathMixin",
                "lootbeams", PeakFixesConfig.FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING, "3.4.7", ModVersionRange.any(),
                "me.clefal.lootbeams.modules.Hooker", "lootbeams_item_perf",
                List.of("me.clefal.lootbeams.data.lbitementity.LBItemEntity",
                        "me.clefal.lootbeams.config.configs.LootInfomationConfig",
                        "me.clefal.lootbeams.modules.tooltip.LootInformationEnableStatus$LootInformationStatus"));

        register(pkg + "apotheosis.ApotheosisAffixItemEffectMixin",
                "apotheosis", PeakFixesConfig.FIX_APOTHEOSIS_AVOID_ITEM_ATTACHMENT_CHURN, "8.9.1", ModVersionRange.any(),
                "dev.shadowsoffire.apotheosis.client.AffixItemEffectRenderer", null,
                List.of());

        register(pkg + "whitecap.WhitecapEntityBobFastPathMixin",
                "whitecap", PeakFixesConfig.FIX_WHITECAP_FAST_ENTITY_BOB, "2.4.3", ModVersionRange.any(),
                "dev.fallingcloud.whitecap.physics.EntityBob", null,
                List.of("dev.fallingcloud.whitecap.Whitecap",
                        "dev.fallingcloud.whitecap.render.WhitecapRenderer",
                        "dev.fallingcloud.whitecap.render.TileStore"));

        register(pkg + "meridian.MeridianLiveStructurePlacementMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.bcf", "meridian_live_structures",
                List.of("com.leclowndu93150.meridian.obf.bcc",
                        "com.leclowndu93150.meridian.obf.bcg"));
        register(pkg + "meridian.MeridianLivePlacementFallbackMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.ajl", "meridian_live_structures",
                List.of("com.leclowndu93150.meridian.obf.bcb"));
        register(pkg + "meridian.MeridianStructureFilterMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.ajm", "meridian_live_structures",
                List.of("com.leclowndu93150.meridian.api.terrain.StructureInfo"));
        register(pkg + "meridian.MeridianVirtualBlockBudgetMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.ajq", null,
                List.of());
        register(pkg + "meridian.MeridianStructureMergeBudgetMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.oi", null,
                List.of("com.leclowndu93150.meridian.obf.aad",
                        "com.leclowndu93150.meridian.obf.ok",
                        "com.leclowndu93150.meridian.obf.oh",
                        "com.leclowndu93150.meridian.obf.od"));
        register(pkg + "meridian.MeridianTreeCrownGuardMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_TREE_PILLAR_FIX, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.ln", null,
                List.of("com.leclowndu93150.meridian.obf.lf",
                        "com.leclowndu93150.meridian.obf.zy",
                        "com.leclowndu93150.meridian.api.terrain.TreeSpecies"));
        register(pkg + "meridian.MeridianOverhangColumnGuardMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_TREE_PILLAR_FIX, "1.0.4", ModVersionRange.exact("1.0.4"),
                "com.leclowndu93150.meridian.obf.ii", null,
                List.of("com.leclowndu93150.meridian.obf.ln",
                        "com.leclowndu93150.meridian.obf.ir",
                        "com.leclowndu93150.meridian.obf.hm"));
        register(pkg + "meridian.MeridianNonTreeEmitterMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_TREE_PILLAR_FIX, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.mn", null,
                List.of("com.leclowndu93150.meridian.obf.qh",
                        "com.leclowndu93150.meridian.obf.mw",
                        "com.leclowndu93150.meridian.api.terrain.SamplerTables",
                        "com.leclowndu93150.meridian.api.terrain.TreeSpecies"));
        register(pkg + "meridian.MeridianAquiferVoidGuardMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_AQUIFER_VOID_GUARD, "1.0.4", ModVersionRange.exact("1.0.4"),
                "com.leclowndu93150.meridian.obf.arh", null,
                List.of("com.leclowndu93150.meridian.obf.ari",
                        "com.leclowndu93150.meridian.obf.aiq",
                        "com.leclowndu93150.meridian.obf.aio"));
        register(pkg + "meridian.MeridianAsyncLoginSyncMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_ASYNC_LOGIN_SYNC, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.adp", null,
                List.of("com.leclowndu93150.meridian.obf.aqa",
                        "com.leclowndu93150.meridian.obf.aqa$a",
                        "com.leclowndu93150.meridian.obf.agj",
                        "com.leclowndu93150.meridian.obf.vr"));
        register(pkg + "meridian.MeridianImposterCarvingMaskMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_IMPOSTER_CARVING_MASK, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.aic", null, List.of());
        register(pkg + "meridian.MeridianMapExportGuardMixin",
                "meridian", PeakFixesConfig.FIX_MERIDIAN_MAP_EXPORT_GUARD, "1.0.6", ModVersionRange.exact("1.0.6"),
                "com.leclowndu93150.meridian.obf.aqi", null, List.of());

        register(pkg + "minecraft.MapItemBiomePreviewMixin",
                "minecraft", PeakFixesConfig.FIX_MINECRAFT_NO_CHUNKLOAD_MAP_PREVIEW, "1.21.1", ModVersionRange.any(),
                "net.minecraft.world.item.MapItem", null, List.of());

        register(pkg + "ironsspellbooks.IronsSpellbooksClientMagicDataMixin",
                "irons_spellbooks", PeakFixesConfig.FIX_IRONSSPELLBOOKS_REUSE_EMPTY_SYNCED_DATA, "3.16.5", ModVersionRange.any(),
                "io.redspace.ironsspellbooks.player.ClientMagicData", null,
                List.of("io.redspace.ironsspellbooks.api.entity.IMagicEntity",
                        "io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData"));

        register(pkg + "placebo.PlaceboMixRegistryThreadSafetyMixin",
                "placebo", PeakFixesConfig.FIX_PLACEBO_THREADSAFE_POTION_MIXES, "9.9.4", ModVersionRange.any(),
                "dev.shadowsoffire.placebo.systems.mixes.MixRegistry", null,
                List.of());

        register(pkg + "healthbars.HealthBarsLevelTextBatchMixin",
                "healthbars", PeakFixesConfig.FIX_HEALTHBARS_BATCH_LEVEL_TEXT, "21.1.1", ModVersionRange.any(),
                "fuzs.healthbars.client.gui.CustomGuiGraphics", null,
                List.of());

        register(pkg + "simplymore.SimplyMoreStatusEffectCacheMixin",
                "simplymore", PeakFixesConfig.FIX_SIMPLYMORE_CACHE_STATUS_EFFECT_HOLDERS, "1.3.0_alpha", ModVersionRange.any(),
                "net.rosemarythyme.simplymore.registry.StatusEffectRegistry", null,
                List.of());

        register(pkg + "shine.ShineUniformCacheReloadMixin",
                "shine", PeakFixesConfig.FIX_SHINE_CLEAR_UNIFORM_CACHE_ON_RELOAD, "2.0.2", ModVersionRange.any(),
                "net.minecraft.client.renderer.GameRenderer", null,
                List.of("com.bloom.client.coloredlight.ColoredLightRenderer"));

        register(pkg + "lionfishapi.LionfishFluidCollisionMixin",
                "lionfishapi", PeakFixesConfig.FIX_LIONFISHAPI_NONBLOCKING_FLUID_COLLISION, "3.1", ModVersionRange.any(),
                "net.minecraft.world.entity.Entity", null,
                List.of("com.github.L_Ender.lionfishapi.mixin.EntityMixin",
                        "com.github.L_Ender.lionfishapi.server.event.StandOnFluidEvent"));

        register(pkg + "relics.RelicsFluidCollisionMixin",
                "relics", PeakFixesConfig.FIX_RELICS_NONBLOCKING_FLUID_COLLISION, "0.10.7.8", ModVersionRange.any(),
                "net.minecraft.world.entity.Entity", null,
                List.of("it.hurts.sskirillss.relics.mixin.EntityMixin",
                        "it.hurts.sskirillss.relics.api.events.common.FluidCollisionEvent"));

        register(pkg + "punchy.PunchyArmCaptureSkipRenderMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_SKIP_ARM_CAPTURE_RENDER, "3.2c", ModVersionRange.any(),
                "punchy.client.render.PunchyArmRenderer", null,
                List.of("punchy.client.render.NoVertices"));

        register(pkg + "punchy.PunchyConfigBlacklistCacheMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_CACHE_BLACKLIST_CHECKS, "3.2c", ModVersionRange.any(),
                "punchy.config.PunchyConfig", "punchy_cache_blacklist_checks",
                List.of("punchy.compat.TaczBlacklistCompat"));
        register(pkg + "punchy.PunchyApiRegistryCacheMixin",
                "punchy", PeakFixesConfig.FIX_PUNCHY_CACHE_BLACKLIST_CHECKS, "3.2c", ModVersionRange.any(),
                "punchy.client.api.ApiRegistry", "punchy_cache_blacklist_checks",
                List.of());

        register(pkg + "jei.JeiAbstractCookingCompatMixin",
                "jei", PeakFixesConfig.FIX_JEI_LEGACY_COOKING_CATEGORY_EXTRAS, "19.76.1.484", ModVersionRange.any(),
                "mezz.jei.library.plugins.vanilla.cooking.AbstractCookingCategory", null,
                List.of());
    }

    private static void register(
            String mixinClass,
            String modId,
            String configKey,
            String testedVersion,
            ModVersionRange versionRange,
            String targetClass,
            String groupId,
            List<String> extraClasses
    ) {
        MixinRule rule = new MixinRule(
                mixinClass,
                modId,
                configKey,
                testedVersion,
                versionRange != null ? versionRange : ModVersionRange.any(),
                targetClass,
                groupId,
                extraClasses != null ? extraClasses : Collections.emptyList()
        );
        RULES.put(mixinClass, rule);
        if (groupId != null && !groupId.isEmpty()) {
            GROUPS.computeIfAbsent(groupId, k -> new ArrayList<>()).add(rule);
        }
    }

    public static boolean isConfigPatchApplied(String configKey) {
        for (MixinRule rule : RULES.values()) {
            if (rule.configKey().equals(configKey)) {
                Decision decision = DECISIONS.get(rule.mixinClass());
                if (decision != null && decision.applied()) {
                    if (rule.groupId() == null) {
                        return true;
                    }
                    if (Boolean.TRUE.equals(GROUP_RESULTS.get(rule.groupId()))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static String formatStartupSummary() {
        int applied = 0;
        int disabled = 0;
        int skippedAbsent = 0;
        int skippedVersion = 0;
        int skippedSignature = 0;

        for (MixinRule rule : RULES.values()) {
            Decision decision = DECISIONS.get(rule.mixinClass());
            if (decision == null) {
                continue;
            }
            if (rule.groupId() != null && Boolean.FALSE.equals(GROUP_RESULTS.get(rule.groupId()))) {
                if (decision.applied()) {
                    skippedSignature++;
                    continue;
                }
            }
            switch (decision.status()) {
                case APPLIED -> applied++;
                case DISABLED -> disabled++;
                case SKIPPED_ABSENT -> skippedAbsent++;
                case SKIPPED_VERSION -> skippedVersion++;
                case SKIPPED_SIGNATURE -> skippedSignature++;
            }
        }
        return "applied=" + applied
                + ", skipped_absent=" + skippedAbsent
                + ", skipped_version=" + skippedVersion
                + ", skipped_signature=" + skippedSignature
                + ", disabled=" + disabled;
    }

    @Override
    public void onLoad(String mixinPackage) {
        PeakFixesConfig.load();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        MixinRule rule = RULES.get(mixinClassName);
        if (rule == null) {
            return true;
        }

        if (rule.groupId() != null) {
            boolean groupOk = evaluateGroup(rule.groupId());
            if (!groupOk) {
                return false;
            }
            Decision d = DECISIONS.get(mixinClassName);
            return d != null && d.applied();
        }

        Decision d = evaluateRule(rule);
        logDecision(d);
        return d.applied();
    }

    private boolean evaluateGroup(String groupId) {
        Boolean cached = GROUP_RESULTS.get(groupId);
        if (cached != null) {
            return cached;
        }

        List<MixinRule> members = GROUPS.getOrDefault(groupId, Collections.emptyList());
        String failReason = null;
        String failLevel = "INFO";
        boolean allOk = true;

        for (MixinRule member : members) {
            Decision d = evaluateRule(member);
            if (!d.applied() && allOk) {
                allOk = false;
                failReason = d.message();
                failLevel = d.logLevel();
            }
        }

        GROUP_RESULTS.put(groupId, allOk);
        if (LOGGED_GROUPS.add(groupId)) {
            if (allOk) {
                for (MixinRule member : members) {
                    Decision d = DECISIONS.get(member.mixinClass());
                    if (d != null) {
                        logDecision(d);
                    }
                }
            } else if ("WARN".equals(failLevel)) {
                LOGGER.warn("[PEAK Fixes] Skipping group '{}' ({} member(s)): {}", groupId, members.size(), failReason);
            } else if ("DEBUG".equals(failLevel)) {
                LOGGER.debug("[PEAK Fixes] Skipping group '{}' ({} member(s)): {}", groupId, members.size(), failReason);
            } else {
                LOGGER.info("[PEAK Fixes] Skipping group '{}' ({} member(s)): {}", groupId, members.size(), failReason);
            }
        }
        return allOk;
    }

    private Decision evaluateRule(MixinRule rule) {
        Decision cached = DECISIONS.get(rule.mixinClass());
        if (cached != null) {
            return cached;
        }

        Decision decision = computeDecision(rule);
        DECISIONS.put(rule.mixinClass(), decision);
        return decision;
    }

    private Decision computeDecision(MixinRule rule) {
        if (!PeakFixesConfig.isEnabled(rule.configKey())) {
            return new Decision(Status.DISABLED, "INFO",
                    "Skipping " + rule.mixinClass() + " (disabled by config key " + rule.configKey() + ").");
        }

        LoadingModList loadingList = LoadingModList.get();
        if (loadingList == null) {
            return new Decision(Status.SKIPPED_ABSENT, "DEBUG",
                    "Skipping " + rule.mixinClass() + " (LoadingModList unavailable).");
        }

        boolean isMinecraft = "minecraft".equals(rule.modId());
        String installedVersion;
        if (isMinecraft) {
            installedVersion = MINECRAFT_VERSION;
        } else {
            ModFileInfo modInfo = loadingList.getModFileById(rule.modId());
            if (modInfo == null) {
                return new Decision(Status.SKIPPED_ABSENT, "DEBUG",
                        "Skipping " + rule.mixinClass() + " (mod '" + rule.modId() + "' not installed).");
            }
            installedVersion = modInfo.versionString();
        }

        if (!rule.versionRange().matches(installedVersion, isMinecraft)) {
            return new Decision(Status.SKIPPED_VERSION, "INFO",
                    "Skipping " + rule.mixinClass() + " (mod '" + rule.modId() + "' v" + installedVersion
                            + " outside supported range " + rule.versionRange() + ").");
        }

        AsmTargetVerifier.Result result = AsmTargetVerifier.verify(
                rule.targetClass(), rule.mixinClass(), rule.extraClasses());
        if (!result.ok()) {
            return new Decision(Status.SKIPPED_SIGNATURE, "WARN",
                    "Skipping " + rule.mixinClass() + " (mod '" + rule.modId() + "' v" + installedVersion
                            + " bytecode mismatch: " + result.reason() + ").");
        }

        boolean exactMatch = rule.versionRange().matchesExactVersion(installedVersion, rule.testedVersion(), isMinecraft);
        if (exactMatch) {
            return new Decision(Status.APPLIED, "INFO",
                    "Applying " + rule.mixinClass() + " (mod '" + rule.modId() + "' v" + installedVersion + ").");
        }
        return new Decision(Status.APPLIED, "INFO",
                "Applying " + rule.mixinClass() + " (mod '" + rule.modId() + "' v" + installedVersion
                        + ", tested on " + rule.testedVersion() + ", bytecode signatures verified).");
    }

    private static void logDecision(Decision d) {
        switch (d.logLevel()) {
            case "WARN" -> LOGGER.warn("[PEAK Fixes] {}", d.message());
            case "DEBUG" -> LOGGER.debug("[PEAK Fixes] {}", d.message());
            default -> LOGGER.info("[PEAK Fixes] {}", d.message());
        }
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if ("com.eldodoron.peakfixes.mixin.lionfishapi.LionfishFluidCollisionMixin".equals(mixinClassName)) {
            rewriteBlockingFluidCollision(
                    targetClass,
                    "$lionfishapi$fluidCollision",
                    "lionfishapi",
                    "com/eldodoron/peakfixes/lionfish/LionfishFluidCollisionFastPath"
            );
        } else if ("com.eldodoron.peakfixes.mixin.relics.RelicsFluidCollisionMixin".equals(mixinClassName)) {
            rewriteBlockingFluidCollision(
                    targetClass,
                    "$relics$fluidCollision",
                    "relics",
                    "com/eldodoron/peakfixes/relics/RelicsFluidCollisionFastPath"
            );
        }
    }

    private static void rewriteBlockingFluidCollision(
            ClassNode targetClass,
            String suffix,
            String modLabel,
            String fastPathOwner
    ) {
        if (targetClass == null || targetClass.methods == null) {
            return;
        }
        String expectedDesc = "(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;";
        for (MethodNode m : targetClass.methods) {
            if (!m.name.endsWith(suffix) || !expectedDesc.equals(m.desc)) {
                continue;
            }
            boolean hasBlockingGetFluidState = false;
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode mi
                        && insn.getOpcode() == Opcodes.INVOKEVIRTUAL
                        && "net/minecraft/world/level/Level".equals(mi.owner)
                        && "getFluidState".equals(mi.name)
                        && "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;".equals(mi.desc)) {
                    hasBlockingGetFluidState = true;
                    break;
                }
            }
            if (!hasBlockingGetFluidState) {
                LOGGER.warn("[PEAK Fixes] Found {} fluidCollision ({}) on Entity but blocking Level.getFluidState signature did not match; leaving unchanged.", modLabel, m.name);
                return;
            }
            m.instructions.clear();
            if (m.tryCatchBlocks != null) {
                m.tryCatchBlocks.clear();
            }
            if (m.localVariables != null) {
                m.localVariables.clear();
            }
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new MethodInsnNode(
                    Opcodes.INVOKESTATIC,
                    fastPathOwner,
                    "fluidCollision",
                    "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
                    false
            ));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 2;
            m.maxLocals = 2;
            LOGGER.info("[PEAK Fixes] Rewrote {} fluidCollision ({}) on Entity to non-blocking fast path.", modLabel, m.name);
            return;
        }
        LOGGER.warn("[PEAK Fixes] Did not find merged {} method on Entity; leaving unchanged.", suffix);
    }
}
