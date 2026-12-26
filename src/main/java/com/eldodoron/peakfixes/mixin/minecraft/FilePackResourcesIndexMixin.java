package com.eldodoron.peakfixes.mixin.minecraft;

import com.eldodoron.peakfixes.pack.SharedZipIndexAccess;
import com.eldodoron.peakfixes.pack.ZipPackDirectoryIndex;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Set;
import java.util.zip.ZipEntry;

/**
 * Serves {@code getResource}, {@code getNamespaces}, and {@code listResources}
 * from the shared lock-free {@link ZipPackDirectoryIndex} while preserving
 * {@code FilePackResources.prefix} for pack overlays and empty-path root
 * enumeration.
 */
@Mixin(FilePackResources.class)
public abstract class FilePackResourcesIndexMixin {
    @Shadow
    @Final
    static Logger LOGGER;

    @Shadow
    private String addPrefix(String path) {
        throw new AssertionError();
    }

    @Unique
    private static final Field PEAK_FIXES_ZIP_ACCESS_FIELD = peakFixes$findZipAccessField();

    @Unique
    private SharedZipIndexAccess peakFixes$indexAccess;

    @Unique
    private static Field peakFixes$findZipAccessField() {
        try {
            Field f = FilePackResources.class.getDeclaredField("zipFileAccess");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void peakFixes$captureZipAccess(CallbackInfo ci) {
        if (PEAK_FIXES_ZIP_ACCESS_FIELD == null) {
            return;
        }
        try {
            Object raw = PEAK_FIXES_ZIP_ACCESS_FIELD.get(this);
            if (raw instanceof SharedZipIndexAccess access) {
                this.peakFixes$indexAccess = access;
            }
        } catch (IllegalAccessException ignored) {
            this.peakFixes$indexAccess = null;
        }
    }

    @Inject(
            method = "getResource(Ljava/lang/String;)Lnet/minecraft/server/packs/resources/IoSupplier;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void peakFixes$getResourceIndexed(String path, CallbackInfoReturnable<IoSupplier<InputStream>> cir) {
        SharedZipIndexAccess access = this.peakFixes$indexAccess;
        if (access == null) {
            return;
        }
        ZipPackDirectoryIndex index = access.peakFixes$getOrCreateIndex();
        if (index == null) {
            cir.setReturnValue(null);
            return;
        }
        ZipEntry entry = index.getEntry(this.addPrefix(path));
        cir.setReturnValue(entry == null ? null : IoSupplier.create(index.getZipFile(), entry));
    }

    @Inject(method = "getNamespaces", at = @At("HEAD"), cancellable = true)
    private void peakFixes$getNamespacesIndexed(PackType packType, CallbackInfoReturnable<Set<String>> cir) {
        SharedZipIndexAccess access = this.peakFixes$indexAccess;
        if (access == null) {
            return;
        }
        ZipPackDirectoryIndex index = access.peakFixes$getOrCreateIndex();
        if (index == null) {
            cir.setReturnValue(Set.of());
            return;
        }
        cir.setReturnValue(index.getNamespaces(this.addPrefix(packType.getDirectory() + "/"), access.peakFixes$getFile(), LOGGER));
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void peakFixes$listResourcesIndexed(
            PackType packType,
            String namespace,
            String path,
            PackResources.ResourceOutput output,
            CallbackInfo ci
    ) {
        SharedZipIndexAccess access = this.peakFixes$indexAccess;
        if (access == null) {
            return;
        }
        ZipPackDirectoryIndex index = access.peakFixes$getOrCreateIndex();
        if (index == null) {
            ci.cancel();
            return;
        }
        String namespaceRoot = this.addPrefix(packType.getDirectory() + "/" + namespace + "/");
        index.listResources(namespaceRoot, namespace, path, output, LOGGER);
        ci.cancel();
    }
}
