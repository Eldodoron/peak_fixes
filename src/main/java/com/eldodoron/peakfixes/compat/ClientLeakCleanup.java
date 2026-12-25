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

    private ClientLeakCleanup() {}

    public static void register() {
        ModList mods = ModList.get();
        punchyEnabled = mods.isLoaded("punchy") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_PUNCHY_ARM_LOOKS_LEAK);
        dhEnabled = mods.isLoaded("distanthorizons") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_DH_CLIENT_LEVEL_LEAK);
        mowzieEnabled = mods.isLoaded("mowziesmobs") && PeakFixesConfig.isEnabled(PeakFixesConfig.FIX_MOWZIE_ANIMATOR_LEAK);

        if (punchyEnabled || dhEnabled || mowzieEnabled) {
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
    }

    @SubscribeEvent
    public static void onClientPlayerClone(ClientPlayerNetworkEvent.Clone event) {
        if (punchyEnabled) {
            PunchyArmLooksCleaner.clearDrawRefs();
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
    }
}
