package com.eldodoron.peakfixes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * Early-loaded properties config readable inside {@link PeakFixesMixinPlugin}
 * before NeoForge's TOML config specs initialize.
 */
public final class PeakFixesConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final Path CONFIG_PATH = Paths.get("config", "peak_fixes-mixins.properties");

    public static final String FIX_SHINE_LOCK_FREE_VERSION = "fix.shine.lock_free_version";
    public static final String FIX_SHINE_SKIP_DISABLED_BLOOM = "fix.shine.skip_when_bloom_disabled";
    public static final String FIX_DH_FAST_HASH = "fix.dh.fast_chunk_pos_hash";
    public static final String FIX_DH_O1_QUEUE_SIZE = "fix.dh.o1_priority_queue_size";
    public static final String FIX_DH_THROTTLE_QUEUE_SPIN = "fix.dh.throttle_queue_spin";
    public static final String FIX_DH_CLIENT_LEVEL_LEAK = "fix.dh.fix_client_level_leak";
    public static final String FIX_PUNCHY_BOOT_DEDUP = "fix.punchy.boot_dedup";
    public static final String FIX_PUNCHY_CACHE_RESOURCE_SCANS = "fix.punchy.cache_resource_scans";
    public static final String FIX_PUNCHY_ARM_LOOKS_LEAK = "fix.punchy.fix_arm_looks_leak";
    public static final String FIX_SIMPLYSWORDS_HIVEMIND = "fix.simplyswords.fast_hivemind_check";
    public static final String FIX_SABLE_SKIP_EMPTY_PHYSICS = "fix.sable.skip_empty_physics";
    public static final String FIX_MOWZIE_ANIMATOR_LEAK = "fix.mowziesmobs.fix_animator_leak";
    public static final String FIX_CITADEL_ANIMATOR_LEAK = "fix.citadel.fix_animator_leak";
    public static final String FIX_UNUSUALEND_SAFE_WORK_QUEUE = "fix.unusualend.safe_work_queue";
    public static final String FIX_BOSS_RENDERER_LEAKS = "fix.boss_renderers.clear_stale_entities";
    public static final String FIX_HOLLOWMARCH_FAST_BLESSING = "fix.hollowmarch.fast_blessing_check";
    public static final String FIX_TF_SKIP_UNARMORED_TRAVELLERS = "fix.twilightforest.skip_unarmored_travellers_gear";
    public static final String FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS = "fix.caelus.skip_empty_chest_mobs";
    public static final String FIX_TNM_ENTITY_STATES_LEAK = "fix.touch_n_motion.fix_entity_states_leak";
    public static final String FIX_PERCEPTION_SHAKE_LEAK = "fix.perception.fix_shake_leak";
    public static final String FIX_EMF_COMPAT_RIDE_LEAK = "fix.emf_compat_core.fix_sublevel_height_leak";
    public static final String FIX_REMNANT_CACHE_ALTAR_GUIDE = "fix.remnant_bosses.cache_altar_guide";
    public static final String FIX_CREATESKY_FAST_SURFACE_SCAN = "fix.createsky.fast_surface_scan";
    public static final String FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE = "fix.fancymenu.throttle_seamless_capture";
    public static final String FIX_COSYCRITTERS_FAST_MOTH_CHECK = "fix.cosycritters.fast_moth_check";
    public static final String FIX_VISUALITY_CACHE_BLOCK_EMITTERS = "fix.visuality.cache_block_emitters";
    public static final String FIX_HOLLOWMARCH_FAST_SEA_OBELISK = "fix.hollowmarch.fast_sea_obelisk_check";
    public static final String FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK = "fix.spatial_gui.skip_absent_essential_stackwalk";
    public static final String FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS = "fix.curios.cache_item_lookup_keys";
    public static final String FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM = "fix.northstar.skip_duplicate_punchy_arm";
    public static final String FIX_FLYWHEEL_STALE_LEVEL_LEAK = "fix.flywheel.fix_stale_level_leak";
    public static final String FIX_IE_WIRE_NETWORK_LEAK = "fix.immersiveengineering.fix_client_wire_network_leak";
    public static final String FIX_FANCYMENU_WIDGET_CACHE_LEAK = "fix.fancymenu.fix_widget_cache_leak";
    public static final String FIX_SOPHISTICATED_CORE_LINKER_LEAK = "fix.sophisticatedcore.fix_linker_diagnostics_leak";
    public static final String FIX_SOUNDS_SLOT_LEAK = "fix.sounds.fix_static_slot_leak";
    public static final String FIX_MC_INDEX_ZIP_PACKS = "fix.minecraft.index_zip_resource_packs";
    public static final String FIX_VEIL_PARALLEL_VANILLA_SHADERS = "fix.veil.parallel_vanilla_shader_compile";
    public static final String FIX_VEIL_SSBO_MEMORY_QUALIFIERS = "fix.veil.ssbo_memory_qualifiers";
    public static final String FIX_ADDITIONAL_ATTRIBUTES_DEFER_FREEZE = "fix.additional_attributes.defer_attribute_registry_freeze";
    public static final String FIX_RELIQUARY_FAST_POTION_MAP = "fix.reliquary.fast_potion_map";
    public static final String FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR = "fix.multiplayerbosses.fix_config_validator";
    public static final String FIX_GNKINETICS_FAST_REMAPPER = "fix.gnkinetics.fast_remapper";
    public static final String FIX_GNKINETICS_CUSTOM_COG_VISUAL = "fix.gnkinetics.use_flywheel_custom_cog_visual";
    public static final String FIX_APOKINETICS_FAST_UNSOCKETED = "fix.apokinetics.fast_unsocketed_machines";
    public static final String FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE = "fix.vanillabackport.fast_emissive_model_bake";
    public static final String FIX_ALEXSMOBS_FAST_MODEL_BAKE = "fix.alexsmobs.fast_model_bake";
    public static final String FIX_TWILIGHTFOREST_FAST_MODEL_BAKE = "fix.twilightforest.fast_model_bake";
    public static final String FIX_MEKANISM_FAST_MODEL_BAKE = "fix.mekanism.fast_model_bake";
    public static final String FIX_ALEXSCAVES_FAST_MODEL_BAKE = "fix.alexscaves.fast_model_bake";
    public static final String FIX_HOLLOWMARCH_FAST_TRAVELER_OBELISK = "fix.hollowmarch.fast_traveler_obelisk_check";
    public static final String FIX_HOLLOWMARCH_FAST_LEVITATION_OBELISK = "fix.hollowmarch.fast_levitation_obelisk_check";
    public static final String FIX_SIMPLYMORE_FAST_ITEM_USE = "fix.simplymore.fast_item_use_tick";
    public static final String FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO = "fix.sophisticatedbackpacks.cache_render_info";
    public static final String FIX_SPATIAL_GUI_FAST_SHOULD_CAPTURE = "fix.spatial_gui.fast_should_capture";
    public static final String FIX_TF_FAST_RAIN_CHECK = "fix.twilightforest.fast_rain_check";
    public static final String FIX_WHITECAP_SKIP_NON_OCEAN_DIMS = "fix.whitecap.skip_non_ocean_dims";
    public static final String FIX_ALEXSCAVES_FAST_MOVING_BLOCKS = "fix.alexscaves.fast_moving_block_collisions";
    public static final String FIX_ALEXSCAVES_CACHE_MAGNET_POIS = "fix.alexscaves.cache_magnet_pois";
    public static final String FIX_SABLE_FAST_EMPTY_ENTITY_GETTER = "fix.sable.fast_empty_entity_getter";
    public static final String FIX_SIMPLYSWORDS_FAST_INCAPACITATED = "fix.simplyswords.fast_incapacitated_check";
    public static final String FIX_SIMPLYSWORDS_FAST_AWAKENING_EMPTY = "fix.simplyswords.fast_awakening_empty_check";
    public static final String FIX_ALEXSCAVES_LOCKFREE_WORLD_SEED = "fix.alexscaves.lockfree_world_seed";
    public static final String FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK = "fix.alexscaves.fast_structure_biome_check";
    public static final String FIX_TERRABLENDER_LOCKFREE_AREA_CACHE = "fix.terrablender.lockfree_area_cache";
    public static final String FIX_BIOLITH_FAST_BIOME_SEARCH = "fix.biolith.fast_biome_search";
    public static final String FIX_TF_CACHE_CONTROLLED_SPAWNS = "fix.twilightforest.cache_controlled_spawns";
    public static final String FIX_SABLE_FAST_EMPTY_CONTAINER = "fix.sable.fast_empty_container";
    public static final String FIX_CATACLYSM_SPELLBOOKS_SAFE_EFFECT_EVENTS = "fix.cataclysm_spellbooks.safe_effect_events";
    public static final String FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS = "fix.cataclysm_spellbooks.cap_spell_durations";
    public static final String FIX_CREATE_COMPAT_CORE_GLASS_SHARD_SILK_TOUCH = "fix.create_compat_core.fix_glass_shard_silk_touch";
    public static final String FIX_FTBCHUNKS_ALLOW_OWN_YAGM_GRAVE = "fix.ftbchunks.allow_own_yagm_grave";
    public static final String FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING = "fix.lootbeams.optimize_item_rendering";
    public static final String FIX_APOTHEOSIS_AVOID_ITEM_ATTACHMENT_CHURN = "fix.apotheosis.avoid_item_attachment_churn";
    public static final String FIX_WHITECAP_FAST_ENTITY_BOB = "fix.whitecap.fast_entity_bob";
    public static final String FIX_LEAKY_CLEAR_STALE_ITEM_REFS = "fix.leaky.clear_stale_item_refs";
    public static final String FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT = "fix.meridian.live_structure_placement";
    public static final String FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET = "fix.meridian.raise_virtual_block_budget";
    public static final String FIX_MERIDIAN_TREE_PILLAR_FIX = "fix.meridian.fix_tree_pillars";
    public static final String FIX_MERIDIAN_AQUIFER_VOID_GUARD = "fix.meridian.aquifer_void_guard";
    public static final String FIX_MERIDIAN_ASYNC_LOGIN_SYNC = "fix.meridian.async_login_sync";
    public static final String FIX_MERIDIAN_IMPOSTER_CARVING_MASK = "fix.meridian.imposter_carving_mask";
    public static final String FIX_MERIDIAN_MAP_EXPORT_GUARD = "fix.meridian.map_export_guard";
    public static final String FIX_MINECRAFT_NO_CHUNKLOAD_MAP_PREVIEW = "fix.minecraft.no_chunkload_map_preview";
    public static final String FIX_IRONSSPELLBOOKS_REUSE_EMPTY_SYNCED_DATA = "fix.irons_spellbooks.reuse_empty_synced_data";
    public static final String FIX_PLACEBO_THREADSAFE_POTION_MIXES = "fix.placebo.threadsafe_potion_mixes";
    public static final String FIX_ALEXSCAVES_BIOME_HOLDER_RESET = "fix.alexscaves.reset_biome_holder";
    public static final String FIX_HEALTHBARS_BATCH_LEVEL_TEXT = "fix.healthbars.batch_level_text";
    public static final String FIX_SIMPLYMORE_CACHE_STATUS_EFFECT_HOLDERS = "fix.simplymore.cache_status_effect_holders";
    public static final String FIX_SHINE_CLEAR_UNIFORM_CACHE_ON_RELOAD = "fix.shine.clear_uniform_cache_on_reload";
    public static final String FIX_LIONFISHAPI_NONBLOCKING_FLUID_COLLISION = "fix.lionfishapi.nonblocking_fluid_collision";
    public static final String FIX_RELICS_NONBLOCKING_FLUID_COLLISION = "fix.relics.nonblocking_fluid_collision";
    public static final String FIX_PUNCHY_SKIP_ARM_CAPTURE_RENDER = "fix.punchy.skip_arm_capture_model_render";
    public static final String FIX_PUNCHY_CACHE_BLACKLIST_CHECKS = "fix.punchy.cache_blacklist_checks";
    public static final String FIX_JEI_LEGACY_COOKING_CATEGORY_EXTRAS = "fix.jei.legacy_cooking_category_extras";

    private static final String[] ALL_KEYS = {
            FIX_SHINE_LOCK_FREE_VERSION,
            FIX_SHINE_SKIP_DISABLED_BLOOM,
            FIX_DH_FAST_HASH,
            FIX_DH_O1_QUEUE_SIZE,
            FIX_DH_THROTTLE_QUEUE_SPIN,
            FIX_DH_CLIENT_LEVEL_LEAK,
            FIX_PUNCHY_BOOT_DEDUP,
            FIX_PUNCHY_CACHE_RESOURCE_SCANS,
            FIX_PUNCHY_ARM_LOOKS_LEAK,
            FIX_SIMPLYSWORDS_HIVEMIND,
            FIX_SABLE_SKIP_EMPTY_PHYSICS,
            FIX_MOWZIE_ANIMATOR_LEAK,
            FIX_CITADEL_ANIMATOR_LEAK,
            FIX_UNUSUALEND_SAFE_WORK_QUEUE,
            FIX_BOSS_RENDERER_LEAKS,
            FIX_HOLLOWMARCH_FAST_BLESSING,
            FIX_HOLLOWMARCH_FAST_SEA_OBELISK,
            FIX_TF_SKIP_UNARMORED_TRAVELLERS,
            FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS,
            FIX_TNM_ENTITY_STATES_LEAK,
            FIX_PERCEPTION_SHAKE_LEAK,
            FIX_EMF_COMPAT_RIDE_LEAK,
            FIX_REMNANT_CACHE_ALTAR_GUIDE,
            FIX_CREATESKY_FAST_SURFACE_SCAN,
            FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE,
            FIX_COSYCRITTERS_FAST_MOTH_CHECK,
            FIX_VISUALITY_CACHE_BLOCK_EMITTERS,
            FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK,
            FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS,
            FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM,
            FIX_FLYWHEEL_STALE_LEVEL_LEAK,
            FIX_IE_WIRE_NETWORK_LEAK,
            FIX_FANCYMENU_WIDGET_CACHE_LEAK,
            FIX_SOPHISTICATED_CORE_LINKER_LEAK,
            FIX_SOUNDS_SLOT_LEAK,
            FIX_MC_INDEX_ZIP_PACKS,
            FIX_VEIL_PARALLEL_VANILLA_SHADERS,
            FIX_VEIL_SSBO_MEMORY_QUALIFIERS,
            FIX_ADDITIONAL_ATTRIBUTES_DEFER_FREEZE,
            FIX_RELIQUARY_FAST_POTION_MAP,
            FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR,
            FIX_GNKINETICS_FAST_REMAPPER,
            FIX_GNKINETICS_CUSTOM_COG_VISUAL,
            FIX_APOKINETICS_FAST_UNSOCKETED,
            FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE,
            FIX_ALEXSMOBS_FAST_MODEL_BAKE,
            FIX_TWILIGHTFOREST_FAST_MODEL_BAKE,
            FIX_MEKANISM_FAST_MODEL_BAKE,
            FIX_ALEXSCAVES_FAST_MODEL_BAKE,
            FIX_HOLLOWMARCH_FAST_TRAVELER_OBELISK,
            FIX_HOLLOWMARCH_FAST_LEVITATION_OBELISK,
            FIX_SIMPLYMORE_FAST_ITEM_USE,
            FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO,
            FIX_SPATIAL_GUI_FAST_SHOULD_CAPTURE,
            FIX_TF_FAST_RAIN_CHECK,
            FIX_WHITECAP_SKIP_NON_OCEAN_DIMS,
            FIX_ALEXSCAVES_FAST_MOVING_BLOCKS,
            FIX_ALEXSCAVES_CACHE_MAGNET_POIS,
            FIX_SABLE_FAST_EMPTY_ENTITY_GETTER,
            FIX_SIMPLYSWORDS_FAST_INCAPACITATED,
            FIX_SIMPLYSWORDS_FAST_AWAKENING_EMPTY,
            FIX_ALEXSCAVES_LOCKFREE_WORLD_SEED,
            FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK,
            FIX_TERRABLENDER_LOCKFREE_AREA_CACHE,
            FIX_BIOLITH_FAST_BIOME_SEARCH,
            FIX_TF_CACHE_CONTROLLED_SPAWNS,
            FIX_SABLE_FAST_EMPTY_CONTAINER,
            FIX_CATACLYSM_SPELLBOOKS_SAFE_EFFECT_EVENTS,
            FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS,
            FIX_CREATE_COMPAT_CORE_GLASS_SHARD_SILK_TOUCH,
            FIX_FTBCHUNKS_ALLOW_OWN_YAGM_GRAVE,
            FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING,
            FIX_APOTHEOSIS_AVOID_ITEM_ATTACHMENT_CHURN,
            FIX_WHITECAP_FAST_ENTITY_BOB,
            FIX_LEAKY_CLEAR_STALE_ITEM_REFS,
            FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT,
            FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET,
            FIX_MERIDIAN_TREE_PILLAR_FIX,
            FIX_MERIDIAN_AQUIFER_VOID_GUARD,
            FIX_MERIDIAN_ASYNC_LOGIN_SYNC,
            FIX_MERIDIAN_IMPOSTER_CARVING_MASK,
            FIX_MERIDIAN_MAP_EXPORT_GUARD,
            FIX_MINECRAFT_NO_CHUNKLOAD_MAP_PREVIEW,
            FIX_IRONSSPELLBOOKS_REUSE_EMPTY_SYNCED_DATA,
            FIX_PLACEBO_THREADSAFE_POTION_MIXES,
            FIX_ALEXSCAVES_BIOME_HOLDER_RESET,
            FIX_HEALTHBARS_BATCH_LEVEL_TEXT,
            FIX_SIMPLYMORE_CACHE_STATUS_EFFECT_HOLDERS,
            FIX_SHINE_CLEAR_UNIFORM_CACHE_ON_RELOAD,
            FIX_LIONFISHAPI_NONBLOCKING_FLUID_COLLISION,
            FIX_RELICS_NONBLOCKING_FLUID_COLLISION,
            FIX_PUNCHY_SKIP_ARM_CAPTURE_RENDER,
            FIX_PUNCHY_CACHE_BLACKLIST_CHECKS,
            FIX_JEI_LEGACY_COOKING_CATEGORY_EXTRAS
    };

    private static Properties properties;

    private PeakFixesConfig() {}

    public static synchronized void load() {
        if (properties != null) {
            return;
        }
        Properties loaded = new Properties();
        try {
            if (Files.exists(CONFIG_PATH)) {
                try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
                    loaded.load(in);
                }
                boolean updated = false;
                for (String key : ALL_KEYS) {
                    if (loaded.getProperty(key) == null) {
                        loaded.setProperty(key, "true");
                        updated = true;
                    }
                }
                if (updated) {
                    writeDefaultFile(loaded);
                }
            } else {
                for (String key : ALL_KEYS) {
                    loaded.setProperty(key, "true");
                }
                writeDefaultFile(loaded);
            }
        } catch (IOException e) {
            for (String key : ALL_KEYS) {
                loaded.putIfAbsent(key, "true");
            }
            LOGGER.warn("[PEAK Fixes] Failed to read/write {}, using defaults: {}", CONFIG_PATH, e.getMessage());
        }

        properties = loaded;
    }

    public static boolean isEnabled(String key) {
        if (properties == null) {
            load();
        }
        String value = properties.getProperty(key, "true").trim();
        return !"false".equalsIgnoreCase(value);
    }

    private static void writeDefaultFile(Properties props) throws IOException {
        Path parent = CONFIG_PATH.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String content = "# PEAK Fixes - Mixin Configuration\n"
                + "# Changes require restarting the game.\n"
                + "# Set any entry to false to disable that patch.\n\n"
                + FIX_SHINE_LOCK_FREE_VERSION + "=" + props.getProperty(FIX_SHINE_LOCK_FREE_VERSION, "true") + "\n"
                + FIX_SHINE_SKIP_DISABLED_BLOOM + "=" + props.getProperty(FIX_SHINE_SKIP_DISABLED_BLOOM, "true") + "\n"
                + FIX_DH_FAST_HASH + "=" + props.getProperty(FIX_DH_FAST_HASH, "true") + "\n"
                + FIX_DH_O1_QUEUE_SIZE + "=" + props.getProperty(FIX_DH_O1_QUEUE_SIZE, "true") + "\n"
                + FIX_DH_THROTTLE_QUEUE_SPIN + "=" + props.getProperty(FIX_DH_THROTTLE_QUEUE_SPIN, "true") + "\n"
                + FIX_DH_CLIENT_LEVEL_LEAK + "=" + props.getProperty(FIX_DH_CLIENT_LEVEL_LEAK, "true") + "\n"
                + FIX_PUNCHY_BOOT_DEDUP + "=" + props.getProperty(FIX_PUNCHY_BOOT_DEDUP, "true") + "\n"
                + FIX_PUNCHY_CACHE_RESOURCE_SCANS + "=" + props.getProperty(FIX_PUNCHY_CACHE_RESOURCE_SCANS, "true") + "\n"
                + FIX_PUNCHY_ARM_LOOKS_LEAK + "=" + props.getProperty(FIX_PUNCHY_ARM_LOOKS_LEAK, "true") + "\n"
                + FIX_SIMPLYSWORDS_HIVEMIND + "=" + props.getProperty(FIX_SIMPLYSWORDS_HIVEMIND, "true") + "\n"
                + FIX_SABLE_SKIP_EMPTY_PHYSICS + "=" + props.getProperty(FIX_SABLE_SKIP_EMPTY_PHYSICS, "true") + "\n"
                + FIX_MOWZIE_ANIMATOR_LEAK + "=" + props.getProperty(FIX_MOWZIE_ANIMATOR_LEAK, "true") + "\n"
                + FIX_CITADEL_ANIMATOR_LEAK + "=" + props.getProperty(FIX_CITADEL_ANIMATOR_LEAK, "true") + "\n"
                + FIX_UNUSUALEND_SAFE_WORK_QUEUE + "=" + props.getProperty(FIX_UNUSUALEND_SAFE_WORK_QUEUE, "true") + "\n"
                + FIX_BOSS_RENDERER_LEAKS + "=" + props.getProperty(FIX_BOSS_RENDERER_LEAKS, "true") + "\n"
                + FIX_HOLLOWMARCH_FAST_BLESSING + "=" + props.getProperty(FIX_HOLLOWMARCH_FAST_BLESSING, "true") + "\n"
                + FIX_TF_SKIP_UNARMORED_TRAVELLERS + "=" + props.getProperty(FIX_TF_SKIP_UNARMORED_TRAVELLERS, "true") + "\n"
                + FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS + "=" + props.getProperty(FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS, "true") + "\n"
                + FIX_TNM_ENTITY_STATES_LEAK + "=" + props.getProperty(FIX_TNM_ENTITY_STATES_LEAK, "true") + "\n"
                + FIX_PERCEPTION_SHAKE_LEAK + "=" + props.getProperty(FIX_PERCEPTION_SHAKE_LEAK, "true") + "\n"
                + FIX_EMF_COMPAT_RIDE_LEAK + "=" + props.getProperty(FIX_EMF_COMPAT_RIDE_LEAK, "true") + "\n"
                + FIX_REMNANT_CACHE_ALTAR_GUIDE + "=" + props.getProperty(FIX_REMNANT_CACHE_ALTAR_GUIDE, "true") + "\n"
                + FIX_CREATESKY_FAST_SURFACE_SCAN + "=" + props.getProperty(FIX_CREATESKY_FAST_SURFACE_SCAN, "true") + "\n"
                + FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE + "=" + props.getProperty(FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE, "true") + "\n"
                + FIX_COSYCRITTERS_FAST_MOTH_CHECK + "=" + props.getProperty(FIX_COSYCRITTERS_FAST_MOTH_CHECK, "true") + "\n"
                + FIX_VISUALITY_CACHE_BLOCK_EMITTERS + "=" + props.getProperty(FIX_VISUALITY_CACHE_BLOCK_EMITTERS, "true") + "\n"
                + FIX_HOLLOWMARCH_FAST_SEA_OBELISK + "=" + props.getProperty(FIX_HOLLOWMARCH_FAST_SEA_OBELISK, "true") + "\n"
                + FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK + "=" + props.getProperty(FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK, "true") + "\n"
                + FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS + "=" + props.getProperty(FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS, "true") + "\n"
                + FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM + "=" + props.getProperty(FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM, "true") + "\n"
                + FIX_FLYWHEEL_STALE_LEVEL_LEAK + "=" + props.getProperty(FIX_FLYWHEEL_STALE_LEVEL_LEAK, "true") + "\n"
                + FIX_IE_WIRE_NETWORK_LEAK + "=" + props.getProperty(FIX_IE_WIRE_NETWORK_LEAK, "true") + "\n"
                + FIX_FANCYMENU_WIDGET_CACHE_LEAK + "=" + props.getProperty(FIX_FANCYMENU_WIDGET_CACHE_LEAK, "true") + "\n"
                + FIX_SOPHISTICATED_CORE_LINKER_LEAK + "=" + props.getProperty(FIX_SOPHISTICATED_CORE_LINKER_LEAK, "true") + "\n"
                + FIX_SOUNDS_SLOT_LEAK + "=" + props.getProperty(FIX_SOUNDS_SLOT_LEAK, "true") + "\n"
                + FIX_MC_INDEX_ZIP_PACKS + "=" + props.getProperty(FIX_MC_INDEX_ZIP_PACKS, "true") + "\n"
                + FIX_VEIL_PARALLEL_VANILLA_SHADERS + "=" + props.getProperty(FIX_VEIL_PARALLEL_VANILLA_SHADERS, "true") + "\n"
                + FIX_VEIL_SSBO_MEMORY_QUALIFIERS + "=" + props.getProperty(FIX_VEIL_SSBO_MEMORY_QUALIFIERS, "true") + "\n"
                + FIX_ADDITIONAL_ATTRIBUTES_DEFER_FREEZE + "=" + props.getProperty(FIX_ADDITIONAL_ATTRIBUTES_DEFER_FREEZE, "true") + "\n"
                + FIX_RELIQUARY_FAST_POTION_MAP + "=" + props.getProperty(FIX_RELIQUARY_FAST_POTION_MAP, "true") + "\n"
                + FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR + "=" + props.getProperty(FIX_MULTIPLAYERBOSSES_CONFIG_VALIDATOR, "true") + "\n"
                + FIX_GNKINETICS_FAST_REMAPPER + "=" + props.getProperty(FIX_GNKINETICS_FAST_REMAPPER, "true") + "\n"
                + FIX_GNKINETICS_CUSTOM_COG_VISUAL + "=" + props.getProperty(FIX_GNKINETICS_CUSTOM_COG_VISUAL, "true") + "\n"
                + FIX_APOKINETICS_FAST_UNSOCKETED + "=" + props.getProperty(FIX_APOKINETICS_FAST_UNSOCKETED, "true") + "\n"
                + FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE + "=" + props.getProperty(FIX_VANILLABACKPORT_FAST_EMISSIVE_BAKE, "true") + "\n"
                + FIX_ALEXSMOBS_FAST_MODEL_BAKE + "=" + props.getProperty(FIX_ALEXSMOBS_FAST_MODEL_BAKE, "true") + "\n"
                + FIX_TWILIGHTFOREST_FAST_MODEL_BAKE + "=" + props.getProperty(FIX_TWILIGHTFOREST_FAST_MODEL_BAKE, "true") + "\n"
                + FIX_MEKANISM_FAST_MODEL_BAKE + "=" + props.getProperty(FIX_MEKANISM_FAST_MODEL_BAKE, "true") + "\n"
                + FIX_ALEXSCAVES_FAST_MODEL_BAKE + "=" + props.getProperty(FIX_ALEXSCAVES_FAST_MODEL_BAKE, "true") + "\n"
                + FIX_HOLLOWMARCH_FAST_TRAVELER_OBELISK + "=" + props.getProperty(FIX_HOLLOWMARCH_FAST_TRAVELER_OBELISK, "true") + "\n"
                + FIX_HOLLOWMARCH_FAST_LEVITATION_OBELISK + "=" + props.getProperty(FIX_HOLLOWMARCH_FAST_LEVITATION_OBELISK, "true") + "\n"
                + FIX_SIMPLYMORE_FAST_ITEM_USE + "=" + props.getProperty(FIX_SIMPLYMORE_FAST_ITEM_USE, "true") + "\n"
                + FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO + "=" + props.getProperty(FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO, "true") + "\n"
                + FIX_SPATIAL_GUI_FAST_SHOULD_CAPTURE + "=" + props.getProperty(FIX_SPATIAL_GUI_FAST_SHOULD_CAPTURE, "true") + "\n"
                + FIX_TF_FAST_RAIN_CHECK + "=" + props.getProperty(FIX_TF_FAST_RAIN_CHECK, "true") + "\n"
                + FIX_WHITECAP_SKIP_NON_OCEAN_DIMS + "=" + props.getProperty(FIX_WHITECAP_SKIP_NON_OCEAN_DIMS, "true") + "\n"
                + FIX_ALEXSCAVES_FAST_MOVING_BLOCKS + "=" + props.getProperty(FIX_ALEXSCAVES_FAST_MOVING_BLOCKS, "true") + "\n"
                + FIX_ALEXSCAVES_CACHE_MAGNET_POIS + "=" + props.getProperty(FIX_ALEXSCAVES_CACHE_MAGNET_POIS, "true") + "\n"
                + FIX_SABLE_FAST_EMPTY_ENTITY_GETTER + "=" + props.getProperty(FIX_SABLE_FAST_EMPTY_ENTITY_GETTER, "true") + "\n"
                + FIX_SIMPLYSWORDS_FAST_INCAPACITATED + "=" + props.getProperty(FIX_SIMPLYSWORDS_FAST_INCAPACITATED, "true") + "\n"
                + FIX_SIMPLYSWORDS_FAST_AWAKENING_EMPTY + "=" + props.getProperty(FIX_SIMPLYSWORDS_FAST_AWAKENING_EMPTY, "true") + "\n"
                + FIX_ALEXSCAVES_LOCKFREE_WORLD_SEED + "=" + props.getProperty(FIX_ALEXSCAVES_LOCKFREE_WORLD_SEED, "true") + "\n"
                + FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK + "=" + props.getProperty(FIX_ALEXSCAVES_FAST_STRUCTURE_BIOME_CHECK, "true") + "\n"
                + FIX_TERRABLENDER_LOCKFREE_AREA_CACHE + "=" + props.getProperty(FIX_TERRABLENDER_LOCKFREE_AREA_CACHE, "true") + "\n"
                + FIX_BIOLITH_FAST_BIOME_SEARCH + "=" + props.getProperty(FIX_BIOLITH_FAST_BIOME_SEARCH, "true") + "\n"
                + FIX_TF_CACHE_CONTROLLED_SPAWNS + "=" + props.getProperty(FIX_TF_CACHE_CONTROLLED_SPAWNS, "true") + "\n"
                + FIX_SABLE_FAST_EMPTY_CONTAINER + "=" + props.getProperty(FIX_SABLE_FAST_EMPTY_CONTAINER, "true") + "\n"
                + FIX_CATACLYSM_SPELLBOOKS_SAFE_EFFECT_EVENTS + "=" + props.getProperty(FIX_CATACLYSM_SPELLBOOKS_SAFE_EFFECT_EVENTS, "true") + "\n"
                + FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS + "=" + props.getProperty(FIX_CATACLYSM_SPELLBOOKS_CAP_SPELL_DURATIONS, "true") + "\n"
                + FIX_CREATE_COMPAT_CORE_GLASS_SHARD_SILK_TOUCH + "=" + props.getProperty(FIX_CREATE_COMPAT_CORE_GLASS_SHARD_SILK_TOUCH, "true") + "\n"
                + FIX_FTBCHUNKS_ALLOW_OWN_YAGM_GRAVE + "=" + props.getProperty(FIX_FTBCHUNKS_ALLOW_OWN_YAGM_GRAVE, "true") + "\n"
                + FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING + "=" + props.getProperty(FIX_LOOTBEAMS_OPTIMIZE_ITEM_RENDERING, "true") + "\n"
                + FIX_APOTHEOSIS_AVOID_ITEM_ATTACHMENT_CHURN + "=" + props.getProperty(FIX_APOTHEOSIS_AVOID_ITEM_ATTACHMENT_CHURN, "true") + "\n"
                + FIX_WHITECAP_FAST_ENTITY_BOB + "=" + props.getProperty(FIX_WHITECAP_FAST_ENTITY_BOB, "true") + "\n"
                + FIX_LEAKY_CLEAR_STALE_ITEM_REFS + "=" + props.getProperty(FIX_LEAKY_CLEAR_STALE_ITEM_REFS, "true") + "\n"
                + FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT + "=" + props.getProperty(FIX_MERIDIAN_LIVE_STRUCTURE_PLACEMENT, "true") + "\n"
                + FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET + "=" + props.getProperty(FIX_MERIDIAN_RAISE_VIRTUAL_BLOCK_BUDGET, "true") + "\n"
                + FIX_MERIDIAN_TREE_PILLAR_FIX + "=" + props.getProperty(FIX_MERIDIAN_TREE_PILLAR_FIX, "true") + "\n"
                + FIX_MERIDIAN_AQUIFER_VOID_GUARD + "=" + props.getProperty(FIX_MERIDIAN_AQUIFER_VOID_GUARD, "true") + "\n"
                + FIX_MERIDIAN_ASYNC_LOGIN_SYNC + "=" + props.getProperty(FIX_MERIDIAN_ASYNC_LOGIN_SYNC, "true") + "\n"
                + FIX_MERIDIAN_IMPOSTER_CARVING_MASK + "=" + props.getProperty(FIX_MERIDIAN_IMPOSTER_CARVING_MASK, "true") + "\n"
                + FIX_MERIDIAN_MAP_EXPORT_GUARD + "=" + props.getProperty(FIX_MERIDIAN_MAP_EXPORT_GUARD, "true") + "\n"
                + FIX_MINECRAFT_NO_CHUNKLOAD_MAP_PREVIEW + "=" + props.getProperty(FIX_MINECRAFT_NO_CHUNKLOAD_MAP_PREVIEW, "true") + "\n"
                + FIX_IRONSSPELLBOOKS_REUSE_EMPTY_SYNCED_DATA + "=" + props.getProperty(FIX_IRONSSPELLBOOKS_REUSE_EMPTY_SYNCED_DATA, "true") + "\n"
                + FIX_PLACEBO_THREADSAFE_POTION_MIXES + "=" + props.getProperty(FIX_PLACEBO_THREADSAFE_POTION_MIXES, "true") + "\n"
                + FIX_ALEXSCAVES_BIOME_HOLDER_RESET + "=" + props.getProperty(FIX_ALEXSCAVES_BIOME_HOLDER_RESET, "true") + "\n"
                + FIX_HEALTHBARS_BATCH_LEVEL_TEXT + "=" + props.getProperty(FIX_HEALTHBARS_BATCH_LEVEL_TEXT, "true") + "\n"
                + FIX_SIMPLYMORE_CACHE_STATUS_EFFECT_HOLDERS + "=" + props.getProperty(FIX_SIMPLYMORE_CACHE_STATUS_EFFECT_HOLDERS, "true") + "\n"
                + FIX_SHINE_CLEAR_UNIFORM_CACHE_ON_RELOAD + "=" + props.getProperty(FIX_SHINE_CLEAR_UNIFORM_CACHE_ON_RELOAD, "true") + "\n"
                + FIX_LIONFISHAPI_NONBLOCKING_FLUID_COLLISION + "=" + props.getProperty(FIX_LIONFISHAPI_NONBLOCKING_FLUID_COLLISION, "true") + "\n"
                + FIX_RELICS_NONBLOCKING_FLUID_COLLISION + "=" + props.getProperty(FIX_RELICS_NONBLOCKING_FLUID_COLLISION, "true") + "\n"
                + FIX_PUNCHY_SKIP_ARM_CAPTURE_RENDER + "=" + props.getProperty(FIX_PUNCHY_SKIP_ARM_CAPTURE_RENDER, "true") + "\n"
                + FIX_PUNCHY_CACHE_BLACKLIST_CHECKS + "=" + props.getProperty(FIX_PUNCHY_CACHE_BLACKLIST_CHECKS, "true") + "\n"
                + FIX_JEI_LEGACY_COOKING_CATEGORY_EXTRAS + "=" + props.getProperty(FIX_JEI_LEGACY_COOKING_CATEGORY_EXTRAS, "true") + "\n";
        try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }
}
