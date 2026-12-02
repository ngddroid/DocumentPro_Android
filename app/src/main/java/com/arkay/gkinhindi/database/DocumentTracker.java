package com.arkay.gkinhindi.database;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.media.MediaScannerConnection;

import com.arkay.gkinhindi.database.DatabaseContract.TrackedEntry_DbContract;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.utils.Utils;
import com.arkay.gkinhindi.viewmodel.DataSingletonRecent;

import java.io.File;
import java.util.ArrayList;

public class DocumentTracker {

    public static final String SOURCE_OPENED = "OPENED";
    public static final String SOURCE_PROCESSED = "PROCESSED";

    private static DocumentTracker sInstance;
    private final Context mContext;

    private DocumentTracker(Context context) {
        this.mContext = context.getApplicationContext();
    }

    public static synchronized DocumentTracker getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new DocumentTracker(context);
        }
        return sInstance;
    }

    /**
     * Records a document that was opened or processed by the app.
     * Deduplicates by file path, updating timestamp, metadata, and source.
     */
    public synchronized void recordDocument(File file, String source) {
        if (file == null || !file.exists() || file.length() == 0) {
            return;
        }

        try {
            long now = System.currentTimeMillis();
            int fileType = Utils.getFileType(file);

            DatabaseHelper dbHelper = DatabaseHelper.getInstance(mContext);
            SQLiteDatabase db = dbHelper.getReadableDb_DatabaseHelper();

            ContentValues values = new ContentValues();
            values.put(TrackedEntry_DbContract.COLUMN_PATH, file.getAbsolutePath());
            values.put(TrackedEntry_DbContract.COLUMN_FILE_NAME, file.getName());
            values.put(TrackedEntry_DbContract.COLUMN_FILE_TYPE, fileType);
            values.put(TrackedEntry_DbContract.COLUMN_SOURCE, source != null ? source : SOURCE_OPENED);
            values.put(TrackedEntry_DbContract.COLUMN_LAST_ACCESSED_AT, now);
            values.put(TrackedEntry_DbContract.COLUMN_FILE_LENGTH, file.length());
            values.put(TrackedEntry_DbContract.COLUMN_LAST_MODIFIED, file.lastModified());

            db.replace(TrackedEntry_DbContract.TABLE_NAME_DbContract, null, values);
            dbHelper.closeDb_DatabaseHelper();

            // Also keep DatabaseHelper recent documents in sync
            dbHelper.addRecentDocument_DatabaseHelper(file.getAbsolutePath());

            // If processed, run media scan
            if (SOURCE_PROCESSED.equals(source)) {
                try {
                    MediaScannerConnection.scanFile(
                            mContext,
                            new String[]{file.getAbsolutePath()},
                            null,
                            null
                    );
                } catch (Exception ignored) {}
            }

            // Notify live data listeners
            DataSingletonRecent.getInstance().refresh(mContext);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void recordDocument(String filePath, String source) {
        if (filePath != null && !filePath.trim().isEmpty()) {
            recordDocument(new File(filePath), source);
        }
    }

    /**
     * Retrieves all tracked documents that match the requested file type,
     * pruning any files that no longer exist on disk.
     */
    public synchronized ArrayList<DocumentModel> getTrackedDocuments(int fileType) {
        ArrayList<DocumentModel> list = new ArrayList<>();
        ArrayList<String> missingPaths = new ArrayList<>();

        DatabaseHelper dbHelper = DatabaseHelper.getInstance(mContext);
        try {
            SQLiteDatabase db = dbHelper.getReadableDb_DatabaseHelper();
            Cursor cursor = db.rawQuery(
                    "SELECT * FROM " + TrackedEntry_DbContract.TABLE_NAME_DbContract +
                            " ORDER BY " + TrackedEntry_DbContract.COLUMN_LAST_ACCESSED_AT + " DESC",
                    null
            );

            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    do {
                        @SuppressLint("Range")
                        String path = cursor.getString(cursor.getColumnIndex(TrackedEntry_DbContract.COLUMN_PATH));

                        if (path == null || path.isEmpty()) continue;

                        File file = new File(path);
                        if (!file.exists() || file.length() == 0) {
                            missingPaths.add(path);
                            continue;
                        }

                        if (Utils.matchesFileType(file, fileType)) {
                            DocumentModel doc = new DocumentModel();
                            doc.setFileName_DocModel(file.getName());
                            doc.setFileUri_DocModel(file.getAbsolutePath());
                            doc.setLength_DocModel(file.length());
                            doc.setSrcImage_DocModel(Utils.getDocumentSrc(file));
                            doc.setLastModified_DocModel(file.lastModified());
                            try {
                                doc.setStarred_DocModel(dbHelper.isStared_DatabaseHelper(file.getAbsolutePath()));
                            } catch (Exception ignored) {}
                            list.add(doc);
                        }
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }
            dbHelper.closeDb_DatabaseHelper();

            // Prune missing files in background
            if (!missingPaths.isEmpty()) {
                deleteMissingPaths(missingPaths);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * Returns all tracked file paths that currently exist on disk.
     */
    public synchronized ArrayList<String> getAllTrackedPaths() {
        ArrayList<String> paths = new ArrayList<>();
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(mContext);
        try {
            SQLiteDatabase db = dbHelper.getReadableDb_DatabaseHelper();
            Cursor cursor = db.rawQuery(
                    "SELECT " + TrackedEntry_DbContract.COLUMN_PATH + " FROM " +
                            TrackedEntry_DbContract.TABLE_NAME_DbContract +
                            " ORDER BY " + TrackedEntry_DbContract.COLUMN_LAST_ACCESSED_AT + " DESC",
                    null
            );
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    do {
                        @SuppressLint("Range")
                        String path = cursor.getString(cursor.getColumnIndex(TrackedEntry_DbContract.COLUMN_PATH));
                        if (path != null && !path.isEmpty()) {
                            File f = new File(path);
                            if (f.exists() && f.length() > 0) {
                                paths.add(path);
                            }
                        }
                    } while (cursor.moveToNext());
                }
                cursor.close();
            }
            dbHelper.closeDb_DatabaseHelper();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return paths;
    }

    public synchronized void deleteTrackedDocument(String path) {
        if (path == null) return;
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(mContext);
        try {
            SQLiteDatabase db = dbHelper.getReadableDb_DatabaseHelper();
            db.delete(
                    TrackedEntry_DbContract.TABLE_NAME_DbContract,
                    TrackedEntry_DbContract.COLUMN_PATH + "=?",
                    new String[]{path}
            );
            dbHelper.closeDb_DatabaseHelper();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void deleteMissingPaths(ArrayList<String> paths) {
        new Thread(() -> {
            try {
                DatabaseHelper dbHelper = DatabaseHelper.getInstance(mContext);
                SQLiteDatabase db = dbHelper.getReadableDb_DatabaseHelper();
                for (String path : paths) {
                    try {
                        db.delete(
                                TrackedEntry_DbContract.TABLE_NAME_DbContract,
                                TrackedEntry_DbContract.COLUMN_PATH + "=?",
                                new String[]{path}
                        );
                    } catch (Exception ignored) {}
                }
                dbHelper.closeDb_DatabaseHelper();
            } catch (Exception ignored) {}
        }).start();
    }
}
