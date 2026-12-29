package com.eldodoron.peakfixes.compat;

/**
 * Exposes the thread-local last-matched leaf on {@code Climate.RTree} without
 * referencing the package-private {@code Climate.RTree.Leaf} class directly.
 */
public interface PeakClimateRTree {
    Object peakFixes$getLastLeaf();
}
