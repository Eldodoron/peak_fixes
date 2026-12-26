package com.eldodoron.peakfixes.mixin.sophisticatedbackpacks;

import com.eldodoron.peakfixes.compat.SophisticatedBackpacksRenderCache;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;
import java.util.function.Supplier;

/**
 * Caches deserialized {@code BackpackRenderInfo} objects by immutable {@code RENDER_INFO_TAG}
 * component value so hotbar, entity, and inventory rendering skips repeated deserialization.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo", remap = false)
public abstract class SophisticatedBackpacksRenderInfoMixin {
    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$failed = false;

    @Unique
    private static DataComponentType<?> peakFixes$renderInfoTag;

    @Unique
    private static final ThreadLocal<Object> peakFixes$pendingKey = new ThreadLocal<>();

    @Inject(method = "fromPhysicalStack", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$lookupCached(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        if (peakFixes$failed || stack == null) {
            return;
        }
        if (!peakFixes$resolved && !peakFixes$resolve()) {
            return;
        }
        Object raw = stack.get(peakFixes$renderInfoTag);
        Object key = raw != null ? raw : SophisticatedBackpacksRenderCache.NULL_KEY;
        Object cached = SophisticatedBackpacksRenderCache.get(key);
        if (cached != null) {
            peakFixes$pendingKey.remove();
            cir.setReturnValue(cached);
            return;
        }
        peakFixes$pendingKey.set(key);
    }

    @Inject(method = "fromPhysicalStack", at = @At("RETURN"), remap = false)
    private static void peakFixes$storeCached(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        Object key = peakFixes$pendingKey.get();
        if (key == null) {
            return;
        }
        peakFixes$pendingKey.remove();
        Object result = cir.getReturnValue();
        if (result != null) {
            SophisticatedBackpacksRenderCache.put(key, result);
        }
    }

    @Unique
    private static synchronized boolean peakFixes$resolve() {
        if (peakFixes$resolved) {
            return true;
        }
        if (peakFixes$failed) {
            return false;
        }
        try {
            Class<?> cls = Class.forName("net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents");
            Field f = cls.getField("RENDER_INFO_TAG");
            Object supplierObj = f.get(null);
            if (supplierObj instanceof Supplier<?> sup && sup.get() instanceof DataComponentType<?> dct) {
                peakFixes$renderInfoTag = dct;
                peakFixes$resolved = true;
                return true;
            }
            peakFixes$failed = true;
            return false;
        } catch (Throwable t) {
            peakFixes$failed = true;
            return false;
        }
    }
}
