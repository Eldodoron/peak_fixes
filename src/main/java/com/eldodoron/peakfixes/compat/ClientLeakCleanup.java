package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Client-only NeoForge event listener that clears retained {@code ClientLevel} and
 * {@code LocalPlayer} references on dimension changes and disconnect.
 */
public final class ClientLeakCleanup {
    private static boolean punchyEnabled;
    private static boolean dhEnabled;
    private static boolean mowzieEnabled;
    private static boolean tnmEnabled;
    private static boolean perceptionEnabled;
    private static boolean emfCompatEnabled;
    private static boolean remnantAltarEnabled;
    private static boolean createSkyEnabled;
    private static boolean visualityEnabled;

    private ClientLeakCleanup() {}

    public static void register() {
        ModList mods = ModList.get();
        punchyEnabled = mods.isLoaded("punchy") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK);
        dhEnabled = mods.isLoaded("distanthorizons") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK);
        mowzieEnabled = mods.isLoaded("mowziesmobs") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK);
        tnmEnabled = mods.isLoaded("touch_n_motion") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_TNM_ENTITY_STATES_LEAK);
        perceptionEnabled = mods.isLoaded("perception") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PERCEPTION_SHAKE_LEAK);
        emfCompatEnabled = mods.isLoaded("emf_compat_core") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_EMF_COMPAT_RIDE_LEAK);
        remnantAltarEnabled = mods.isLoaded("remnant_bosses") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_REMNANT_CACHE_ALTAR_GUIDE);
        createSkyEnabled = mods.isLoaded("createsky") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_CREATESKY_FAST_SURFACE_SCAN);
        visualityEnabled = mods.isLoaded("visuality") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_VISUALITY_CACHE_BLOCK_EMITTERS);

        if (punchyEnabled || dhEnabled || mowzieEnabled || tnmEnabled || perceptionEnabled || emfCompatEnabled
                || remnantAltarEnabled || createSkyEnabled || visualityEnabled) {
            NeoForge.EVENT_BUS.register(ClientLeakCleanup.class);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!(event.getLevel() instanceof ClientLevel unloaded)) {
            return;
        }
        if (punchyEnabled) {
            PunchyArmLooksCleaner.clearDrawRefs();
        }
        if (dhEnabled) {
            DhClientLeakCleaner.onClientLevelUnload(unloaded);
        }
        if (mowzieEnabled) {
            MowzieAnimatorTracker.clearForLevel(unloaded);
        }
        if (tnmEnabled) {
            RemainingClientLeakCleaners.clearTouchNMotionStates();
        }
        if (perceptionEnabled) {
            RemainingClientLeakCleaners.clearPerceptionShakesForLevel(unloaded);
        }
        if (emfCompatEnabled) {
            RemainingClientLeakCleaners.clearEmfRidesForLevel(unloaded);
        }
        if (remnantAltarEnabled) {
            AltarGuideCache.clear();
        }
        if (createSkyEnabled) {
            CreateSkyCache.invalidate();
        }
        if (visualityEnabled) {
            VisualityCache.invalidate();
        }
    }

    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        if (punchyEnabled) {
            PunchyArmLooksCleaner.clearDrawRefs();
        }
        if (tnmEnabled) {
            RemainingClientLeakCleaners.clearTouchNMotionStates();
        }
        if (perceptionEnabled) {
            RemainingClientLeakCleaners.clearPerceptionShakesForPlayer(event.getOldPlayer());
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (punchyEnabled) {
            PunchyArmLooksCleaner.clearDrawRefs();
        }
        if (dhEnabled) {
            DhClientLeakCleaner.onClientLogout();
        }
        if (mowzieEnabled) {
            MowzieAnimatorTracker.clearAll();
        }
        if (tnmEnabled) {
            RemainingClientLeakCleaners.clearTouchNMotionStates();
        }
        if (perceptionEnabled) {
            RemainingClientLeakCleaners.clearAllPerceptionShakes();
        }
        if (emfCompatEnabled) {
            RemainingClientLeakCleaners.clearAllEmfRides();
        }
        if (remnantAltarEnabled) {
            AltarGuideCache.clear();
        }
        if (createSkyEnabled) {
            CreateSkyCache.invalidate();
        }
        if (visualityEnabled) {
            VisualityCache.invalidate();
        }
    }
}
