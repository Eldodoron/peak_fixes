package com.eldodoron.peakfixes.compat;

public interface PeakFixesCitadelAnimator {
    boolean peakFixes$clearIfLevel(Object unloadedLevel);

    boolean peakFixes$clearIfStaleClientLevel(Object activeLevel);

    boolean peakFixes$clearEntity();
}
