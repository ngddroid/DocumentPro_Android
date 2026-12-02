package com.artifex.sonui;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.util.Log;
import android.widget.Toast;

import com.arkay.gkinhindi.Constants;
import com.artifex.solib.SODoc;
import com.artifex.solib.SODocSaveListener;
import com.artifex.sonui.editor.NUIDocView;
import com.artifex.sonui.editor.PrintHelperPdf;
import com.artifex.sonui.editor.SODataLeakHandlers;
import com.artifex.sonui.editor.SOSaveAsComplete;
import com.artifex.sonui.editor.SOCustomSaveComplete;
import com.artifex.sonui.editor.Utilities;
import com.arkay.gkinhindi.R;

import java.io.File;
import java.io.IOException;

public class SaveAsPdfHandler implements SODataLeakHandlers {
    private static final String TAG = "SaveAsPdfHandler";
    private final Activity activity;
    private NUIDocView mNuiDocView;

    public SaveAsPdfHandler(Activity activity) {
        this.activity = activity;
    }

    public void setNUIDocView(NUIDocView nuiDocView) {
        this.mNuiDocView = nuiDocView;
    }

    @Override
    public void initDataLeakHandlers(Activity activity) throws IOException {
        Log.d(TAG, "initDataLeakHandlers called");
    }

    @Override
    public void finaliseDataLeakHandlers() {
        Log.d(TAG, "finaliseDataLeakHandlers called");
    }

    @Override
    public void saveAsPdfHandler(String fileName, final SODoc doc) {
        saveAsPdfHandlerInternal(fileName, doc, null, null, true);
    }

    private void saveAsPdfHandlerInternal(String fileName, final SODoc doc, final SOSaveAsComplete saveAsComplete,
            final SOCustomSaveComplete customSaveComplete, final boolean isSaveAsPdf) {
        Log.d(TAG, "saveAsPdfHandlerInternal called");

        String resolvedFileName = fileName;

        if (activity != null) {
            android.widget.TextView titleView = activity.findViewById(com.arkay.gkinhindi.R.id.tvTittle);
            if (titleView != null) {
                String uiName = titleView.getText().toString();
                if (uiName != null && !uiName.isEmpty()) {
                    resolvedFileName = uiName;
                }
            }
        }

        if (resolvedFileName == null || resolvedFileName.isEmpty()) {
            if (activity != null) {
                Intent intent = activity.getIntent();
                if (intent != null) {
                    String intentFileName = intent.getStringExtra(
                            Constants.EXTRA_SELECTED_FILE_NAME);
                    if (intentFileName != null && !intentFileName.isEmpty()) {
                        resolvedFileName = intentFileName;
                    }
                }
            }
        }

        final String latestFileName = (resolvedFileName != null) ? resolvedFileName : "";

        ChoosePathActivity.a(activity, 2, false, new ChoosePathActivity.a() {
            @Override
            public void a() {
                Log.d(TAG, "ChoosePathActivity cancelled");
                if (saveAsComplete != null) {
                    saveAsComplete.onComplete(1, null);
                }
                if (customSaveComplete != null) {
                    customSaveComplete.onComplete(1, null, false);
                }
            }

            @Override
            public void a(FileBrowser fileBrowser) {
                if (fileBrowser == null) {
                    if (saveAsComplete != null)
                        saveAsComplete.onComplete(1, null);
                    if (customSaveComplete != null)
                        customSaveComplete.onComplete(1, null, false);
                    return;
                }

                String selectedFileName = fileBrowser.getFileName();
                AppFile folderAppFile = fileBrowser.getFolderAppFile();

                if (selectedFileName == null || folderAppFile == null) {
                    if (saveAsComplete != null)
                        saveAsComplete.onComplete(1, null);
                    if (customSaveComplete != null)
                        customSaveComplete.onComplete(1, null, false);
                    return;
                }

                String selectedFolder = folderAppFile.b();
                if (selectedFolder == null) {
                    if (saveAsComplete != null)
                        saveAsComplete.onComplete(1, null);
                    if (customSaveComplete != null)
                        customSaveComplete.onComplete(1, null, false);
                    return;
                }

                String originalExtension = "";
                if (activity != null && activity.getIntent() != null) {
                    String uriStr = activity.getIntent().getStringExtra(
                            Constants.EXTRA_SELECTED_FILE_URI);
                    if (uriStr != null) {
                        int idx = uriStr.lastIndexOf('.');
                        if (idx >= 0) {
                            originalExtension = uriStr.substring(idx);
                        }
                    }
                }
                if (originalExtension.isEmpty() && selectedFileName != null) {
                    int idx = selectedFileName.lastIndexOf('.');
                    if (idx >= 0) {
                        originalExtension = selectedFileName.substring(idx);
                    }
                }

                String targetExtension = isSaveAsPdf ? ".pdf" : originalExtension;
                if (!targetExtension.isEmpty()) {
                    int lastDot = selectedFileName.lastIndexOf('.');
                    if (lastDot >= 0) {
                        selectedFileName = selectedFileName.substring(0, lastDot);
                    }
                    selectedFileName += targetExtension;
                }

                File destinationFile = new File(selectedFolder, selectedFileName);
                final String finalPath = destinationFile.getAbsolutePath();

                if (destinationFile.exists()) {
                    Utilities.yesNoMessage(
                            activity,
                            "File Exists",
                            "File already exists. Overwrite?",
                            "Yes",
                            "No",
                            new Runnable() {
                                @Override
                                public void run() {
                                    performSave(doc, finalPath, saveAsComplete, customSaveComplete, isSaveAsPdf);
                                }
                            },
                            new Runnable() {
                                @Override
                                public void run() {
                                    if (saveAsComplete != null)
                                        saveAsComplete.onComplete(1, null);
                                    if (customSaveComplete != null)
                                        customSaveComplete.onComplete(1, null, false);
                                }
                            });
                } else {
                    performSave(doc, finalPath, saveAsComplete, customSaveComplete, isSaveAsPdf);
                }
            }
        }, latestFileName);
    }

