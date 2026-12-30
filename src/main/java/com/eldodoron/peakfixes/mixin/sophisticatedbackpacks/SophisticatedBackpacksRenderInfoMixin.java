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
import java.util.ArrayDeque;
import java.util.function.Supplier;

/**
 * Caches deserialized {@code BackpackRenderInfo} objects by immutable {@code RENDER_INFO_TAG}
 * component value so hotbar, entity, and inventory rendering skips repeated deserialization.
 * Clears the cached instance's {@code backpack} supplier so no strong {@link ItemStack}
 * reference is retained, and skips caching unmigrated backpacks lacking {@code RENDER_INFO_TAG}.
 */
@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo", remap = false)
public abstract class SophisticatedBackpacksRenderInfoMixin {
    @Unique
    private static final Supplier<ItemStack> peakFixes$EMPTY_STACK_SUPPLIER = () -> ItemStack.EMPTY;

    @Unique
    private static volatile boolean peakFixes$resolved = false;

    @Unique
    private static volatile boolean peakFixes$failed = false;

    @Unique
    private static DataComponentType<?> peakFixes$renderInfoTag;

    @Unique
    private static Field peakFixes$backpackField;

    @Unique
    private static final ThreadLocal<ArrayDeque<Object>> peakFixes$pendingKeys = new ThreadLocal<>();

    @Inject(method = "fromPhysicalStack", at = @At("HEAD"), cancellable = true, remap = false)
    private static void peakFixes$lookupCached(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        if (peakFixes$failed || stack == null) {
            return;
        }
        if (!peakFixes$resolved && !peakFixes$resolve()) {
            return;
        }
        Object raw = stack.get(peakFixes$renderInfoTag);
        if (raw == null) {
            return;
        }
        Object cached = SophisticatedBackpacksRenderCache.get(raw);
        if (cached != null) {
            cir.setReturnValue(cached);
            return;
        }
        ArrayDeque<Object> stackKeys = peakFixes$pendingKeys.get();
        if (stackKeys == null) {
            stackKeys = new ArrayDeque<>();
            peakFixes$pendingKeys.set(stackKeys);
        }
        stackKeys.push(raw);
    }

    @Inject(method = "fromPhysicalStack", at = @At("RETURN"), remap = false)
    private static void peakFixes$storeCached(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        ArrayDeque<Object> stackKeys = peakFixes$pendingKeys.get();
        if (stackKeys == null || stackKeys.isEmpty()) {
            return;
        }
        Object key = stackKeys.pop();
        if (stackKeys.isEmpty()) {
            peakFixes$pendingKeys.remove();
        }
        Object result = cir.getReturnValue();
        if (key != null && result != null) {
            try {
                peakFixes$backpackField.set(result, peakFixes$EMPTY_STACK_SUPPLIER);
            } catch (Throwable ignored) {
                return;
            }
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
            Class<?> infoCls = Class.forName("net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo");
            Field bpField = infoCls.getDeclaredField("backpack");
            bpField.setAccessible(true);
            if (supplierObj instanceof Supplier<?> sup && sup.get() instanceof DataComponentType<?> dct) {
                peakFixes$renderInfoTag = dct;
                peakFixes$backpackField = bpField;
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
