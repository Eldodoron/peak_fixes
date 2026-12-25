package com.eldodoron.peakfixes.punchy;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Per-reload {@link ResourceManager} wrapper that caches directory stack listings
 * so repeated {@code listResources} / {@code listResourceStacks} scans across the
 * same prefix inside Punchy's reload pass only walk active packs once, and records
 * per-path scan timings for diagnostics.
 */
public final class CachingPunchyResourceManager implements ResourceManager {
    private static final class PathStats {
        final String path;
        final long scanNs;
        final int entryCount;
        final AtomicInteger callCount = new AtomicInteger(0);

        PathStats(String path, long scanNs, int entryCount) {
            this.path = path;
            this.scanNs = scanNs;
            this.entryCount = entryCount;
        }
    }

    private final ResourceManager delegate;
    private final ConcurrentHashMap<String, Map<ResourceLocation, List<Resource>>> stackCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PathStats> statsByPath = new ConcurrentHashMap<>();

    public CachingPunchyResourceManager(ResourceManager delegate) {
        this.delegate = delegate;
    }

    private Map<ResourceLocation, List<Resource>> getOrScan(String path) {
        Map<ResourceLocation, List<Resource>> cached = stackCache.get(path);
        if (cached == null) {
            long startNs = System.nanoTime();
            Map<ResourceLocation, List<Resource>> scanned = delegate.listResourceStacks(path, id -> true);
            long elapsedNs = System.nanoTime() - startNs;
            if (scanned == null) {
                scanned = Map.of();
            }
            Map<ResourceLocation, List<Resource>> existing = stackCache.putIfAbsent(path, scanned);
            cached = (existing != null) ? existing : scanned;
            statsByPath.putIfAbsent(path, new PathStats(path, elapsedNs, cached.size()));
        }
        PathStats stats = statsByPath.get(path);
        if (stats != null) {
            stats.callCount.incrementAndGet();
        }
        return cached;
    }

    @Override
    public Set<String> getNamespaces() {
        return delegate.getNamespaces();
    }

    @Override
    public Optional<Resource> getResource(ResourceLocation location) {
        return delegate.getResource(location);
    }

    @Override
    public List<Resource> getResourceStack(ResourceLocation location) {
        return delegate.getResourceStack(location);
    }

    @Override
    public Map<ResourceLocation, Resource> listResources(String path, Predicate<ResourceLocation> filter) {
        Map<ResourceLocation, List<Resource>> stacks = getOrScan(path);
        Map<ResourceLocation, Resource> result = new TreeMap<>();
        for (Map.Entry<ResourceLocation, List<Resource>> entry : stacks.entrySet()) {
            ResourceLocation id = entry.getKey();
            List<Resource> list = entry.getValue();
            if (list != null && !list.isEmpty() && filter.test(id)) {
                result.put(id, list.get(list.size() - 1));
            }
        }
        return result;
    }

    @Override
    public Map<ResourceLocation, List<Resource>> listResourceStacks(String path, Predicate<ResourceLocation> filter) {
        Map<ResourceLocation, List<Resource>> stacks = getOrScan(path);
        Map<ResourceLocation, List<Resource>> result = new TreeMap<>();
        for (Map.Entry<ResourceLocation, List<Resource>> entry : stacks.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (filter.test(id)) {
                List<Resource> list = entry.getValue();
                result.put(id, (list != null) ? new ArrayList<>(list) : new ArrayList<>());
            }
        }
        return result;
    }

    @Override
    public Stream<PackResources> listPacks() {
        return delegate.listPacks();
    }

    public void logSummary(Logger logger) {
        int uniquePaths = statsByPath.size();
        int totalCalls = 0;
        long totalScanNs = 0L;
        List<PathStats> allStats = new ArrayList<>(statsByPath.values());
        for (PathStats s : allStats) {
            totalCalls += s.callCount.get();
            totalScanNs += s.scanNs;
        }
        int cacheHits = Math.max(0, totalCalls - uniquePaths);
        long totalScanMs = totalScanNs / 1_000_000L;

        allStats.sort(Comparator.comparingLong((PathStats s) -> s.scanNs).reversed());
        StringBuilder topPaths = new StringBuilder();
        int limit = Math.min(8, allStats.size());
        for (int i = 0; i < limit; i++) {
            PathStats s = allStats.get(i);
            if (i > 0) {
                topPaths.append(", ");
            }
            topPaths.append(s.path)
                    .append('=')
                    .append(s.scanNs / 1_000_000L)
                    .append("ms(calls=")
                    .append(s.callCount.get())
                    .append(",entries=")
                    .append(s.entryCount)
                    .append(')');
        }

        logger.info("[PEAK Fixes] Punchy resource scan summary: calls={}, uniquePaths={}, cacheHits={}, scanTime={}ms, slowest=[{}].",
                totalCalls, uniquePaths, cacheHits, totalScanMs, topPaths);
    }
}
