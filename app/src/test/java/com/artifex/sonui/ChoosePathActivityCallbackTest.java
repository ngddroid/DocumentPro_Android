package com.artifex.sonui;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests verifying null-safety and single-shot dispatch of {@link ChoosePathActivity} callbacks.
 */
public class ChoosePathActivityCallbackTest {

    @Before
    @After
    public void resetCallbackState() {
        ChoosePathActivity.setCallback(null);
    }

    @Test
    public void dispatchSaveCallback_whenCallbackIsNull_doesNotThrow() {
        assertFalse(ChoosePathActivity.hasCallback());
        ChoosePathActivity.dispatchSaveCallback(null);
        assertFalse(ChoosePathActivity.hasCallback());
    }

    @Test
    public void dispatchCancelCallback_whenCallbackIsNull_doesNotThrow() {
        assertFalse(ChoosePathActivity.hasCallback());
        ChoosePathActivity.dispatchCancelCallback();
        assertFalse(ChoosePathActivity.hasCallback());
    }

    @Test
    public void dispatchSaveCallback_invokesSaveOnceAndClearsCallback() {
        AtomicInteger saveCount = new AtomicInteger();
        AtomicInteger cancelCount = new AtomicInteger();

        ChoosePathActivity.setCallback(new ChoosePathActivity.a() {
            @Override
            public void a() {
                cancelCount.incrementAndGet();
            }

            @Override
            public void a(FileBrowser browser) {
                saveCount.incrementAndGet();
            }
        });

        assertTrue(ChoosePathActivity.hasCallback());
        ChoosePathActivity.dispatchSaveCallback(null);
        assertFalse(ChoosePathActivity.hasCallback());

        // Subsequent save or cancel calls must not re-fire or crash
        ChoosePathActivity.dispatchSaveCallback(null);
        ChoosePathActivity.dispatchCancelCallback();

        assertEquals(1, saveCount.get());
        assertEquals(0, cancelCount.get());
    }

    @Test
    public void dispatchCancelCallback_invokesCancelOnceAndClearsCallback() {
        AtomicInteger saveCount = new AtomicInteger();
        AtomicInteger cancelCount = new AtomicInteger();

        ChoosePathActivity.setCallback(new ChoosePathActivity.a() {
            @Override
            public void a() {
                cancelCount.incrementAndGet();
            }

            @Override
            public void a(FileBrowser browser) {
                saveCount.incrementAndGet();
            }
        });

        assertTrue(ChoosePathActivity.hasCallback());
        ChoosePathActivity.dispatchCancelCallback();
        assertFalse(ChoosePathActivity.hasCallback());

        // Subsequent cancel or save calls must not re-fire or crash
        ChoosePathActivity.dispatchCancelCallback();
        ChoosePathActivity.dispatchSaveCallback(null);

        assertEquals(0, saveCount.get());
        assertEquals(1, cancelCount.get());
    }
}
