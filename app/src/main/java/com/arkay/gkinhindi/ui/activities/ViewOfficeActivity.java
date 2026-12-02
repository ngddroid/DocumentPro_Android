package com.arkay.gkinhindi.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.database.Cursor;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.OrientationEventListener;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.database.DocumentTracker;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.AnalyticsHelper;
import com.arkay.gkinhindi.utils.Utils;
import com.artifex.sonui.AppNUIActivity;
import com.artifex.sonui.SaveAsPdfHandler;
import com.artifex.sonui.editor.SODataLeakHandlers;
import com.artifex.sonui.editor.Utilities;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class ViewOfficeActivity extends AppNUIActivity {

    private static final String TAG = "ViewOfficeActivity";
    public static final int REQUEST_CAMERA_PERMISSION_CODE = 0x11111;

    private String openedFileExtension = "";
    private OrientationEventListener mOrientationEventListener;

    private String resolveMimeType(Context context, Uri originalUri, File cachedFile, Intent intent) {
        String mimeType = intent != null ? intent.getType() : null;

        if ((mimeType == null || mimeType.trim().isEmpty()) && originalUri != null
                && "content".equalsIgnoreCase(originalUri.getScheme())) {
            try {
                mimeType = context.getContentResolver().getType(originalUri);
            } catch (Exception e) {
                Log.w(TAG, "Failed to resolve MIME type from ContentResolver", e);
            }
        }

        if ((mimeType == null || mimeType.trim().isEmpty()) && cachedFile != null) {
            String name = cachedFile.getName();
            int dot = name.lastIndexOf('.');
            if (dot >= 0 && dot < name.length() - 1) {
                String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
                mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            }
        }

        return mimeType;
    }

    private String sanitizeFileName(String rawName, Uri uri, Intent intent, Context context) {
        String fileName = (rawName != null && !rawName.trim().isEmpty()) ? rawName.trim() : "temp_doc";

        // Strip query parameters if present (e.g., doc.pdf?token=123)
        int queryIdx = fileName.indexOf('?');
        if (queryIdx >= 0) {
            fileName = fileName.substring(0, queryIdx);
        }

        // Replace path separators or unsafe characters
        fileName = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        if (fileName.isEmpty()) {
            fileName = "temp_doc";
        }

        int dotIdx = fileName.lastIndexOf('.');
        if (dotIdx >= 0 && dotIdx < fileName.length() - 1) {
            String base = fileName.substring(0, dotIdx);
            String ext = fileName.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
            fileName = base + "." + ext;
        } else {
            String ext = null;
            if (intent != null && intent.getType() != null) {
                ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(intent.getType());
            }
            if ((ext == null || ext.isEmpty()) && uri != null && "content".equalsIgnoreCase(uri.getScheme())) {
                String mime = context.getContentResolver().getType(uri);
                if (mime != null) {
                    ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
                }
            }
            if (ext != null && !ext.isEmpty()) {
                fileName = fileName + "." + ext.toLowerCase(Locale.ROOT);
            }
        }

        return fileName;
    }

    private File copyUriToCache(Context context, Uri uri, Intent sourceIntent) {
        if (context == null || uri == null) {
            Log.e(TAG, "copyUriToCache: context or uri is null");
            return null;
        }

        try {
            String rawFileName = null;

            if ("content".equalsIgnoreCase(uri.getScheme())) {
                try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (idx >= 0) {
                            rawFileName = cursor.getString(idx);
                        }
                    }
                } catch (Exception e) {
                    Log.w(TAG, "Failed querying DISPLAY_NAME for uri: " + uri, e);
                }
            } else if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
                rawFileName = new File(uri.getPath()).getName();
            }

            String fileName = sanitizeFileName(rawFileName, uri, sourceIntent, context);

            File cacheDir = new File(context.getCacheDir(), "docs_cache");
            if (!cacheDir.exists() && !cacheDir.mkdirs()) {
                Log.e(TAG, "Failed to create docs_cache dir: " + cacheDir.getAbsolutePath());
                return null;
            }

            File sessionDir = new File(cacheDir, "session_" + System.currentTimeMillis());
            if (!sessionDir.exists() && !sessionDir.mkdirs()) {
                Log.e(TAG, "Failed to create session dir: " + sessionDir.getAbsolutePath());
                return null;
            }

            File cachedFile = new File(sessionDir, fileName);

            InputStream in = null;
            if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
                File src = new File(uri.getPath());
                if (src.exists() && src.canRead()) {
                    try {
                        in = new FileInputStream(src);
                    } catch (Exception e) {
                        Log.w(TAG, "FileInputStream failed for file uri: " + src.getAbsolutePath(), e);
                    }
                }
                if (in == null) {
                    try {
                        Uri mediaUri = Utils.getMediaUriFromPath(context, uri.getPath());
                        if (mediaUri != null) {
                            in = context.getContentResolver().openInputStream(mediaUri);
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "MediaStore fallback failed for path: " + uri.getPath(), e);
                    }
                }
            }

            if (in == null) {
                try {
                    in = context.getContentResolver().openInputStream(uri);
                } catch (Exception e) {
                    Log.e(TAG, "ContentResolver.openInputStream failed for uri: " + uri, e);
                }
            }

            if (in == null) {
                Log.e(TAG, "No InputStream available for uri: " + uri);
                return null;
            }

            try (InputStream is = in;
                 FileOutputStream out = new FileOutputStream(cachedFile)) {
                byte[] buf = new byte[32768];
                int len;
                while ((len = is.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                out.flush();
            }

            if (!cachedFile.exists() || cachedFile.length() == 0) {
                Log.e(TAG, "Cached file is empty or missing: " + cachedFile.getAbsolutePath());
                if (cachedFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    cachedFile.delete();
                }
                return null;
            }

            Log.d(TAG, "Cached document to: " + cachedFile.getAbsolutePath() + " (" + cachedFile.length() + " bytes)");

            // Clean up old session directories in the background
            final String currentSessionName = sessionDir.getName();
            new Thread(() -> {
                try {
                    File[] sessions = cacheDir.listFiles();
                    if (sessions != null) {
                        long now = System.currentTimeMillis();
                        for (File session : sessions) {
                            if (session.isDirectory() && session.getName().startsWith("session_")
                                    && !session.getName().equals(currentSessionName)) {
                                String tsStr = session.getName().substring("session_".length());
                                try {
                                    long ts = Long.parseLong(tsStr);
                                    if (now - ts > 3600000L) {
                                        deleteFolderRecursive(session);
                                    }
                                } catch (NumberFormatException ignored) {
                                }
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }).start();

            return cachedFile;
        } catch (Exception e) {
            Log.e(TAG, "copyUriToCache error", e);
            AnalyticsHelper.recordException(e);
            return null;
        }
    }

    private void prepareIntentForViewer(Intent intent) {
        if (intent == null || intent.getData() == null) {
            return;
        }

        Uri dataUri = intent.getData();
        String scheme = dataUri.getScheme();
        if (!"content".equalsIgnoreCase(scheme) && !"file".equalsIgnoreCase(scheme)) {
            return;
        }

        File cachedFile = copyUriToCache(this, dataUri, intent);
        if (cachedFile == null) {
            Log.e(TAG, "prepareIntentForViewer: cachedFile is null for uri=" + dataUri);
            intent.setData(null);
            return;
        }

        if (!intent.hasExtra(Constants.EXTRA_SELECTED_FILE_URI)
                || intent.getStringExtra(Constants.EXTRA_SELECTED_FILE_URI) == null) {
            intent.putExtra(Constants.EXTRA_SELECTED_FILE_URI, dataUri.toString());
        }
        intent.putExtra(Constants.EXTRA_SELECTED_FILE_NAME, cachedFile.getName());

        Uri fileUri = Uri.fromFile(cachedFile);
        String mimeType = resolveMimeType(this, dataUri, cachedFile, intent);
        if (mimeType != null && !mimeType.trim().isEmpty()) {
            intent.setDataAndType(fileUri, mimeType);
        } else {
            intent.setData(fileUri);
        }

        int dotIdx = cachedFile.getName().lastIndexOf('.');
        openedFileExtension = dotIdx >= 0 ? cachedFile.getName().substring(dotIdx) : "";

        setIntent(intent);
        // Log document open attempt for analytics
        Bundle logBundle = new Bundle();
        logBundle.putString("file_name", cachedFile.getName());
        logBundle.putString("file_extension", openedFileExtension);
        AnalyticsHelper.logEvent("document_open_attempt", logBundle);

        // Record document as opened in DocumentTracker
        try {
            String origPath = intent.getStringExtra(Constants.EXTRA_SELECTED_FILE_URI);
            File targetFile = null;
            if (origPath != null && origPath.startsWith("/")) {
                targetFile = new File(origPath);
            }
            if (targetFile == null || !targetFile.exists()) {
                targetFile = cachedFile;
            }
            if (targetFile != null && targetFile.exists()) {
                DocumentTracker.getInstance(this).recordDocument(targetFile, DocumentTracker.SOURCE_OPENED);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to record document in DocumentTracker", e);
        }
    }

    private void deleteFolderRecursive(File fileOrDirectory) {
        if (fileOrDirectory.isDirectory()) {
            File[] children = fileOrDirectory.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteFolderRecursive(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        fileOrDirectory.delete();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Intent intent = getIntent();
        prepareIntentForViewer(intent);
        // Verify that the intent now carries a valid data URI; otherwise abort to avoid returning to main screen
        if (intent.getData() == null) {
            Log.e(TAG, "ViewOfficeActivity: intent data is null after preparation – aborting");
            // Show toast for user feedback (long duration)
            android.widget.Toast.makeText(this, "Failed to open document. Please try again.", android.widget.Toast.LENGTH_LONG).show();
            // Optionally report analytics for the failure
            Bundle errBundle = new Bundle();
            errBundle.putString("reason", "intent_data_null");
            AnalyticsHelper.logEvent("document_open_failure", errBundle);
            finish();
            return;
        }


        try {
            EdgeToEdge.enable(this);
            super.onCreate(savedInstanceState);
            View root = findViewById(R.id.doc_activity_root);
            if (root != null) {
                ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                    Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                    v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                    return insets;
                });
            }
            setupOrientationListener();
            Utilities.setDataLeakHandlers(new SaveAsPdfHandler(this));

            ImageView backButton = findViewById(R.id.img_back);
            if (backButton != null) {
                backButton.setOnClickListener(view -> finish());
            }

            PreferenceUtils prefUtils = PreferenceUtils.getInstance(this);
            if (prefUtils.getBoolean(Constants.ACTION_RATE_APP, true)) {
                if (savedInstanceState == null) {
                    int openCount = prefUtils.getInt(Constants.KEY_DOCUMENT_OPEN_COUNT, 0) + 1;
                    prefUtils.setInt(Constants.KEY_DOCUMENT_OPEN_COUNT, openCount);
                    if (openCount == 4) {
                        Utils.showRateDialog(this);
                    }
                }
            }

            Intent currentIntent = getIntent();
            if (currentIntent != null && currentIntent.getData() != null
                    && currentIntent.getData().getPath() != null
                    && !currentIntent.getData().getPath().isEmpty()) {
                if (openedFileExtension == null || openedFileExtension.isEmpty()) {
                    String extraUri = currentIntent.getStringExtra(Constants.EXTRA_SELECTED_FILE_URI);
                    String target = extraUri != null ? extraUri : currentIntent.getData().getPath();
                    int lastDot = target.lastIndexOf('.');
                    if (lastDot >= 0) {
                        openedFileExtension = target.substring(lastDot);
                    }
                }
                getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.bg_tittle));
            }

            FrameLayout bannerAdContainer = findViewById(R.id.banner_ad_container);
            if (bannerAdContainer != null) {
                AdsUtils.showBannerAd(
                        this,
                        bannerAdContainer,
                        BuildConfig.banner_all_2ID,
                        BuildConfig.banner_all,
                        Constants.banner_all_2ID,
                        Constants.banner_all
                );
            }
        } catch (Exception e) {
            Log.e(TAG, "onCreate error", e);
            AnalyticsHelper.recordException(e);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mOrientationEventListener != null && mOrientationEventListener.canDetectOrientation()) {
            mOrientationEventListener.enable();
        }
        AnalyticsHelper.logScreen(this, "Office Document Viewer");

        Intent intent = getIntent();
        if (intent != null) {
            String fileName = intent.getStringExtra(Constants.EXTRA_SELECTED_FILE_NAME);
            if (fileName == null && intent.getData() != null && intent.getData().getPath() != null) {
                fileName = new File(intent.getData().getPath()).getName();
            }
            if (fileName != null) {
                Bundle bundle = new Bundle();
                bundle.putString("file_name", fileName);
                bundle.putString("file_extension", openedFileExtension != null ? openedFileExtension : "");
                AnalyticsHelper.logEvent("view_document", bundle);
            }
        }
    }

    @Override
    public void onPause() {
        if (mOrientationEventListener != null) {
            mOrientationEventListener.disable();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (mOrientationEventListener != null) {
            mOrientationEventListener.disable();
            mOrientationEventListener = null;
        }
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (mNUIView != null) {
            mNUIView.onConfigurationChange(newConfig);
        }
    }

    private void setupOrientationListener() {
        mOrientationEventListener = new OrientationEventListener(this, SensorManager.SENSOR_DELAY_NORMAL) {
            private int mLastPhysicalOrientation = -1; // 0 = portrait, 1 = landscape

            @Override
            public void onOrientationChanged(int orientation) {
                if (orientation == OrientationEventListener.ORIENTATION_UNKNOWN) {
                    return;
                }
                int physicalOrientation;
                if ((orientation >= 330 || orientation <= 30) || (orientation >= 150 && orientation <= 210)) {
                    physicalOrientation = 0; // Portrait
                } else if ((orientation >= 60 && orientation <= 120) || (orientation >= 240 && orientation <= 300)) {
                    physicalOrientation = 1; // Landscape
                } else {
                    return;
                }

                if (mLastPhysicalOrientation != -1 && mLastPhysicalOrientation != physicalOrientation) {
                    int requested = getRequestedOrientation();
                    if (requested != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                    }
                }
                mLastPhysicalOrientation = physicalOrientation;
            }
        };
    }

    @Override
    public void onNewIntent(Intent intent) {
        prepareIntentForViewer(intent);
        super.onNewIntent(intent);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        SODataLeakHandlers handler = Utilities.getDataLeakHandlers();
        if (handler != null) {
            handler.onActivityResult(requestCode, resultCode, data);
        }
    }
}