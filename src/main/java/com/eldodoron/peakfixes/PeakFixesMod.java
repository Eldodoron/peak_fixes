package com.eldodoron.peakfixes;

import com.eldodoron.peakfixes.compat.ClientLeakCleanup;
import com.eldodoron.peakfixes.compat.SimplySwordsTracker;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PeakFixesMod.MOD_ID)
public class PeakFixesMod {
    public static final String MOD_ID = "peak_fixes";
    public static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    public PeakFixesMod() {
        PeakFixesConfig.load();

        if (ModList.get().isLoaded("simplyswords") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND)) {
            NeoForge.EVENT_BUS.register(SimplySwordsTracker.class);
            LOGGER.info("[PEAK Fixes] Registered Simply Swords Hivemind bee tracker.");
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientLeakCleanup.register();
        }

        LOGGER.info("[PEAK Fixes] Initialized (shine.lock_free_version={}, shine.skip_when_bloom_disabled={}, dh.fast_chunk_pos_hash={}, dh.o1_priority_queue_size={}, dh.throttle_queue_spin={}, dh.fix_client_level_leak={}, punchy.boot_dedup={}, punchy.cache_resource_scans={}, punchy.fix_arm_looks_leak={}, simplyswords.fast_hivemind_check={}, sable.skip_empty_physics={}, mowziesmobs.fix_animator_leak={}, hollowmarch.fast_blessing_check={}, hollowmarch.fast_sea_obelisk_check={}, twilightforest.skip_unarmored_travellers_gear={}, caelus.skip_empty_chest_mobs={}, touch_n_motion.fix_entity_states_leak={}, perception.fix_shake_leak={}, emf_compat_core.fix_sublevel_height_leak={}, remnant_bosses.cache_altar_guide={}, createsky.fast_surface_scan={}, fancymenu.throttle_seamless_capture={}, cosycritters.fast_moth_check={}, visuality.cache_block_emitters={}, spatial_gui.skip_absent_essential_stackwalk={}, curios.cache_item_lookup_keys={}, northstar.skip_duplicate_punchy_arm={}, flywheel.fix_stale_level_leak={}, immersiveengineering.fix_client_wire_network_leak={}, fancymenu.fix_widget_cache_leak={}, sophisticatedcore.fix_linker_diagnostics_leak={}, sounds.fix_static_slot_leak={}).",
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SHINE_LOCK_FREE_VERSION),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SHINE_SKIP_DISABLED_BLOOM),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_FAST_HASH),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_O1_QUEUE_SIZE),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_THROTTLE_QUEUE_SPIN),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_BOOT_DEDUP),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_CACHE_RESOURCE_SCANS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SABLE_SKIP_EMPTY_PHYSICS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_HOLLOWMARCH_FAST_BLESSING),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_HOLLOWMARCH_FAST_SEA_OBELISK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_TF_SKIP_UNARMORED_TRAVELLERS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_CAELUS_SKIP_EMPTY_CHEST_MOBS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_TNM_ENTITY_STATES_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PERCEPTION_SHAKE_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_EMF_COMPAT_RIDE_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_REMNANT_CACHE_ALTAR_GUIDE),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_CREATESKY_FAST_SURFACE_SCAN),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_FANCYMENU_THROTTLE_SEAMLESS_CAPTURE),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_COSYCRITTERS_FAST_MOTH_CHECK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_VISUALITY_CACHE_BLOCK_EMITTERS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SPATIAL_GUI_SKIP_ESSENTIAL_STACKWALK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_CURIOS_CACHE_ITEM_LOOKUP_KEYS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_NORTHSTAR_SKIP_DUPLICATE_PUNCHY_ARM),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_FLYWHEEL_STALE_LEVEL_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_IE_WIRE_NETWORK_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_FANCYMENU_WIDGET_CACHE_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SOPHISTICATED_CORE_LINKER_LEAK),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SOUNDS_SLOT_LEAK));
    }
}
