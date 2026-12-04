package com.artifex.sonui.editor;

import org.junit.Test;

import static org.junit.Assert.assertFalse;

/**
 * Unit tests verifying {@link NUIDocView} doc-view readiness guards used before calling
 * {@code DocView.getSelectionLimits()} during UI updates and selection callbacks.
 */
public class NUIDocViewSelectionGuardTest {

    @Test
    public void hasActiveDocView_returnsFalseWhenDocViewIsNull() {
        assertFalse(NUIDocView.hasActiveDocView(null, false));
    }

    @Test
    public void hasActiveDocView_returnsFalseWhenFinished() {
        assertFalse(NUIDocView.hasActiveDocView(null, true));
    }
}