    private boolean copyFile(File source, File dest) {
        try (java.io.FileInputStream in = new java.io.FileInputStream(source);
             java.io.FileOutputStream out = new java.io.FileOutputStream(dest)) {
            byte[] buf = new byte[32768];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private boolean copyFileToSaf(Activity activity, File tempFile, Uri treeUri, String displayName, boolean isSaveAsPdf) {
        try {
            ContentResolver resolver = activity.getContentResolver();
            
            // Try to find the document if it already exists
            Uri existingUri = null;
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri)
            );
            try (android.database.Cursor c = resolver.query(
                    childrenUri,
                    new String[]{DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME},
                    null, null, null
            )) {
                if (c != null) {
                    while (c.moveToNext()) {
                        String name = c.getString(1);
                        if (displayName.equals(name)) {
                            String docId = c.getString(0);
                            existingUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to query child documents", e);
            }

            // If it exists, delete it so we can overwrite it
            if (existingUri != null) {
                try {
                    DocumentsContract.deleteDocument(resolver, existingUri);
                } catch (Exception e) {
                    Log.w(TAG, "Failed to delete existing document for overwrite", e);
                }
            }

            // Create new document in tree
            Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri)
            );
            
            String mimeType;
            if (displayName.toLowerCase().endsWith(".pdf")) {
                mimeType = "application/pdf";
            } else if (displayName.toLowerCase().endsWith(".docx")) {
                mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            } else if (displayName.toLowerCase().endsWith(".doc")) {
                mimeType = "application/msword";
            } else if (displayName.toLowerCase().endsWith(".xlsx")) {
                mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            } else if (displayName.toLowerCase().endsWith(".xls")) {
                mimeType = "application/vnd.ms-excel";
            } else if (displayName.toLowerCase().endsWith(".pptx")) {
                mimeType = "application/vnd.openxmlformats-officedocument.presentationml.presentation";
            } else if (displayName.toLowerCase().endsWith(".ppt")) {
                mimeType = "application/vnd.ms-powerpoint";
            } else {
                mimeType = "*/*";
            }

            Uri newFileUri = DocumentsContract.createDocument(
                    resolver,
                    documentUri,
                    mimeType,
                    displayName
            );

            if (newFileUri == null) {
                Log.e(TAG, "Failed to create document via SAF");
                return false;
            }

            // Write bytes
            try (java.io.InputStream in = new java.io.FileInputStream(tempFile);
                 java.io.OutputStream out = resolver.openOutputStream(newFileUri)) {
                if (out == null) {
                    Log.e(TAG, "Failed to open output stream for SAF URI");
                    return false;
                }
                byte[] buf = new byte[32768];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "copyFileToSaf failed", e);
            return false;
        }
    }

    private void performSave(SODoc doc, String path, final SOSaveAsComplete saveAsComplete,
            final SOCustomSaveComplete customSaveComplete, boolean isSaveAsPdf) {
        final Uri selectedFolderUri = ChoosePathActivity.selectedFolderUri;
        final String actualSavePath;
        final File tempFile;
        if (selectedFolderUri != null) {
            String fileName = new File(path).getName();
            tempFile = new File(activity.getCacheDir(), "temp_save_" + System.currentTimeMillis() + "_" + fileName);
            actualSavePath = tempFile.getAbsolutePath();
        } else {
            tempFile = null;
            actualSavePath = path;
        }

        final String finalSavePath;
        if (!isSaveAsPdf && mNuiDocView != null && mNuiDocView.getSession() != null 
                && mNuiDocView.getSession().getFileState() != null) {
            String internalPath = mNuiDocView.getSession().getFileState().getInternalPath();
            if (internalPath != null && !internalPath.isEmpty()) {
                finalSavePath = internalPath;
            } else {
                finalSavePath = actualSavePath;
            }
        } else {
            finalSavePath = actualSavePath;
        }

        SODocSaveListener saveListener = new SODocSaveListener() {
            @Override
            public void onComplete(int result, int error) {
                Log.d(TAG, "save onComplete: result=" + result + ", error=" + error);
                if (result == 0) {
                    if (!finalSavePath.equals(actualSavePath)) {
                        boolean copied = copyFile(new File(finalSavePath), new File(actualSavePath));
                        if (!copied) {
                            activity.runOnUiThread(() -> {
                                Toast.makeText(activity, "Error writing to destination folder", Toast.LENGTH_LONG).show();
                                if (saveAsComplete != null)
                                    saveAsComplete.onComplete(1, null);
                                if (customSaveComplete != null)
                                    customSaveComplete.onComplete(1, null, false);
                            });
                            if (tempFile != null && tempFile.exists()) {
                                tempFile.delete();
                            }
                            return;
                        }
                    }
                    if (mNuiDocView instanceof com.artifex.sonui.editor.NUIDocViewPdf) {
                        ((com.artifex.sonui.editor.NUIDocViewPdf) mNuiDocView).flattenAnnotationsIntoPdf(actualSavePath);
                    }

                    if (selectedFolderUri != null && tempFile != null) {
                        boolean copiedToSaf = copyFileToSaf(activity, tempFile, selectedFolderUri, new File(path).getName(), isSaveAsPdf);
                        if (!copiedToSaf) {
                            activity.runOnUiThread(() -> {
                                Toast.makeText(activity, "Error writing to destination folder via SAF", Toast.LENGTH_LONG).show();
                                if (saveAsComplete != null)
                                    saveAsComplete.onComplete(1, null);
                                if (customSaveComplete != null)
                                    customSaveComplete.onComplete(1, null, false);
                            });
                            if (tempFile.exists()) {
                                tempFile.delete();
                            }
                            return;
                        }
                        if (tempFile.exists()) {
                            tempFile.delete();
                        }
                    }

                    final File file = new File(path);
                    final String fileName = file.getName();
                    activity.runOnUiThread(() -> {
                        Toast.makeText(activity, "File saved successfully", Toast.LENGTH_LONG).show();
                    });
                    // Defer direct update so SDK can finish any internal cleanup first
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        if (activity.isFinishing() || activity.isDestroyed())
                            return;

                        // Stay on current document, update footer and state directly
                        android.widget.TextView titleView = activity
                                .findViewById(com.arkay.gkinhindi.R.id.tvTittle);
                        if (titleView != null) {
                            titleView.setText(fileName);
                        }
                        Intent intent = activity.getIntent();
                        if (intent != null) {
                            intent.putExtra(
                                    Constants.EXTRA_SELECTED_FILE_URI,
                                    path);
                            intent.putExtra(
                                    Constants.EXTRA_SELECTED_FILE_NAME,
                                    fileName);
                        }
                        if (mNuiDocView != null) {
                            mNuiDocView.setDocSaved(true);
                            if (mNuiDocView.getSession() != null && mNuiDocView.getSession().getFileState() != null) {
                                mNuiDocView.getSession().getFileState().setHasChanges(false);
                            }
                        }
                        try {
                            if (path != null && !path.contains("temp_save_")) {
                                com.arkay.gkinhindi.database.DatabaseHelper.getInstance(activity).addRecentDocument_DatabaseHelper(path);
                                File savedFile = new File(path);
                                if (savedFile.exists() && savedFile.length() > 0) {
                                    com.arkay.gkinhindi.database.DocumentTracker.getInstance(activity).recordDocument(savedFile, com.arkay.gkinhindi.database.DocumentTracker.SOURCE_PROCESSED);
                                    com.arkay.gkinhindi.utils.Utils.registerCreatedPdf(activity, savedFile);
                                }
                            }
                        } catch (Exception ignored) {}
                        if (saveAsComplete != null) {
                            saveAsComplete.onComplete(0, path);
                        }
                        if (customSaveComplete != null) {
                            customSaveComplete.onComplete(0, path, true);
                        }
                    }, 200);
                } else {
                    activity.runOnUiThread(() -> {
                        Toast.makeText(activity, "Error saving file: " + error, Toast.LENGTH_LONG).show();
                        if (saveAsComplete != null)
                            saveAsComplete.onComplete(1, null);
                        if (customSaveComplete != null)
                            customSaveComplete.onComplete(1, null, false);
                    });
                    if (tempFile != null && tempFile.exists()) {
                        tempFile.delete();
                    }
                }
            }
        };

