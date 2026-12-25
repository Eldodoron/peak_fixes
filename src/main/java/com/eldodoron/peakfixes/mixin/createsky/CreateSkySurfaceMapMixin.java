package com.eldodoron.peakfixes.mixin.createsky;

import com.eldodoron.peakfixes.compat.CreateSkyCache;
import it.unimi.dsi.fastutil.objects.Reference2ByteOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.FloatBuffer;
import java.util.Arrays;

/**
 * Optimizes Create: Sky's {@code SurfaceMap} by caching {@code BlockState} tag/motion checks
 * per state reference, skipping redundant unknown-chunk texture uploads, and spacing out
 * background rescan refreshes.
 */
@Mixin(targets = "com.createsky.client.SurfaceMap", remap = false)
public abstract class CreateSkySurfaceMapMixin {
    private static final float PEAK_FIXES_UNKNOWN = -1000000.0f;

    @Shadow
    private int texture;

    @Shadow
    @Final
    private long[] stored;

    @Shadow
    private int cursor;

    @Shadow
    @Final
    private FloatBuffer column;

    @Shadow
    @Final
    private BlockPos.MutableBlockPos pos;

    @Shadow
    private static int slot(int cx, int cz) {
        throw new AssertionError();
    }

    @Shadow
    private void upload(int x, int y, int width, int height, FloatBuffer data) {
        throw new AssertionError();
    }

    @Unique
    private final boolean[] peakFixes$slotUnknown = new boolean[1024];

    @Unique
    private Reference2ByteOpenHashMap<BlockState> peakFixes$stopCache;

    @Unique
    private int peakFixes$seenEpoch = -1;

    @Unique
    private int peakFixes$refreshTick = 0;

    @Inject(method = "fillUnknown", at = @At("TAIL"), remap = false)
    private void peakFixes$markAllSlotsUnknown(CallbackInfo ci) {
        Arrays.fill(this.peakFixes$slotUnknown, true);
    }

    @Inject(method = "reset", at = @At("HEAD"), remap = false)
    private void peakFixes$onReset(CallbackInfo ci) {
        if (this.peakFixes$stopCache != null) {
            this.peakFixes$stopCache.clear();
        }
        Arrays.fill(this.peakFixes$slotUnknown, true);
    }

    @Inject(method = "update", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$fastUpdate(ClientLevel level, double camX, double camZ, CallbackInfo ci) {
        if (this.texture == 0) {
            return;
        }

        int centerX = Mth.floor(camX) >> 4;
        int centerZ = Mth.floor(camZ) >> 4;
        int budget = 10;

        for (int dz = -16; dz < 16 && budget > 0; dz++) {
            for (int dx = -16; dx < 16 && budget > 0; dx++) {
                int cx = centerX + dx;
                int cz = centerZ + dz;
                int s = slot(cx, cz);
                if (this.stored[s] != ChunkPos.asLong(cx, cz)) {
                    this.peakFixes$fastScan(level, cx, cz, s);
                    budget--;
                }
            }
        }

        if (budget > 0 && (++this.peakFixes$refreshTick & 3) == 0) {
            this.cursor = (this.cursor + 1) % 1024;
            int rx = centerX - 16 + (this.cursor % 32);
            int rz = centerZ - 16 + (this.cursor / 32);
            this.peakFixes$fastScan(level, rx, rz, slot(rx, rz));
        }

        ci.cancel();
    }

    @Inject(method = "scan", at = @At("HEAD"), cancellable = true, remap = false)
    private void peakFixes$redirectScan(ClientLevel level, int cx, int cz, int slot, CallbackInfo ci) {
        this.peakFixes$fastScan(level, cx, cz, slot);
        ci.cancel();
    }

    @Unique
    private void peakFixes$fastScan(ClientLevel level, int cx, int cz, int slot) {
        this.stored[slot] = ChunkPos.asLong(cx, cz);
        LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);

        if (chunk == null) {
            if (this.peakFixes$slotUnknown[slot]) {
                return;
            }
            this.column.clear();
            for (int i = 0; i < 256; i++) {
                this.column.put(PEAK_FIXES_UNKNOWN);
            }
            this.column.flip();
            this.upload((cx & 31) * 16, (cz & 31) * 16, 16, 16, this.column);
            this.peakFixes$slotUnknown[slot] = true;
            return;
        }

        int epoch = CreateSkyCache.getEpoch();
        if (this.peakFixes$stopCache == null) {
            this.peakFixes$stopCache = new Reference2ByteOpenHashMap<>(256);
            this.peakFixes$stopCache.defaultReturnValue((byte) -1);
            this.peakFixes$seenEpoch = epoch;
        } else if (this.peakFixes$seenEpoch != epoch) {
            this.peakFixes$stopCache.clear();
            this.peakFixes$seenEpoch = epoch;
        }

        int minY = level.getMinBuildHeight();
        this.column.clear();

        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                while (y > minY) {
                    BlockState state = chunk.getBlockState(this.pos.set(x, y, z));
                    if (this.peakFixes$stopsRay(state)) {
                        break;
                    }
                    y--;
                }
                this.column.put((float) (y + 1));
            }
        }

        this.column.flip();
        this.upload((cx & 31) * 16, (cz & 31) * 16, 16, 16, this.column);
        this.peakFixes$slotUnknown[slot] = false;
    }

    @Unique
    private boolean peakFixes$stopsRay(BlockState state) {
        byte cached = this.peakFixes$stopCache.getByte(state);
        if (cached >= 0) {
            return cached == 1;
        }
        boolean stop = !state.is(BlockTags.LEAVES) && (state.blocksMotion() || !state.getFluidState().isEmpty());
        this.peakFixes$stopCache.put(state, stop ? (byte) 1 : (byte) 0);
        return stop;
    }
}
