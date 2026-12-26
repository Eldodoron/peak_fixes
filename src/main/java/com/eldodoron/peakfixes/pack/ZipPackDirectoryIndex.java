package com.eldodoron.peakfixes.pack;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
import org.slf4j.Logger;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Immutable, lock-free directory tree index over a {@link ZipFile}'s entries.
 * Built once per open archive and shared across base packs and all overlays
 * backed by the same {@code SharedZipFileAccess}, eliminating repeated
 * {@code ZipFile.entries()} central-directory scans and monitor contention.
 */
public final class ZipPackDirectoryIndex {
    private static final class EntryRef {
        final String fullName;
        final String baseName;
        final ZipEntry entry;

        EntryRef(String fullName, String baseName, ZipEntry entry) {
            this.fullName = fullName;
            this.baseName = baseName;
            this.entry = entry;
        }
    }

    private static final class DirNode {
        Map<String, DirNode> children;
        List<EntryRef> files;

        DirNode getOrCreateChild(String segment) {
            if (children == null) {
                children = new HashMap<>(4);
            }
            return children.computeIfAbsent(segment, k -> new DirNode());
        }

        DirNode getChild(String segment) {
            return children != null ? children.get(segment) : null;
        }

        void addFile(EntryRef ref) {
            if (files == null) {
                files = new ArrayList<>(4);
            }
            files.add(ref);
        }
    }

    private final ZipFile zipFile;
    private final Map<String, ZipEntry> entriesByName;
    private final DirNode root = new DirNode();
    private final ConcurrentHashMap<String, Set<String>> namespaceCache = new ConcurrentHashMap<>();

    public ZipPackDirectoryIndex(ZipFile zipFile) {
        this.zipFile = zipFile;
        int initialCapacity = Math.max(16, (int) (zipFile.size() / 0.75f) + 1);
        this.entriesByName = new HashMap<>(initialCapacity);

        Enumeration<? extends ZipEntry> entries = zipFile.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) {
                continue;
            }
            String name = entry.getName();
            entriesByName.put(name, entry);
            insertEntry(name, entry);
        }
    }

    private void insertEntry(String fullName, ZipEntry entry) {
        DirNode current = root;
        int len = fullName.length();
        int start = 0;
        while (start < len) {
            int slash = fullName.indexOf('/', start);
            if (slash < 0) {
                String baseName = fullName.substring(start);
                if (!baseName.isEmpty()) {
                    current.addFile(new EntryRef(fullName, baseName, entry));
                }
                return;
            }
            if (slash > start) {
                String segment = fullName.substring(start, slash);
                current = current.getOrCreateChild(segment);
            }
            start = slash + 1;
        }
    }

    public ZipFile getZipFile() {
        return zipFile;
    }

    public ZipEntry getEntry(String fullPath) {
        return entriesByName.get(fullPath);
    }

    private DirNode navigate(DirNode from, String path) {
        DirNode current = from;
        int len = path.length();
        int start = 0;
        while (start < len && current != null) {
            int slash = path.indexOf('/', start);
            if (slash < 0) {
                String segment = path.substring(start);
                if (!segment.isEmpty()) {
                    current = current.getChild(segment);
                }
                break;
            }
            if (slash > start) {
                String segment = path.substring(start, slash);
                current = current.getChild(segment);
            }
            start = slash + 1;
        }
        return current;
    }

    public Set<String> getNamespaces(String packDirPrefix, File sourceFile, Logger logger) {
        Set<String> cached = namespaceCache.get(packDirPrefix);
        if (cached != null) {
            return cached;
        }
        DirNode packDir = navigate(root, packDirPrefix);
        if (packDir == null) {
            Set<String> empty = Set.of();
            namespaceCache.putIfAbsent(packDirPrefix, empty);
            return empty;
        }

        Set<String> result = new HashSet<>();
        if (packDir.children != null) {
            for (String candidate : packDir.children.keySet()) {
                if (ResourceLocation.isValidNamespace(candidate)) {
                    result.add(candidate);
                } else {
                    logger.warn("Non [a-z0-9_.-] character in namespace {} in pack {}, ignoring", candidate, sourceFile);
                }
            }
        }
        if (packDir.files != null) {
            for (EntryRef ref : packDir.files) {
                String candidate = ref.baseName;
                if (ResourceLocation.isValidNamespace(candidate)) {
                    result.add(candidate);
                } else {
                    logger.warn("Non [a-z0-9_.-] character in namespace {} in pack {}, ignoring", candidate, sourceFile);
                }
            }
        }

        Set<String> unmodifiable = result.isEmpty() ? Set.of() : Collections.unmodifiableSet(result);
        namespaceCache.putIfAbsent(packDirPrefix, unmodifiable);
        return unmodifiable;
    }

    public void listResources(
            String namespaceRoot,
            String namespace,
            String path,
            PackResources.ResourceOutput output,
            Logger logger
    ) {
        DirNode nsNode = navigate(root, namespaceRoot);
        if (nsNode == null) {
            return;
        }
        DirNode target = path.isEmpty() ? nsNode : navigate(nsNode, path);
        if (target == null) {
            return;
        }
        int prefixLen = namespaceRoot.length();
        emitSubtree(target, prefixLen, namespaceRoot, namespace, output, logger);
    }

    private void emitSubtree(
            DirNode node,
            int prefixLen,
            String namespaceRoot,
            String namespace,
            PackResources.ResourceOutput output,
            Logger logger
    ) {
        if (node.files != null) {
            for (EntryRef ref : node.files) {
                String fullName = ref.fullName;
                if (fullName.length() <= prefixLen || !fullName.startsWith(namespaceRoot)) {
                    continue;
                }
                String rel = fullName.substring(prefixLen);
                ResourceLocation rl = ResourceLocation.tryBuild(namespace, rel);
                if (rl != null) {
                    IoSupplier<InputStream> supplier = IoSupplier.create(zipFile, ref.entry);
                    output.accept(rl, supplier);
                } else {
                    logger.warn("Invalid path in datapack: {}:{}, ignoring", namespace, rel);
                }
            }
        }
        if (node.children != null) {
            for (DirNode child : node.children.values()) {
                emitSubtree(child, prefixLen, namespaceRoot, namespace, output, logger);
            }
        }
    }
}
