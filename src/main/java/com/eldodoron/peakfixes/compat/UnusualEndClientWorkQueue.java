package com.eldodoron.peakfixes.compat;

import com.eldodoron.peakfixes.PeakFixesConfig;
import com.eldodoron.peakfixes.PeakFixesMixinPlugin;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Client-side work queue for Unusual End procedures that call {@code UnusualEnd.queueServerWork}
 * from the client render thread, preventing off-thread {@code ClientLevel} access crashes on the
 * integrated server thread (for example under C2ME strict random access checks).
 */
public final class UnusualEndClientWorkQueue {
    private static final Logger LOGGER = LoggerFactory.getLogger("PEAK Fixes");
    private static final Queue<WorkItem> CLIENT_QUEUE = new ConcurrentLinkedQueue<>();

    private static final class WorkItem {
        final Runnable action;
        int ticksRemaining;

        WorkItem(Runnable action, int ticksRemaining) {
            this.action = action;
            this.ticksRemaining = ticksRemaining;
        }
    }

    private UnusualEndClientWorkQueue() {}

    public static void register() {
        if (PeakFixesMixinPlugin.isConfigPatchApplied(PeakFixesConfig.FIX_UNUSUALEND_SAFE_WORK_QUEUE)) {
            NeoForge.EVENT_BUS.register(UnusualEndClientWorkQueue.class);
        }
    }

    public static boolean isClientRenderThread() {
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.isSameThread();
    }

    public static void enqueue(int waitTicks, Runnable action) {
        if (action == null) {
            return;
        }
        CLIENT_QUEUE.add(new WorkItem(action, waitTicks));
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        if (CLIENT_QUEUE.isEmpty()) {
            return;
        }
        List<WorkItem> requeue = new ArrayList<>();
        WorkItem item;
        while ((item = CLIENT_QUEUE.poll()) != null) {
            item.ticksRemaining--;
            if (item.ticksRemaining <= 0) {
                try {
                    item.action.run();
                } catch (Throwable t) {
                    LOGGER.warn("[PEAK Fixes] Suppressed error in client-queued Unusual End task: {}", t.toString());
                }
            } else {
                requeue.add(item);
            }
        }
        if (!requeue.isEmpty()) {
            CLIENT_QUEUE.addAll(requeue);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide() && !CLIENT_QUEUE.isEmpty()) {
            int dropped = CLIENT_QUEUE.size();
            CLIENT_QUEUE.clear();
            LOGGER.info("[PEAK Fixes] Cleared {} queued client-side Unusual End task(s) on level unload.", dropped);
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (!CLIENT_QUEUE.isEmpty()) {
            int dropped = CLIENT_QUEUE.size();
            CLIENT_QUEUE.clear();
            LOGGER.info("[PEAK Fixes] Cleared {} queued client-side Unusual End task(s) on logout.", dropped);
        }
    }
}
