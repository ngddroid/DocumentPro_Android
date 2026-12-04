package com.artifex.sonui.editor;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileWriter;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests verifying null-path safety and backup/restore semantics in
 * {@link NUIDocViewPdf#cleanupSidecarOnPrefinish(String, String, boolean)}.
 */
public class NUIDocViewPdfSidecarCleanupTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

    @Test
    public void cleanupSidecarOnPrefinish_whenSidecarAndBackupAreNull_doesNotThrow() {
        NUIDocViewPdf.cleanupSidecarOnPrefinish(null, null, false);
        NUIDocViewPdf.cleanupSidecarOnPrefinish(null, null, true);
        NUIDocViewPdf.cleanupSidecarOnPrefinish("", "   ", false);
    }

    @Test
    public void cleanupSidecarOnPrefinish_whenDiscardedWithNullSidecar_deletesBackupSafely() throws Exception {
        File backup = tempFolder.newFile("annotations.json.bak");
        assertTrue(backup.exists());

        NUIDocViewPdf.cleanupSidecarOnPrefinish(null, backup.getAbsolutePath(), false);

        assertFalse(backup.exists());
    }

    @Test
    public void cleanupSidecarOnPrefinish_whenDiscardedWithBackup_restoresMainAndDeletesBackup() throws Exception {
        File mainFile = tempFolder.newFile("annotations.json");
        try (FileWriter fw = new FileWriter(mainFile)) {
            fw.write("{\"dirty\":true}");
        }
        File backup = tempFolder.newFile("annotations.json.bak");
        try (FileWriter fw = new FileWriter(backup)) {
            fw.write("{\"original\":true}");
        }

        NUIDocViewPdf.cleanupSidecarOnPrefinish(mainFile.getAbsolutePath(), backup.getAbsolutePath(), false);

        assertTrue(mainFile.exists());
        assertFalse(backup.exists());
        assertEquals("{\"original\":true}", new String(Files.readAllBytes(mainFile.toPath())));
    }

    @Test
    public void cleanupSidecarOnPrefinish_whenDiscardedWithoutBackup_deletesNewSidecar() throws Exception {
        File mainFile = tempFolder.newFile("new_annotations.json");
        assertTrue(mainFile.exists());

        NUIDocViewPdf.cleanupSidecarOnPrefinish(mainFile.getAbsolutePath(), null, false);

        assertFalse(mainFile.exists());
    }

    @Test
    public void cleanupSidecarOnPrefinish_whenSaving_deletesBackup() throws Exception {
        File mainFile = tempFolder.newFile("annotations.json");
        File backup = tempFolder.newFile("annotations.json.bak");

        NUIDocViewPdf.cleanupSidecarOnPrefinish(mainFile.getAbsolutePath(), backup.getAbsolutePath(), true);

        assertTrue(mainFile.exists());
        assertFalse(backup.exists());
    }
}
