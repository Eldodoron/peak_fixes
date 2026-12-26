package com.eldodoron.peakfixes.mixin.minecraft;

import com.eldodoron.peakfixes.pack.SharedZipIndexAccess;
import com.eldodoron.peakfixes.pack.ZipPackDirectoryIndex;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;
import java.util.zip.ZipFile;

/**
 * Caches a single immutable {@link ZipPackDirectoryIndex} per open
 * {@code SharedZipFileAccess} so base packs and all overlays share one index.
 */
@Mixin(targets = "net.minecraft.server.packs.FilePackResources$SharedZipFileAccess")
public abstract class SharedZipFileAccessMixin implements SharedZipIndexAccess {
    @Shadow
    @Final
    File file;

    @Shadow
    abstract ZipFile getOrCreateZipFile();

    @Unique
    private volatile ZipPackDirectoryIndex peakFixes$index;

    @Override
    public ZipPackDirectoryIndex peakFixes$getOrCreateIndex() {
        ZipFile zip = this.getOrCreateZipFile();
        if (zip == null) {
            return null;
        }
        ZipPackDirectoryIndex current = this.peakFixes$index;
        if (current != null && current.getZipFile() == zip) {
            return current;
        }
        synchronized (this) {
            current = this.peakFixes$index;
            if (current != null && current.getZipFile() == zip) {
                return current;
            }
            ZipPackDirectoryIndex created = new ZipPackDirectoryIndex(zip);
            this.peakFixes$index = created;
            return created;
        }
    }

    @Override
    public File peakFixes$getFile() {
        return this.file;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void peakFixes$clearIndexOnClose(CallbackInfo ci) {
        this.peakFixes$index = null;
    }
}
