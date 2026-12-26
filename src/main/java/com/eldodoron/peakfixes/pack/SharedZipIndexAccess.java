package com.eldodoron.peakfixes.pack;

import java.io.File;

/**
 * Duck interface implemented on {@code FilePackResources$SharedZipFileAccess}
 * to share a single immutable directory index across base packs and all overlays.
 */
public interface SharedZipIndexAccess {
    ZipPackDirectoryIndex peakFixes$getOrCreateIndex();

    File peakFixes$getFile();
}
