package com.artifex.sonui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.view.KeyEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.View.OnKeyListener;

import androidx.appcompat.widget.AppCompatTextView;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.artifex.sonui.editor.BaseActivity;
import com.artifex.sonui.editor.SOEditText;
import com.artifex.sonui.editor.SOEditTextOnEditorActionListener;
import com.artifex.sonui.editor.Utilities;
import com.arkay.gkinhindi.R;

public class ChoosePathActivity extends BaseActivity {
    private static ChoosePathActivity.a a;
    private static int b;
    private static String c;
    private static boolean d;
    public static Uri selectedFolderUri;

    private static final int REQUEST_FOLDER_PICK = 5001;
    private static final String EXTRA_MODE = "extra_mode";
    private static final String EXTRA_FILE_NAME = "extra_file_name";

    /** Reference kept so onActivityResult can call setSelectedFolderPath. */
    private FileBrowser fileBrowser;
    private boolean isSaveInProgress;

    public ChoosePathActivity() {
    }

    static void setCallback(ChoosePathActivity.a callback) {
        a = callback;
        d = false;
    }

    static boolean hasCallback() {
        return a != null;
    }

    private static ChoosePathActivity.a takeCallback() {
        ChoosePathActivity.a callback = a;
        a = null;
        return callback;
    }

    static void dispatchCancelCallback() {
        ChoosePathActivity.a callback = takeCallback();
        if (callback != null) {
            callback.a();
        }
    }

    static void dispatchSaveCallback(FileBrowser targetBrowser) {
        ChoosePathActivity.a callback = takeCallback();
        if (callback != null) {
            callback.a(targetBrowser);
        }
    }

    private boolean finishIfMissingCallback() {
        if (hasCallback()) {
            return false;
        }
        // Static callback is lost if the OS killed and recreated the process or launched externally.
        d = true;
        android.widget.Toast.makeText(this, "Session expired, please try saving again",
                android.widget.Toast.LENGTH_SHORT).show();
        finish();
        return true;
    }

    public static void a(Activity var0, int var1, boolean var2, ChoosePathActivity.a var3, String var4) {
        if (var0 == null) {
            return;
        }
        setCallback(var3);
        b = var1;
        c = var4;
        Intent intent = new Intent(var0, ChoosePathActivity.class);
        intent.putExtra(EXTRA_MODE, var1);
        intent.putExtra(EXTRA_FILE_NAME, var4);
        var0.startActivity(intent);
    }

    public void finish() {
        if (!d) {
            d = true;
            dispatchCancelCallback();
        } else {
            a = null;
        }

        super.finish();
    }

