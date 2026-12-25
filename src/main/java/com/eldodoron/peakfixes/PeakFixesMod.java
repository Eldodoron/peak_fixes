package com.eldodoron.peakfixes;

import com.eldodoron.peakfixes.compat.SimplySwordsTracker;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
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

        LOGGER.info("[PEAK Fixes] Initialized (shine.lock_free_version={}, shine.skip_when_bloom_disabled={}, dh.fast_chunk_pos_hash={}, dh.o1_priority_queue_size={}, dh.throttle_queue_spin={}, punchy.boot_dedup={}, punchy.cache_resource_scans={}, simplyswords.fast_hivemind_check={}).",
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SHINE_LOCK_FREE_VERSION),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SHINE_SKIP_DISABLED_BLOOM),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_FAST_HASH),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_O1_QUEUE_SIZE),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_THROTTLE_QUEUE_SPIN),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_BOOT_DEDUP),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_CACHE_RESOURCE_SCANS),
                PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND));
    }
}
