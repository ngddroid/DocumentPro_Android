package com.artifex.sonui.editor;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * Unit tests verifying OOM step-down bitmap dimension candidates and margin calculations in {@link NUIDocView}.
 */
public class NUIDocViewBitmapFallbackTest {

    @Test
    public void buildBitmapAllocationCandidates_returnsDescendingFallbackDimensions() {
        int[] candidates = NUIDocView.buildBitmapAllocationCandidates(1920);
        assertArrayEquals(new int[] { 2304, 1920, 1536, 1248, 960, 672 }, candidates);
    }

    @Test
    public void buildBitmapAllocationCandidates_handlesNonPositiveDimension() {
        assertArrayEquals(new int[0], NUIDocView.buildBitmapAllocationCandidates(0));
        assertArrayEquals(new int[0], NUIDocView.buildBitmapAllocationCandidates(-100));
    }

    @Test
    public void computeOversizeMargin_isExactForOversizedAndZeroForScaledDown() {
        assertEquals(192, NUIDocView.computeOversizeMargin(2304, 1920));
        assertEquals(0, NUIDocView.computeOversizeMargin(1920, 1920));
        assertEquals(0, NUIDocView.computeOversizeMargin(1536, 1920));
        assertEquals(0, NUIDocView.computeOversizeMargin(960, 1920));
    }
}
