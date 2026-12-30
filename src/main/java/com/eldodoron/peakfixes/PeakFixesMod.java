package com.eldodoron.peakfixes;

import com.eldodoron.peakfixes.compat.AlexsCavesBiomeHolderGuard;
import com.eldodoron.peakfixes.compat.AlexsCavesMagnetCache;
import com.eldodoron.peakfixes.compat.AlexsCavesMovingBlockTracker;
import com.eldodoron.peakfixes.compat.ClientLeakCleanup;
import com.eldodoron.peakfixes.compat.GnKineticsVisualCompat;
import com.eldodoron.peakfixes.compat.LeakyItemLeakCleaner;
import com.eldodoron.peakfixes.compat.SimplySwordsTracker;
import com.eldodoron.peakfixes.compat.TwilightForestSpawnCache;
import com.eldodoron.peakfixes.compat.UnusualEndClientWorkQueue;
import com.eldodoron.peakfixes.guard.AsmTargetVerifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PeakFixesMod.MOD_ID)
public class PeakFixesMod {
    public static final String MOD_ID = "peak_fixes";
    public static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");

    public PeakFixesMod(IEventBus modEventBus) {
        PeakFixesConfig.load();
        AsmTargetVerifier.clearCache();

        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND)) {
            NeoForge.EVENT_BUS.register(SimplySwordsTracker.class);
            LOGGER.info("[PEAK Fixes] Registered Simply Swords Hivemind bee tracker.");
        }

        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_ALEXSCAVES_FAST_MOVING_BLOCKS)) {
            AlexsCavesMovingBlockTracker.register();
        }

        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_ALEXSCAVES_CACHE_MAGNET_POIS)) {
            AlexsCavesMagnetCache.register();
            LOGGER.info("[PEAK Fixes] Registered Alex's Caves magnet POI cache.");
        }

        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_TF_CACHE_CONTROLLED_SPAWNS)) {
            TwilightForestSpawnCache.register();
            LOGGER.info("[PEAK Fixes] Registered Twilight Forest ControlledSpawns chunk cache.");
        }

        LeakyItemLeakCleaner.register();
        AlexsCavesBiomeHolderGuard.register();

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientLeakCleanup.register();
            UnusualEndClientWorkQueue.register();
            GnKineticsVisualCompat.register(modEventBus);
        }

        LOGGER.info("[PEAK Fixes] Initialized ({}).", PeakFixesMixinPlugin.formatStartupSummary());
    }
}