    protected void onCreate(Bundle var1) {
        super.onCreate(var1);
        if (finishIfMissingCallback()) {
            return;
        }
        this.setContentView(R.layout.choose_path);
        selectedFolderUri = null;
        Intent launchIntent = getIntent();
        int mode = (launchIntent != null && launchIntent.hasExtra(EXTRA_MODE))
                ? launchIntent.getIntExtra(EXTRA_MODE, b) : b;
        String var4 = (launchIntent != null && launchIntent.hasExtra(EXTRA_FILE_NAME))
                ? launchIntent.getStringExtra(EXTRA_FILE_NAME) : c;
        fileBrowser = this.findViewById(R.id.file_browser);
        fileBrowser.a(this, var4);

        // Check and request storage permission if not already granted so that we can write the saved file
        if (!com.arkay.gkinhindi.utils.Utils.checkPermission(this)) {
            com.arkay.gkinhindi.utils.Utils.askPermission(this);
        }

        // Wire the + Browse button to open the system folder picker
        fileBrowser.setBrowseFolderListener(() -> {
            if (!com.arkay.gkinhindi.utils.Utils.checkPermission(this)) {
                com.arkay.gkinhindi.utils.Utils.askPermission(this);
                return;
            }
            Intent pickerIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            pickerIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            try {
                startActivityForResult(pickerIntent, REQUEST_FOLDER_PICK);
            } catch (Exception e) {
                android.util.Log.e("ChoosePathActivity", "Folder picker not available", e);
            }
        });

        AppCompatTextView tvSave = this.findViewById(R.id.save_button);
        if (mode == 3) {
            var4 = getString(R.string.editor_copy);
        } else {
            var4 = getString(R.string.editor_save);
        }

        tvSave.setText(var4);
        tvSave.setOnClickListener(new OnClickListener() {
            public void onClick(View var1) {
                triggerSaveWithValidation();
            }
        });

        this.findViewById(R.id.cancel_button).setOnClickListener(new OnClickListener() {
            public void onClick(View var1) {
                Utilities.hideKeyboard(ChoosePathActivity.this);
                ChoosePathActivity.this.finish();
            }
        });

        SOEditText var5 = fileBrowser.getEditText();
        var5.setOnKeyListener(new OnKeyListener() {
            public boolean onKey(View var1, int var2x, KeyEvent var3) {
                if (var3.getAction() == KeyEvent.ACTION_DOWN && var2x == KeyEvent.KEYCODE_ENTER) {
                    triggerSaveWithValidation();
                    return true;
                } else {
                    return false;
                }
            }
        });

        var5.setOnEditorActionListener(new SOEditTextOnEditorActionListener() {
            public boolean onEditorAction(SOEditText var1, int var2x, KeyEvent var3) {
                if (var2x == 6) {
                    triggerSaveWithValidation();
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_FOLDER_PICK && resultCode == RESULT_OK && data != null) {
            Uri treeUri = data.getData();
            if (treeUri != null) {
                // Take persistent permission so the app can access this folder later
                try {
                    getContentResolver().takePersistableUriPermission(
                            treeUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                } catch (Exception e) {
                    android.util.Log.w("ChoosePathActivity", "takePersistableUriPermission failed", e);
                }
                ChoosePathActivity.selectedFolderUri = treeUri;
                String folderPath = treeUriToPath(treeUri);
                if (folderPath != null && fileBrowser != null) {
                    fileBrowser.setSelectedFolderPath(folderPath);
                }
            }
        }
    }

    /**
     * Converts a tree URI from ACTION_OPEN_DOCUMENT_TREE to a real file-system path.
     * Works for primary (internal) storage and most secondary (SD card) storage.
     */
    private String treeUriToPath(Uri treeUri) {
        try {
            String docId;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                docId = DocumentsContract.getTreeDocumentId(treeUri);
            } else {
                return null;
            }
            // docId format: "primary:Download" or "primary:" (root) or "<sdcardId>:path"
            String[] parts = docId.split(":");
            String storageType = parts[0];
            String relativePath = (parts.length > 1) ? parts[1] : "";

            String basePath;
            if ("primary".equalsIgnoreCase(storageType)) {
                basePath = Environment.getExternalStorageDirectory().getAbsolutePath();
            } else {
                // SD card or other secondary storage
                basePath = "/storage/" + storageType;
            }

            return relativePath.isEmpty() ? basePath : basePath + "/" + relativePath;
        } catch (Exception e) {
            android.util.Log.e("ChoosePathActivity", "treeUriToPath failed", e);
            return null;
        }
    }

    private boolean canProceedWithSave(FileBrowser targetBrowser) {
        if (targetBrowser == null) {
            return false;
        }
        String fileName = targetBrowser.getFileName();
        if (fileName == null || fileName.trim().isEmpty()) {
            android.widget.Toast.makeText(this, R.string.sodk_editor_invalid_file_name,
                    android.widget.Toast.LENGTH_SHORT).show();
            return false;
        }
        if (targetBrowser.getFolderAppFile() == null) {
            Utilities.hideKeyboard(this);
            android.widget.Toast.makeText(this, "Please select a folder first",
                    android.widget.Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void triggerSaveWithValidation() {
        if (isFinishing() || isDestroyed() || isSaveInProgress) {
            return;
        }
        if (finishIfMissingCallback()) {
            return;
        }
        if (!com.arkay.gkinhindi.utils.Utils.checkPermission(this)) {
            com.arkay.gkinhindi.utils.Utils.askPermission(this);
            return;
        }
        if (!canProceedWithSave(fileBrowser)) {
            return;
        }
        isSaveInProgress = true;
        AdsUtils.showRewardedAdSave(
                this,
                BuildConfig.reward_save_2ID,
                BuildConfig.reward_save,
                Constants.reward_save_2ID,
                Constants.reward_save,
                () -> completeSave(fileBrowser)
        );
    }

    private void completeSave(final FileBrowser fileBrowser) {
        isSaveInProgress = false;
        if (isFinishing() || isDestroyed() || d) {
            return;
        }
        if (!canProceedWithSave(fileBrowser)) {
            android.util.Log.w("ChoosePathActivity", "completeSave aborted: missing file name or folder");
            return;
        }
        android.util.Log.d("ChoosePathActivity", "completeSave: fileName=" + fileBrowser.getFileName());
        android.util.Log.d("ChoosePathActivity", "completeSave: folder=" + fileBrowser.getFolderAppFile().b());
        Utilities.hideKeyboard(this);
        d = true;
        try {
            dispatchSaveCallback(fileBrowser);
            finish(); // Close the selection activity after calling the callback
        } catch (Throwable e) {
            android.util.Log.e("ChoosePathActivity", "Error in a.a(fileBrowser)", e);
            throw e;
        }
    }

    public interface a {
        void a();

        void a(FileBrowser var1);
    }
}
