package com.artifex.sonui.editor;

import org.junit.Test;

import static org.junit.Assert.assertFalse;

/**
 * Unit tests for keyboard scroll safety guards in {@link NUIDocViewXls}.
 */
public class NUIDocViewXlsKeyboardGuardTest {

    @Test
    public void shouldScrollCellAboveKeyboard_returnsFalseWhenDocViewIsNull() {
        assertFalse(NUIDocViewXls.shouldScrollCellAboveKeyboard(null, false));
    }

    @Test
    public void shouldScrollCellAboveKeyboard_returnsFalseWhenFinished() {
        assertFalse(NUIDocViewXls.shouldScrollCellAboveKeyboard(null, true));
    }

    @Test
    public void canCopyEditTextToCell_returnsFalseWhenDocViewIsNull() {
        assertFalse(NUIDocViewXls.canCopyEditTextToCell(null, false));
    }

    @Test
    public void canCopyEditTextToCell_returnsFalseWhenFinished() {
        assertFalse(NUIDocViewXls.canCopyEditTextToCell(null, true));
    }
}
