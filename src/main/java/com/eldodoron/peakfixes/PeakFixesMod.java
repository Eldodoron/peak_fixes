package com.eldodoron.peakfixes;

import com.eldodoron.peakfixes.compat.ClientLeakCleanup;
import com.eldodoron.peakfixes.compat.SimplySwordsTracker;
import com.eldodoron.peakfixes.compat.UnusualEndClientWorkQueue;
import com.eldodoron.peakfixes.guard.AsmTargetVerifier;
import net.neoforged.api.distmarker.Dist;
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
        AsmTargetVerifier.clearCache();

        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_SIMPLYSWORDS_HIVEMIND)) {
            NeoForge.EVENT_BUS.register(SimplySwordsTracker.class);
            LOGGER.info("[PEAK Fixes] Registered Simply Swords Hivemind bee tracker.");
        }

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientLeakCleanup.register();
            UnusualEndClientWorkQueue.register();
        }

        LOGGER.info("[PEAK Fixes] Initialized ({}).", PeakFixesMixinPlugin.formatStartupSummary());
    }
}
