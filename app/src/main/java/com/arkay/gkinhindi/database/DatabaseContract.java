package com.arkay.gkinhindi.database;

import android.provider.BaseColumns;

public class DatabaseContract {

    public static class RecentEntry_DbContract implements BaseColumns {
        public static final String TABLE_NAME_DbContract = "history_pdfs";
    }

    public static class FavoriteEntry_DbContract implements BaseColumns {
        public static final String TABLE_NAME_DbContract = "stared_pdfs";
    }

    public static class TrackedEntry_DbContract implements BaseColumns {
        public static final String TABLE_NAME_DbContract = "tracked_documents";
        public static final String COLUMN_PATH = "path";
        public static final String COLUMN_FILE_NAME = "file_name";
        public static final String COLUMN_FILE_TYPE = "file_type";
        public static final String COLUMN_SOURCE = "source";
        public static final String COLUMN_LAST_ACCESSED_AT = "last_accessed_at";
        public static final String COLUMN_FILE_LENGTH = "file_length";
        public static final String COLUMN_LAST_MODIFIED = "last_modified";
    }

}
