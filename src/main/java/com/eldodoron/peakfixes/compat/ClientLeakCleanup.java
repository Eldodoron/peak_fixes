package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import com.eldodoron.peakfixes.PeakFixesMixinPlugin;
import com.eldodoron.peakfixes.PeakFixesMod;
import com.eldodoron.peakfixes.guard.ModVersionRange;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Client-only NeoForge event listener that clears retained {@code ClientLevel} and
 * {@code LocalPlayer} references on dimension changes and disconnect.
 */
public final class ClientLeakCleanup {
    private static final ModVersionRange SOPHISTICATED_CORE_RANGE = ModVersionRange.below("1.5.51");

    private static boolean punchyEnabled;
    private static boolean dhEnabled;
    private static boolean mowzieEnabled;
    private static boolean citadelEnabled;
    private static boolean bossRenderersEnabled;
    private static boolean tnmEnabled;
    private static boolean perceptionEnabled;
    private static boolean emfCompatEnabled;
    private static boolean flywheelEnabled;
    private static boolean ieEnabled;
    private static boolean fancymenuWidgetLeakEnabled;
    private static boolean sophisticatedCoreEnabled;
    private static boolean soundsEnabled;
    private static boolean remnantAltarEnabled;
    private static boolean createSkyEnabled;
    private static boolean visualityEnabled;
    private static boolean sbRenderCacheEnabled;
    private static boolean whitecapBobEnabled;

    private static volatile int postUnloadSweepTicks = 0;

    private ClientLeakCleanup() {}

