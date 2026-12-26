package com.eldodoron.peakfixes;

import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Version-aware, presence-checked Mixin plugin.
 * Automatically skips patches when target mods are absent (e.g., on PEAK-Lite)
 * or when a target class has been removed or refactored in an upstream update.
 */
public class PeakFixesMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    private record MixinRule(String modId, String configKey, String testedVersion, String targetClass) {}

    private static final Map<String, MixinRule> RULES = new HashMap<>();

    static {
        String pkg = "com.eldodoron.peakfixes.mixin.";
        RULES.put(pkg + "shine.ShineResourceDefaultsMixin",
                new MixinRule("shine", PeakFixesConfig.FIX_SHINE_LOCK_FREE_VERSION, "2.0.2",
                        "com.bloom.client.resource.ShineResourceDefaults"));
        RULES.put(pkg + "shine.BloomSelectionMixin",
                new MixinRule("shine", PeakFixesConfig.FIX_SHINE_SKIP_DISABLED_BLOOM, "2.0.2",
                        "com.bloom.client.selection.BloomSelection"));
        RULES.put(pkg + "dh.DhChunkPosHashMixin",
                new MixinRule("distanthorizons", PeakFixesConfig.FIX_DH_FAST_HASH, "3.5.0",
                        "com.seibel.distanthorizons.core.pos.DhChunkPos"));
        RULES.put(pkg + "dh.DhPriorityTaskPickerQueueMixin",
                new MixinRule("distanthorizons", PeakFixesConfig.FIX_DH_O1_QUEUE_SIZE, "3.5.0",
                        "com.seibel.distanthorizons.core.util.threading.PriorityTaskPicker$Executor"));
        RULES.put(pkg + "dh.DhQueueSpinThrottleMixin",
                new MixinRule("distanthorizons", PeakFixesConfig.FIX_DH_THROTTLE_QUEUE_SPIN, "3.5.0",
                        "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager"));
        RULES.put(pkg + "dh.DhClientLevelWrapperUnloadMixin",
                new MixinRule("distanthorizons", PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK, "3.5.0",
                        "com.seibel.distanthorizons.common.wrappers.world.ClientLevelWrapper_neoforge"));
        RULES.put(pkg + "dh.DhLodQuadTreeCloseMixin",
                new MixinRule("distanthorizons", PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK, "3.5.0",
                        "com.seibel.distanthorizons.core.render.QuadTree.LodQuadTree"));
        RULES.put(pkg + "punchy.PunchyClientMixin",
                new MixinRule("punchy", PeakFixesConfig.FIX_PUNCHY_BOOT_DEDUP, "3.2c",
                        "punchy.client.PunchyClient"));
        RULES.put(pkg + "punchy.PunchyResourceCacheMixin",
                new MixinRule("punchy", PeakFixesConfig.FIX_PUNCHY_CACHE_RESOURCE_SCANS, "3.2c",
                        "punchy.client.PunchyClient"));
        RULES.put(pkg + "punchy.PunchyArmLooksMixin",
                new MixinRule("punchy", PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK, "3.2c",
                        "punchy.client.api.ArmLooks"));
        RULES.put(pkg + "simplyswords.HivemindSwarmManagerMixin",
                new MixinRule("simplyswords", PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND, "1.70.2",
                        "net.sweenus.simplyswords.world.HivemindSwarmManager"));
        RULES.put(pkg + "sable.SubLevelPhysicsSystemMixin",
                new MixinRule("sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6",
                        "dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem"));
        RULES.put(pkg + "sable.RapierPhysicsPipelineMixin",
                new MixinRule("sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6",
                        "dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline"));
        RULES.put(pkg + "sable.RapierRopeHandleMixin",
                new MixinRule("sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6",
                        "dev.ryanhcode.sable.physics.impl.rapier.rope.RapierRopeHandle"));
        RULES.put(pkg + "sable.RapierBoxHandleMixin",
                new MixinRule("sable", PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS, "2.0.6",
                        "dev.ryanhcode.sable.physics.impl.rapier.box.RapierBoxHandle"));
        RULES.put(pkg + "mowziesmobs.MowzieModelAnimatorMixin",
                new MixinRule("mowziesmobs", PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK, "1.8.2",
                        "com.bobmowzie.mowziesmobs.client.model.tools.MMModelAnimator"));
        RULES.put(pkg + "hollowmarch.HollowmarchBlessingMixin",
                new MixinRule("hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_BLESSING, "1.4.0",
                        "com.overyourhead.hollowmarch.common.enchantment.BlessingOfTheTidesHandler"));
        RULES.put(pkg + "twilightforest.TravellersGearEventsMixin",
                new MixinRule("twilightforest", PeakFixesConfig.FIX_TF_SKIP_UNARMORED_TRAVELLERS, "4.8.3345",
                        "twilightforest.events.TravellersGearEvents"));
        RULES.put(pkg + "caelus.CaelusEventsMixin",
                new MixinRule("caelus", PeakFixesConfig.FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS, "7.0.1",
                        "com.illusivesoulworks.caelus.common.CaelusEvents"));
        RULES.put(pkg + "remnantbosses.AltarPlacementGuideRendererMixin",
                new MixinRule("remnant_bosses", PeakFixesConfig.FIX_REMNANT_CACHE_ALTAR_GUIDE, "2.2.0",
                        "com.nightbeam.remnants.client.AltarPlacementGuideRenderer"));
        RULES.put(pkg + "createsky.CreateSkySurfaceMapMixin",
                new MixinRule("createsky", PeakFixesConfig.FIX_CREATESKY_FAST_SURFACE_SCAN, "0.1.2",
                        "com.createsky.client.SurfaceMap"));
        RULES.put(pkg + "fancymenu.FancyMenuSeamlessCaptureMixin",
                new MixinRule("fancymenu", PeakFixesConfig.FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE, "3.9.14",
                        "de.keksuccino.fancymenu.customization.global.SeamlessWorldLoadingHandler"));
        RULES.put(pkg + "cosycritters.CosyCrittersMothMixin",
                new MixinRule("cosycritters", PeakFixesConfig.FIX_COSYCRITTERS_FAST_MOTH_CHECK, "0.3.3",
                        "pigcart.cosycritters.CosyCritters"));
        RULES.put(pkg + "visuality.VisualityEmitterCacheMixin",
                new MixinRule("visuality", PeakFixesConfig.FIX_VISUALITY_CACHE_BLOCK_EMITTERS, "3.0.0",
                        "plus.dragons.visuality.config.BlockAmbientParticleConfig"));
        RULES.put(pkg + "hollowmarch.HollowmarchSeaObeliskMixin",
                new MixinRule("hollowmarch", PeakFixesConfig.FIX_HOLLOWMARCH_FAST_SEA_OBELISK, "1.4.0",
                        "com.overyourhead.hollowmarch.common.block.obelisk.SeaObeliskBlock$SeaObeliskLogic"));
        RULES.put(pkg + "spatialgui.SpatialGuiEssentialCompatMixin",
                new MixinRule("spatial_gui", PeakFixesConfig.FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK, "1.9.1",
                        "org.tastytrash.spatialGUI.compat.EssentialCompat"));
        RULES.put(pkg + "curios.CuriosItemCacheKeyMixin",
                new MixinRule("curios", PeakFixesConfig.FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS, "9.6.1",
                        "top.theillusivec4.curios.common.capability.CurioInventoryCapability"));
        RULES.put(pkg + "northstar.NorthstarSpaceSuitArmMixin",
                new MixinRule("northstar", PeakFixesConfig.FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM, "0.6.6",
                        "com.lightning.northstar.client.renderer.armor.SpaceSuitFirstPersonRenderer"));
        RULES.put(pkg + "minecraft.SharedZipFileAccessMixin",
                new MixinRule("minecraft", PeakFixesConfig.FIX_MC_INDEX_ZIP_PACKS, "1.21.1",
                        "net.minecraft.server.packs.FilePackResources$SharedZipFileAccess"));
        RULES.put(pkg + "minecraft.FilePackResourcesIndexMixin",
                new MixinRule("minecraft", PeakFixesConfig.FIX_MC_INDEX_ZIP_PACKS, "1.21.1",
                        "net.minecraft.server.packs.FilePackResources"));
        RULES.put(pkg + "veil.VeilVanillaShaderCompilerMixin",
                new MixinRule("veil", PeakFixesConfig.FIX_VEIL_PARALLEL_VANILLA_SHADERS, "4.3.2",
                        "foundry.veil.impl.client.render.dynamicbuffer.VanillaShaderCompiler"));
        RULES.put(pkg + "reliquary.ReliquaryPotionMapMixin",
                new MixinRule("reliquary", PeakFixesConfig.FIX_RELIQUARY_FAST_POTION_MAP, "2.0.77",
                        "reliquary.util.potions.PotionMap"));
        RULES.put(pkg + "multiplayerbosses.MultiplayerBossesConfigMixin",
                new MixinRule("multiplayerbosses", PeakFixesConfig.FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR, "1.0.0",
                        "co.basin.multiplayerbosses.client.ClientConfig"));
        RULES.put(pkg + "gnkinetics.GearsRemapperMixin",
                new MixinRule("gnkinetics", PeakFixesConfig.FIX_GNKINETICS_FAST_REMAPPER, "1.0",
                        "dev.lopyluna.gnkinetics.content.utils.GearsRemapper"));
        RULES.put(pkg + "vanillabackport.VanillaBackportEmissiveModelMixin",
                new MixinRule("vanillabackport", PeakFixesConfig.FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE, "1.1.7",
                        "com.blackgear.vanillabackport.core.neoforge.emissive.EmissiveModelHandler"));
        RULES.put(pkg + "alexsmobs.AlexsMobsModelBakeMixin",
                new MixinRule("alexsmobs", PeakFixesConfig.FIX_ALEXSMOBS_FAST_MODEL_BAKE, "1.22.17",
                        "com.github.alexthe666.alexsmobs.ClientProxy"));
        RULES.put(pkg + "twilightforest.TwilightForestModelBakeMixin",
                new MixinRule("twilightforest", PeakFixesConfig.FIX_TWILIGHTFOREST_FAST_MODEL_BAKE, "4.8.3345",
                        "twilightforest.client.event.ClientRegistrationEvents"));
        RULES.put(pkg + "mekanism.MekanismModelBakeMixin",
                new MixinRule("mekanism", PeakFixesConfig.FIX_MEKANISM_FAST_MODEL_BAKE, "10.7",
                        "mekanism.client.ClientRegistration"));
        RULES.put(pkg + "alexscaves.AlexsCavesModelBakeMixin",
                new MixinRule("alexscaves", PeakFixesConfig.FIX_ALEXSCAVES_FAST_MODEL_BAKE, "2.0.10",
                        "com.github.alexmodguy.alexscaves.client.ClientProxy"));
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

        if (!PeakFixesConfig.isEnabled(rule.configKey())) {
            LOGGER.info("[PEAK Fixes] Skipping {} (disabled by config key {}).", mixinClassName, rule.configKey());
            return false;
        }

        LoadingModList loadingList = LoadingModList.get();
        if (loadingList == null) {
            return false;
        }

        String installedVersion;
        if ("minecraft".equals(rule.modId())) {
            installedVersion = "1.21.1";
        } else {
            ModFileInfo modInfo = loadingList.getModFileById(rule.modId());
            if (modInfo == null) {
                LOGGER.debug("[PEAK Fixes] Skipping {} (mod '{}' not installed).", mixinClassName, rule.modId());
                return false;
            }
            installedVersion = modInfo.versionString();
            if (!installedVersion.startsWith(rule.testedVersion())) {
                LOGGER.warn("[PEAK Fixes] Mod '{}' version '{}' differs from tested version '{}'; verifying target class '{}' before applying {}.",
                        rule.modId(), installedVersion, rule.testedVersion(), rule.targetClass(), mixinClassName);
            }
        }

        try {
            ClassNode node = MixinService.getService().getBytecodeProvider().getClassNode(rule.targetClass());
            if (node == null) {
                LOGGER.warn("[PEAK Fixes] Skipping {} (target class '{}' returned null).", mixinClassName, rule.targetClass());
                return false;
            }
        } catch (Exception e) {
            LOGGER.warn("[PEAK Fixes] Skipping {} (target class '{}' not accessible: {}).",
                    mixinClassName, rule.targetClass(), e.getMessage());
            return false;
        }

        LOGGER.info("[PEAK Fixes] Applying {} (mod '{}' v{}).", mixinClassName, rule.modId(), installedVersion);
        return true;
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
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