        if (mNuiDocView instanceof com.artifex.sonui.editor.NUIDocViewPdf) {
            ((com.artifex.sonui.editor.NUIDocViewPdf) mNuiDocView).saveCustomAnnotations(finalSavePath);
        }

        if (isSaveAsPdf) {
            doc.b(finalSavePath, true, saveListener);
        } else {
            doc.a(finalSavePath, saveListener);
        }
    }

    @Override
    public void postSaveHandler(SOSaveAsComplete var1) {
        Log.d(TAG, "postSaveHandler called");
        if (var1 != null) {
            var1.onComplete(0, null);
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        Log.d(TAG, "onActivityResult called");
        if (requestCode == Constants.REQUEST_CODE_INSERT_IMAGE) {
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                Uri selectedUri = data.getData();
                if (mNuiDocView != null) {
                    insertImageFromUri(selectedUri);
                }
            }
        }
    }

    private void insertImageFromUri(Uri uri) {
        String filename = com.arkay.gkinhindi.utils.Utils.getFileNameFromUri(uri, activity.getContentResolver());
        File tempFolder = new File(activity.getExternalFilesDir(null), "temp_images");
        if (!tempFolder.exists()) {
            tempFolder.mkdirs();
        }

        File destFile = new File(tempFolder, filename);
        com.arkay.gkinhindi.utils.Utils.copy(activity, uri, destFile.getAbsolutePath());

        if (mNuiDocView != null) {
            mNuiDocView.doInsertImage(destFile.getAbsolutePath());
        }
    }

    @Override
    public void insertImageHandler(NUIDocView nuiDocView) {
        Log.d(TAG, "insertImageHandler called");
        this.mNuiDocView = nuiDocView;
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        activity.startActivityForResult(Intent.createChooser(intent, "Select Image"),
                Constants.REQUEST_CODE_INSERT_IMAGE);
    }

    @Override
    public void insertPhotoHandler(NUIDocView nuiDocView) {
        Log.d(TAG, "insertPhotoHandler called");
        insertImageHandler(nuiDocView);
    }

    @Override
    public void pauseHandler(SODoc doc, boolean hasBeenModified) {
        Log.d(TAG, "pauseHandler called");
    }

    @Override
    public void openInHandler(String var1, SODoc var2) {
        Log.d(TAG, "openInHandler called");
    }

    @Override
    public void openPdfInHandler(String var1, SODoc var2) {
        Log.d(TAG, "openPdfInHandler called");
    }

    @Override
    public void printHandler(final SODoc var1) {
        Log.d(TAG, "printHandler called");
        if (activity == null || activity.isFinishing()) {
            return;
        }

        String path = null;
        if (mNuiDocView != null && mNuiDocView.getSession() != null && mNuiDocView.getSession().getFileState() != null) {
            path = mNuiDocView.getSession().getFileState().getOpenedPath();
            if (path == null) {
                path = mNuiDocView.getSession().getFileState().getUserPath();
            }
        }

        if (path != null && path.toLowerCase().endsWith(".pdf")) {
            File pdfFile = new File(path);
            if (pdfFile.exists() && pdfFile.canRead()) {
                com.arkay.gkinhindi.docHelper.PdfPrintUtils.printPdf_Utils(activity, Uri.fromFile(pdfFile));
                return;
            }
        }

        boolean isImage = (path != null && (path.toLowerCase().endsWith(".png") || path.toLowerCase().endsWith(".jpg") 
                || path.toLowerCase().endsWith(".jpeg") || path.toLowerCase().endsWith(".gif") 
                || path.toLowerCase().endsWith(".bmp") || path.toLowerCase().endsWith(".webp")));
        if (isImage) {
            try {
                PrintHelperPdf.setPrinting(false);
                File imgFile = new File(path);
                Bitmap bitmap = null;
                if (imgFile.exists() && imgFile.canRead()) {
                    bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                }
                final Bitmap bmp = bitmap;
                final File finalImgFile = imgFile;
                activity.runOnUiThread(() -> {
                    try {
                        androidx.print.PrintHelper printHelper = new androidx.print.PrintHelper(activity);
                        printHelper.setScaleMode(androidx.print.PrintHelper.SCALE_MODE_FIT);
                        if (bmp != null) {
                            printHelper.printBitmap(finalImgFile.getName(), bmp);
                        } else {
                            printHelper.printBitmap(finalImgFile.getName(), Uri.fromFile(finalImgFile));
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(activity, "Error printing image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
                return;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        boolean isTxt = (path != null && path.toLowerCase().endsWith(".txt"));
        if (isTxt) {
            Log.d(TAG, "printHandler: printing TXT via PdfPrintUtils.printTxt_Utils for path: " + path);
            com.arkay.gkinhindi.docHelper.PdfPrintUtils.printTxt_Utils(activity, Uri.fromFile(new File(path)));
            return;
        }

        if (var1 != null) {
            final File tempPdf = new File(activity.getCacheDir(), "print_temp_" + System.currentTimeMillis() + ".pdf");
            var1.b(tempPdf.getAbsolutePath(), true, new SODocSaveListener() {
                @Override
                public void onComplete(int result, int error) {
                    if (result == 0 && tempPdf.exists()) {
                        activity.runOnUiThread(() -> {
                            com.arkay.gkinhindi.docHelper.PdfPrintUtils.printPdf_Utils(activity, Uri.fromFile(tempPdf));
                        });
                    } else {
                        activity.runOnUiThread(() -> {
                            Toast.makeText(activity, "Unable to prepare document for printing", Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            });
        } else if (path != null) {
            File docFile = new File(path);
            if (docFile.exists()) {
                com.arkay.gkinhindi.docHelper.PdfPrintUtils.printPdf_Utils(activity, Uri.fromFile(docFile));
            }
        }
    }

    @Override
    public void saveAsHandler(String fileName, SODoc doc, SOSaveAsComplete completion) {
        Log.d(TAG, "saveAsHandler called");
        saveAsPdfHandlerInternal(fileName, doc, completion, null, false);
    }

    @Override
    public void shareHandler(String var1, SODoc var2) {
        Log.d(TAG, "shareHandler called");
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/*");
            intent.putExtra(Intent.EXTRA_STREAM, Uri.fromFile(new File(var1)));
            String appUrl = com.arkay.gkinhindi.Constants.getAppStoreUrl(activity);
            String shareMessage = String.format(activity.getString(R.string.custom_share_message), appUrl);
            intent.putExtra(Intent.EXTRA_TEXT, shareMessage);
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.share_file_using_title)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void customSaveHandler(String fileName, SODoc doc, String var3, SOCustomSaveComplete completion)
            throws IOException {
        Log.d(TAG, "customSaveHandler called");
        saveAsPdfHandlerInternal(fileName, doc, null, completion, false);
    }

    @Override
    public void doInsert() {
        Log.d(TAG, "doInsert called");
    }

    @Override
    public void launchUrlHandler(String url) {
        Log.d(TAG, "launchUrlHandler called: " + url);
    }
}