    public static void register() {
        ModList mods = ModList.get();
        punchyEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK);
        dhEnabled = mods.isLoaded("distanthorizons") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK);
        mowzieEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK);
        citadelEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_CITADEL_ANIMATOR_LEAK);
        bossRenderersEnabled = (mods.isLoaded("cataclysm") || mods.isLoaded("mowziesmobs") || mods.isLoaded("bosses_of_mass_destruction") || mods.isLoaded("lootbeams"))
                && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_BOSS_RENDERER_LEAKS);
        tnmEnabled = mods.isLoaded("touch_n_motion") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_TNM_ENTITY_STATES_LEAK);
        perceptionEnabled = mods.isLoaded("perception") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PERCEPTION_SHAKE_LEAK);
        emfCompatEnabled = mods.isLoaded("emf_compat_core") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_EMF_COMPAT_RIDE_LEAK);
        flywheelEnabled = mods.isLoaded("flywheel") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_FLYWHEEL_STALE_LEVEL_LEAK);
        ieEnabled = mods.isLoaded("immersiveengineering") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_IE_WIRE_NETWORK_LEAK);
        fancymenuWidgetLeakEnabled = mods.isLoaded("fancymenu") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_FANCYMENU_WIDGET_CACHE_LEAK);
        if (mods.isLoaded("sophisticatedcore") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SOPHISTICATED_CORE_LINKER_LEAK)) {
            if (ModVersionRange.isLoadedModInRange("sophisticatedcore", SOPHISTICATED_CORE_RANGE)) {
                sophisticatedCoreEnabled = true;
            } else {
                String scVersion = ModVersionRange.getLoadedModVersion("sophisticatedcore");
                PeakFixesMod.LOGGER.info("[PEAK Fixes] Skipping Sophisticated Core cleaner (mod 'sophisticatedcore' v{} outside supported range {}; fixed upstream).",
                        scVersion, SOPHISTICATED_CORE_RANGE);
                sophisticatedCoreEnabled = false;
            }
        }
        soundsEnabled = mods.isLoaded("sounds") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_SOUNDS_SLOT_LEAK);
        remnantAltarEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_REMNANT_CACHE_ALTAR_GUIDE);
        createSkyEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_CREATESKY_FAST_SURFACE_SCAN);
        visualityEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_VISUALITY_CACHE_BLOCK_EMITTERS);
        sbRenderCacheEnabled = PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_SOPHISTICATED_BACKPACKS_CACHE_RENDER_INFO);
        whitecapBobEnabled = mods.isLoaded("whitecap") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_WHITECAP_FAST_ENTITY_BOB);

        if (punchyEnabled || dhEnabled || mowzieEnabled || citadelEnabled || bossRenderersEnabled || tnmEnabled || perceptionEnabled || emfCompatEnabled
                || flywheelEnabled || ieEnabled || fancymenuWidgetLeakEnabled
                || sophisticatedCoreEnabled || soundsEnabled
                || remnantAltarEnabled || createSkyEnabled || visualityEnabled || sbRenderCacheEnabled || whitecapBobEnabled) {
            NeoForge.EVENT_BUS.register(ClientLeakCleanup.class);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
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
        if (citadelEnabled) {
            CitadelAnimatorTracker.clearForLevel(unloaded);
            postUnloadSweepTicks = 60;
        }
        if (bossRenderersEnabled) {
            BossRendererLeakCleaner.clearForLevel(unloaded);
            postUnloadSweepTicks = 60;
        }
        if (tnmEnabled) {
            RemainingClientLeakCleaners.clearTouchNMotionStates();
        }
        if (perceptionEnabled) {
            RemainingClientLeakCleaners.clearPerceptionShakesForLevel(unloaded);
        }
        if (emfCompatEnabled) {
            RemainingClientLeakCleaners.clearEmfRidesForLevel(unloaded);
            postUnloadSweepTicks = 60;
        }
        if (flywheelEnabled) {
            RemainingClientLeakCleaners.clearFlywheelForLevel(unloaded);
            postUnloadSweepTicks = 60;
        }
        if (ieEnabled) {
            RemainingClientLeakCleaners.clearIeClientWireNetwork(unloaded);
        }
        if (fancymenuWidgetLeakEnabled) {
            RemainingClientLeakCleaners.clearFancyMenuStaleWidgetCaches();
        }
        if (sophisticatedCoreEnabled) {
            RemainingClientLeakCleaners.clearSophisticatedCoreLinkerDiagnostics();
        }
        if (soundsEnabled) {
            RemainingClientLeakCleaners.clearSoundsStaticSlots();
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
        if (sbRenderCacheEnabled) {
            SophisticatedBackpacksRenderCache.clear();
        }
        if (whitecapBobEnabled) {
            WhitecapEntityBobCleaner.clearRamps();
        }
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        if (postUnloadSweepTicks <= 0) {
            return;
        }
        int remaining = --postUnloadSweepTicks;
        if (remaining == 59 || remaining == 40 || remaining == 0) {
            ClientLevel active = Minecraft.getInstance().level;
            if (flywheelEnabled) {
                RemainingClientLeakCleaners.sweepStaleFlywheelClientLevels(active);
            }
            if (emfCompatEnabled) {
                RemainingClientLeakCleaners.sweepStaleEmfRides(active);
            }
            if (citadelEnabled) {
                CitadelAnimatorTracker.sweepStaleLevels(active);
            }
            if (bossRenderersEnabled) {
                BossRendererLeakCleaner.sweepStaleLevels(active);
            }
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
        if (fancymenuWidgetLeakEnabled) {
            RemainingClientLeakCleaners.clearFancyMenuStaleWidgetCaches();
        }
        if (sophisticatedCoreEnabled) {
            RemainingClientLeakCleaners.clearSophisticatedCoreLinkerDiagnostics();
        }
        if (soundsEnabled) {
            RemainingClientLeakCleaners.clearSoundsStaticSlots();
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
        if (citadelEnabled) {
            CitadelAnimatorTracker.clearAll();
        }
        if (bossRenderersEnabled) {
            BossRendererLeakCleaner.clearAll();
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
        if (ieEnabled) {
            RemainingClientLeakCleaners.clearIeClientWireNetwork(null);
        }
        if (fancymenuWidgetLeakEnabled) {
            RemainingClientLeakCleaners.clearFancyMenuStaleWidgetCaches();
        }
        if (sophisticatedCoreEnabled) {
            RemainingClientLeakCleaners.clearSophisticatedCoreLinkerDiagnostics();
        }
        if (soundsEnabled) {
            RemainingClientLeakCleaners.clearSoundsStaticSlots();
        }
        if (flywheelEnabled) {
            postUnloadSweepTicks = 60;
            RemainingClientLeakCleaners.sweepStaleFlywheelClientLevels(null);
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
        if (sbRenderCacheEnabled) {
            SophisticatedBackpacksRenderCache.clear();
        }
        if (whitecapBobEnabled) {
            WhitecapEntityBobCleaner.clearRamps();
        }
    }
}
