package com.arkay.gkinhindi.utils;

import static android.os.Build.VERSION.SDK_INT;
import static com.arkay.gkinhindi.Constants.REQUEST_CODE_MANAGE_ALL_FILES;
import static com.arkay.gkinhindi.Constants.REQUEST_CODE_STORAGE_PERMISSION;

import android.Manifest;
import android.animation.Keyframe;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Resources;
import android.database.Cursor;
import android.database.CursorIndexOutOfBoundsException;
import android.graphics.Bitmap;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Icon;
import android.graphics.pdf.PdfRenderer;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import android.webkit.MimeTypeMap;
import java.util.Locale;

import com.itextpdf.text.DocumentException;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;
import com.itextpdf.text.pdf.PdfWriter;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.adapter_reader.FileListAdapter;
import com.arkay.gkinhindi.adapter_reader.MergeFileSelectionAdapter;

import com.arkay.gkinhindi.database.DatabaseHelper;
import com.arkay.gkinhindi.database.DocumentTracker;
import com.arkay.gkinhindi.viewmodel.DataSingletonRecent;
import com.arkay.gkinhindi.clickListener.MoreClickListener;
import com.arkay.gkinhindi.clickListener.OnConfirmClickListener;
import com.arkay.gkinhindi.clickListener.SortingListener;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import com.arkay.gkinhindi.ui.activities.DocumentListActivity;
import com.arkay.gkinhindi.ui.activities.MainActivity;
import com.arkay.gkinhindi.ui.activities.SplashScreenActivity;
import com.arkay.gkinhindi.ui.activities.ViewOfficeActivity;
import com.arkay.gkinhindi.ui.dialog.ActionConfirmDialog;
import com.arkay.gkinhindi.ui.dialog.AppLoadingDialog;
import com.arkay.gkinhindi.ui.dialog.MoreDialog;
import com.arkay.gkinhindi.ui.dialog.RequestPermissionDialog;
import com.arkay.gkinhindi.ui.dialog.AppRateDialog;
import com.arkay.gkinhindi.ui.dialog.SortOptionsDialog;
import com.shockwave.pdfium.PdfPasswordException;
import com.shockwave.pdfium.PdfiumCore;
import com.tom_roush.pdfbox.pdmodel.PDDocument;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Objects;

public class Utils {
    public static String getFileNameFromUri(Uri uri) {

        String fileName = null;

        if (uri != null) {
            String path = uri.getPath();
            if (path != null) {
                File file = new File(path);
                fileName = file.getName();
            }
        }
        return fileName;
    }

    public static void copyFile(Context context, Uri sourceUri, String destinationPath) {
        try (InputStream in = context.getContentResolver().openInputStream(sourceUri);
                OutputStream out = new FileOutputStream(destinationPath)) {

            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        } catch (IOException | SecurityException e) {
            e.printStackTrace();
        }
    }

    public static boolean isTabletDevice(Context context) {
        return context.getResources().getBoolean(R.bool.isTablet);
    }

    public static void deleteFilesRecursively(String str) {
        File file = new File(str);
        if (file.exists() && file.isDirectory()) {
            StringBuilder sb = new StringBuilder();
            sb.append("find ");
            sb.append(str);
            sb.append(" -xdev -mindepth 1 -delete");
            try {
                Runtime.getRuntime().exec(sb.toString());
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void registerCreatedPdf(Context context, File file) {
        if (context == null || file == null || !file.exists() || file.length() == 0) return;
        try {
            DocumentTracker.getInstance(context).recordDocument(file, DocumentTracker.SOURCE_PROCESSED);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static PDFReaderModel unlockPdfFile(PDFReaderModel pdfModel, String password) throws Exception {
        if (pdfModel == null || pdfModel.getAbsolutePath_PDFModel() == null) {
            throw new IllegalArgumentException("PDF model or path is null");
        }
        String path = Constants.DIRECTORY_LOCKED_PDF;
        File file2 = new File(path);
        if (!file2.exists()) {
            file2.mkdirs();
        }
        String cleanName = pdfModel.getName_PDFModel();
        if (cleanName == null || cleanName.trim().isEmpty()) {
            cleanName = "Document.pdf";
        }
        String outputFileName = cleanName.startsWith("Locked") ? "Unlock_" + cleanName.substring(6) : "Unlock_" + cleanName;
        if (!outputFileName.toLowerCase().endsWith(".pdf")) {
            outputFileName = outputFileName + ".pdf";
        }
        String filePathNeW = path + outputFileName;

        PDDocument document = null;
        try {
            document = PDDocument.load(new File(pdfModel.getAbsolutePath_PDFModel()), password);
            document.setAllSecurityToBeRemoved(true);
            document.save(filePathNeW);
        } finally {
            if (document != null) {
                try {
                    document.close();
                } catch (IOException ignored) {}
            }
        }

        final File file = new File(filePathNeW);
        if (!file.exists() || file.length() == 0) {
            throw new IOException("Failed to save unlocked PDF");
        }

        PDFReaderModel fileHolderModel = new PDFReaderModel();
        fileHolderModel.setName_PDFModel(file.getName());
        fileHolderModel.setAbsolutePath_PDFModel(file.getAbsolutePath());
        fileHolderModel.setFileUri_PDFModel(file.getAbsolutePath());
        fileHolderModel.setProtected_PDFModel(false);
        fileHolderModel.setLength_PDFModel(file.length());
        fileHolderModel.setLastModified_PDFModel(file.lastModified());
        fileHolderModel.setDirectory_PDFModel(file.isDirectory());
        return fileHolderModel;
    }

    public static boolean encryptPdfFile(String srcFile, String fileNameNew, String password) {

        byte[] USER = password.getBytes();
        byte[] OWNER = "Hi".getBytes();
        String path = Constants.DIRECTORY_LOCKED_PDF;
        File file2 = new File(path);
        if (!file2.exists()) {
            file2.mkdirs();
        }
        String filePathNeW = path + "Locked" + fileNameNew;

        try {
            PdfReader reader = new PdfReader(srcFile);
            PdfStamper stamper = new PdfStamper(reader, new FileOutputStream(filePathNeW));
            stamper.setEncryption(USER, OWNER, PdfWriter.ALLOW_PRINTING,
                    PdfWriter.ENCRYPTION_AES_128 | PdfWriter.DO_NOT_ENCRYPT_METADATA);
            stamper.close();
            reader.close();
            return true;
        } catch (IOException | DocumentException e) {
            return false;
        }
    }

    public static String removeFileExtension(String str) {
        String fileSeparator = System.getProperty("file.separator");
        if (fileSeparator == null) {
            fileSeparator = "/";
            // You can replace "/" with "\\" if you're specifically targeting Windows
            // environments.
        }
        int lastIndexOf = str.lastIndexOf(fileSeparator);
        if (lastIndexOf != -1) {
            str = str.substring(lastIndexOf + 1);
        }
        int lastIndexOf2 = str.lastIndexOf(".");
        if (lastIndexOf2 == -1) {
            return str;
        }
        return str.substring(0, lastIndexOf2);
    }

    public static int getPageCountPDF(File pdfFile) {
        int pageCount = 0;
        try {
            // Mở tệp PDF
            PDDocument document = PDDocument.load(pdfFile);
            // Lấy số trang
            pageCount = document.getNumberOfPages();
            // Đóng tệp PDF
            document.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return pageCount;
    }

    public static void displayPDFThumbnail(Context context, File pdfFile, ImageView imageView) {
        ParcelFileDescriptor fileDescriptor = null;
        PdfRenderer renderer = null;
        PdfRenderer.Page page = null;
        try {
            if (!pdfFile.exists() || !pdfFile.canRead()) {
                throw new IOException("File does not exist or cannot be read.");
            }

            fileDescriptor = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);

            renderer = new PdfRenderer(fileDescriptor);

            if (renderer.getPageCount() <= 0) {
                throw new IllegalArgumentException("PDF has no pages.");
            }
            page = renderer.openPage(0);
            Bitmap bitmap = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);

            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);

            imageView.setImageBitmap(bitmap);

        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
        } finally {
            // Close the page if it was opened
            if (page != null) {
                page.close();
            }
            // Close the renderer if it was created
            if (renderer != null) {
                renderer.close();
            }
            // Close the file descriptor if it was opened
            if (fileDescriptor != null) {
                try {
                    fileDescriptor.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static ArrayList<PDFReaderModel> getAppPdfFiles(Context context, boolean lockedOnly) {
        ArrayList<PDFReaderModel> result = new ArrayList<>();
        if (context == null) return result;

        LinkedHashMap<String, PDFReaderModel> pdfMap = new LinkedHashMap<>();

        // 1. Tracked paths recorded in DocumentTracker (opened or processed by app)
        try {
            ArrayList<String> trackedPaths = DocumentTracker.getInstance(context).getAllTrackedPaths();
            if (trackedPaths != null) {
                for (String path : trackedPaths) {
                    addPdfFileIfValid(context, new File(path), lockedOnly, pdfMap);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 2. History paths recorded in DatabaseHelper
        try {
            ArrayList<String> historyPaths = DatabaseHelper.getInstance(context).getAllHistoryPaths_DatabaseHelper();
            if (historyPaths != null) {
                for (String path : historyPaths) {
                    addPdfFileIfValid(context, new File(path), lockedOnly, pdfMap);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        result.addAll(pdfMap.values());
        result.sort((d1, d2) -> Long.compare(d2.getLastModified_PDFModel(), d1.getLastModified_PDFModel()));
        return result;
    }

    private static void addPdfFilesFromDirectory(Context context, File dir, boolean lockedOnly, LinkedHashMap<String, PDFReaderModel> pdfMap, int depth) {
        if (depth > 5 || dir == null || !dir.exists() || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    addPdfFilesFromDirectory(context, file, lockedOnly, pdfMap, depth + 1);
                } else {
                    addPdfFileIfValid(context, file, lockedOnly, pdfMap);
                }
            }
        }
    }

    private static void addPdfFileIfValid(Context context, File file, boolean lockedOnly, LinkedHashMap<String, PDFReaderModel> pdfMap) {
        if (file == null || !file.exists() || !file.isFile() || file.length() == 0) return;
        String name = file.getName().toLowerCase();
        if (!name.endsWith(".pdf")) return;

        String absPath = file.getAbsolutePath();
        if (pdfMap.containsKey(absPath)) return;

        boolean isProtected = checkHavePassword(context, file);
        if (lockedOnly == isProtected) {
            PDFReaderModel model = new PDFReaderModel();
            model.setName_PDFModel(file.getName());
            model.setAbsolutePath_PDFModel(absPath);
            model.setFileUri_PDFModel(absPath);
            model.setProtected_PDFModel(isProtected);
            model.setLength_PDFModel(file.length());
            model.setLastModified_PDFModel(file.lastModified());
            model.setDirectory_PDFModel(file.isDirectory());
            pdfMap.put(absPath, model);
        }
    }

    public static ArrayList<PDFReaderModel> getUnLockPDF(Context mContext) {
        return getAppPdfFiles(mContext, false);
    }

    public static ArrayList<PDFReaderModel> getLockPDF(Context mContext) {
        return getAppPdfFiles(mContext, true);
    }

    public static boolean checkHavePassword(Context context, File file) {
        if (file == null || !file.exists()) return false;
        ParcelFileDescriptor pfd = null;
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            if (pfd != null) {
                new PdfiumCore(context).newDocument(pfd);
            }
            return false;
        } catch (PdfPasswordException e) {
            return true;
        } catch (Exception e2) {
            e2.printStackTrace();
            return false;
        } finally {
            if (pfd != null) {
                try {
                    pfd.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static boolean checkHavePassword(Context context, Uri uri) {
        if (context == null || uri == null) return false;
        if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
            return checkHavePassword(context, new File(uri.getPath()));
        }
        ParcelFileDescriptor pfd = null;
        try {
            pfd = context.getContentResolver().openFileDescriptor(uri, Constants.STYLE_ROMAN_LOWER);
            if (pfd != null) {
                new PdfiumCore(context).newDocument(pfd);
            }
            return false;
        } catch (PdfPasswordException e) {
            return true;
        } catch (IOException e2) {
            e2.printStackTrace();
            return true;
        } catch (UnsatisfiedLinkError error) {
            error.printStackTrace();
            return false;
        } catch (Exception e3) {
            e3.printStackTrace();
            return false;
        } finally {
            if (pfd != null) {
                try {
                    pfd.close();
                } catch (IOException ignored) {}
            }
        }
    }

    public static CharSequence setToolBarPdfCreated(Context mContext) {
        SpannableString first = new SpannableString("PDF");
        SpannableString second = new SpannableString(mContext.getString(R.string.pdf_created_toolbar));
        SpannableString empty = new SpannableString(" ");
        first.setSpan(new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.colorAccent)), 0, first.length(),
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        second.setSpan(new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.colorTextPrimary)), 0,
                second.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return TextUtils.concat(first, empty, second);

    }

    public static void shareImage(Context context, String filePath) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            String appUrl = com.arkay.gkinhindi.Constants.getAppStoreUrl(context);
            String shareMessage = String.format(context.getString(R.string.custom_share_message), appUrl);
            intent.putExtra(Intent.EXTRA_TEXT, shareMessage);
            String path = MediaStore.Images.Media.insertImage(context.getContentResolver(), filePath, "", null);
            Uri screenshotUri = Uri.parse(path);
            intent.putExtra(Intent.EXTRA_STREAM, screenshotUri);
            intent.setType("image/*");
            context.startActivity(
                    Intent.createChooser(intent, context.getResources().getString(R.string.share_file_via)));
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static void showConfirmDialog(Activity mContext, int typeConfirm, OnConfirmClickListener listener) {
        if (mContext == null) {
            return;
        }
        ActionConfirmDialog dialog = new ActionConfirmDialog(mContext, typeConfirm, listener);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();

    }

    public static String getFileNameFromUri(Uri contentUri, ContentResolver contentResolver) {
        try {
            String filePath;
            String[] filePathColumn = { MediaStore.MediaColumns.DISPLAY_NAME };
            Cursor cursor = contentResolver.query(contentUri, filePathColumn, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int columnIndex = cursor.getColumnIndex(filePathColumn[0]);
                filePath = cursor.getString(columnIndex);
                cursor.close();
                return filePath;
            }
            // cursor.moveToFirst();
        } catch (SecurityException | CursorIndexOutOfBoundsException e) {
            e.printStackTrace();
            return null;
        }

        return null;
    }

    public static void copy(Context mContext, Uri source, String destination) {
        InputStream in = null;
        OutputStream out = null;
        try {
            in = mContext.getContentResolver().openInputStream(source);
            out = new FileOutputStream(destination);
            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        } catch (IOException | SecurityException e) {
            e.printStackTrace();
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            if (out != null) {
                try {
                    out.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public static void searchDocument(String string, ArrayList<DocumentModel> itemList, FileListAdapter adapter) {
        ArrayList<DocumentModel> arrayList = new ArrayList<>();
        for (DocumentModel documentModel : itemList) {
            if (documentModel.getFileName_DocModel().toLowerCase().contains(string.toLowerCase())) {
                arrayList.add(documentModel);
            }
        }
        adapter.filter(arrayList);
    }

    public static void searchPDFReaderModel(String string, ArrayList<PDFReaderModel> itemList,
            MergeFileSelectionAdapter adapter) {
        ArrayList<PDFReaderModel> arrayList = new ArrayList<>();
        for (PDFReaderModel model : itemList) {
            if (model.getName_PDFModel().toLowerCase().contains(string.toLowerCase())) {
                arrayList.add(model);
            }
        }
        adapter.filter(arrayList);
    }

    public static ArrayList<PDFReaderModel> getCreatedPdf(File directory) {
        ArrayList<PDFReaderModel> pdfList = new ArrayList<>();
        if (directory != null && directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && file.length() > 0 && file.getName().toLowerCase().endsWith(".pdf")) {
                        PDFReaderModel fileHolderModel = new PDFReaderModel();
                        fileHolderModel.setName_PDFModel(file.getName());
                        fileHolderModel.setAbsolutePath_PDFModel(file.getAbsolutePath());
                        fileHolderModel.setFileUri_PDFModel(file.getAbsolutePath());
                        fileHolderModel.setLength_PDFModel(file.length());
                        fileHolderModel.setLastModified_PDFModel(file.lastModified());
                        fileHolderModel.setDirectory_PDFModel(file.isDirectory());
                        pdfList.add(fileHolderModel);
                    }
                }
            }
        }
        pdfList.sort((d1, d2) -> Long.compare(d2.getLastModified_PDFModel(), d1.getLastModified_PDFModel()));
        return pdfList;
    }

    /**
     * Resolves a media content URI from a file path using MediaStore.
     */
    public static Uri getMediaUriFromPath(Context context, String path) {
        if (context == null || path == null) return null;
        try {
            Uri collection;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL);
            } else {
                collection = MediaStore.Files.getContentUri("external");
            }
            String[] projection = new String[]{MediaStore.Files.FileColumns._ID};
            String selection = MediaStore.Files.FileColumns.DATA + "=?";
            String[] selectionArgs = new String[]{path};
            try (Cursor cursor = context.getContentResolver().query(collection, projection, selection, selectionArgs, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idCol = cursor.getColumnIndex(MediaStore.Files.FileColumns._ID);
                    if (idCol >= 0) {
                        long id = cursor.getLong(idCol);
                        return ContentUris.withAppendedId(collection, id);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Copies a file into the app's internal docs_cache directory so the Artifex SDK
     * can always read it. Falls back to the original file on any error.
     */
    public static File copyToCache(Context context, File sourceFile) {
        if (sourceFile == null || context == null) {
            return sourceFile;
        }
        try {
            File cacheDir = new File(context.getCacheDir(), "docs_cache");
            if (!cacheDir.exists()) cacheDir.mkdirs();
            File cachedFile = new File(cacheDir, sourceFile.getName());
            if (sourceFile.getAbsolutePath().equals(cachedFile.getAbsolutePath())) {
                if (sourceFile.exists() && sourceFile.length() > 0) {
                    return sourceFile;
                }
            }
            if (cachedFile.exists()) cachedFile.delete();

            java.io.InputStream in = null;
            if (sourceFile.exists() && sourceFile.canRead()) {
                try {
                    in = new java.io.FileInputStream(sourceFile);
                } catch (Exception ignored) {}
            }
            if (in == null) {
                Uri mediaUri = getMediaUriFromPath(context, sourceFile.getAbsolutePath());
                if (mediaUri != null) {
                    try {
                        in = context.getContentResolver().openInputStream(mediaUri);
                    } catch (Exception ignored) {}
                }
            }

            if (in != null) {
                try (java.io.InputStream is = in;
                     java.io.FileOutputStream out = new java.io.FileOutputStream(cachedFile)) {
                    byte[] buf = new byte[32768];
                    int len;
                    while ((len = is.read(buf)) > 0) out.write(buf, 0, len);
                    out.flush();
                }
                if (cachedFile.exists() && cachedFile.length() > 0) {
                    return cachedFile;
                }
            }
            return sourceFile;
        } catch (Exception e) {
            e.printStackTrace();
            return sourceFile;
        }
    }

    public static String getMimeType(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return null;
        }
        int dot = filePath.lastIndexOf('.');
        if (dot >= 0 && dot < filePath.length() - 1) {
            String ext = filePath.substring(dot + 1).toLowerCase(Locale.ROOT);
            return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        }
        return null;
    }

    public static void openFile(Activity mContext, DocumentModel document) {
        if (mContext == null || mContext.isFinishing()) {
            return;
        }
        if (document == null || document.getFileUri_DocModel() == null || document.getFileUri_DocModel().trim().isEmpty()) {
            Toast.makeText(mContext, "Document path is invalid.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            File file = new File(document.getFileUri_DocModel());
            if (!file.exists()) {
                Toast.makeText(mContext, "File does not exist.", Toast.LENGTH_SHORT).show();
                return;
            }

            DatabaseHelper.getInstance(mContext).addRecentDocument_DatabaseHelper(file.getAbsolutePath());
            DocumentTracker.getInstance(mContext).recordDocument(file, DocumentTracker.SOURCE_OPENED);
            File cachedFile = copyToCache(mContext, file);
            if (cachedFile == null || !cachedFile.exists()) {
                cachedFile = file;
            }

            Uri uri;
            try {
                uri = FileProvider.getUriForFile(
                        mContext,
                        mContext.getPackageName() + ".provider",
                        cachedFile
                );
            } catch (Exception e) {
                uri = Uri.fromFile(cachedFile);
            }

            Intent intent = new Intent(mContext, ViewOfficeActivity.class);
            intent.setAction(Intent.ACTION_VIEW);
            String mimeType = getMimeType(cachedFile.getAbsolutePath());
            if (mimeType != null && !mimeType.trim().isEmpty()) {
                intent.setDataAndType(uri, mimeType);
            } else {
                intent.setData(uri);
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.putExtra(Constants.EXTRA_SELECTED_FILE_URI, file.getAbsolutePath());
            intent.putExtra(Constants.EXTRA_SELECTED_FILE_NAME, file.getName());
            intent.putExtra("STARTED_FROM_EXPLORER", true);
            intent.putExtra("IS_TEMPLATE", false);
            intent.putExtra("START_PAGE", 0);
            mContext.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(mContext, "Failed to open document. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openFile(Activity mContext, File file) {
        if (mContext == null || mContext.isFinishing()) {
            return;
        }
        if (file == null || !file.exists()) {
            Toast.makeText(mContext, "File does not exist.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            DatabaseHelper.getInstance(mContext).addRecentDocument_DatabaseHelper(file.getAbsolutePath());
            DocumentTracker.getInstance(mContext).recordDocument(file, DocumentTracker.SOURCE_OPENED);
            File cachedFile = copyToCache(mContext, file);
            if (cachedFile == null || !cachedFile.exists()) {
                cachedFile = file;
            }

            Uri uri;
            try {
                uri = FileProvider.getUriForFile(
                        mContext,
                        mContext.getPackageName() + ".provider",
                        cachedFile
                );
            } catch (Exception e) {
                uri = Uri.fromFile(cachedFile);
            }

            Intent intent = new Intent(mContext, ViewOfficeActivity.class);
            intent.setAction(Intent.ACTION_VIEW);
            String mimeType = getMimeType(cachedFile.getAbsolutePath());
            if (mimeType != null && !mimeType.trim().isEmpty()) {
                intent.setDataAndType(uri, mimeType);
            } else {
                intent.setData(uri);
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.putExtra(Constants.EXTRA_SELECTED_FILE_URI, file.getAbsolutePath());
            intent.putExtra(Constants.EXTRA_SELECTED_FILE_NAME, file.getName());
            intent.putExtra("STARTED_FROM_EXPLORER", true);
            intent.putExtra("IS_TEMPLATE", false);
            intent.putExtra("START_PAGE", 0);
            mContext.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(mContext, "Failed to open document. Please try again.", Toast.LENGTH_SHORT).show();
        }
    }

    public static CharSequence setAppName(Context mContext) {
        SpannableString first = new SpannableString("Document");
        SpannableString second = new SpannableString(" Read");
        first.setSpan(new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.app_primary_text)), 0,
                first.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        second.setSpan(new ForegroundColorSpan(ContextCompat.getColor(mContext, R.color.app_ppt_list_bg)), 0,
                second.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return TextUtils.concat(first, second);
    }

    public static ObjectAnimator startAnim(View view) {

        int dimensionPixelOffset = view.getResources().getDimensionPixelOffset(R.dimen.dp_5);
        float f = (float) (-dimensionPixelOffset);

        float f2 = (float) dimensionPixelOffset;
        return ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofKeyframe(View.TRANSLATION_X, Keyframe.ofFloat(0.0f, 0.0f),
                        Keyframe.ofFloat(0.1f, f), Keyframe.ofFloat(0.26f, f2), Keyframe.ofFloat(0.42f, f),
                        Keyframe.ofFloat(0.58f, f2), Keyframe.ofFloat(0.74f, f), Keyframe.ofFloat(0.9f, f2),
                        Keyframe.ofFloat(1.0f, 0.0f)))
                .setDuration(500);
    }

    public static String removeExtension(String str) {
        int lastIndexOf = str.lastIndexOf(Objects.requireNonNull(System.getProperty("file.separator")));
        if (lastIndexOf != -1) {
            str = str.substring(lastIndexOf + 1);
        }
        int lastIndexOf2 = str.lastIndexOf(".");
        if (lastIndexOf2 == -1) {
            return str;
        }
        return str.substring(0, lastIndexOf2);
    }

    public static boolean isFileNameValid(String str) {
        String trim = str.trim();
        return !TextUtils.isEmpty(trim) && trim.matches("[a-zA-Z0-9-_ ]*");
    }

    public static void rateApp(Context mContext) {
        try {
            Uri marketUri = Uri.parse("market://details?id=" + mContext.getPackageName());
            mContext.startActivity(new Intent(Intent.ACTION_VIEW, marketUri));
        } catch (ActivityNotFoundException e) {
            e.printStackTrace();
        }

    }

    public static ArrayList<DocumentModel> countFile(Context mContext, String whereClause) {
        ArrayList<DocumentModel> arrayList = new ArrayList<>();
        Uri collection;
        final String[] projection = new String[] {
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATE_ADDED,
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.MIME_TYPE,
        };
        final String sortOrder = MediaStore.Files.FileColumns.DATE_ADDED + " DESC";

        // final String mimeType =
        // MimeTypeMap.getSingleton().getMimeTypeFromExtension("doc");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL);
        } else {
            collection = MediaStore.Files.getContentUri("external");
        }
        try (Cursor cursor = mContext.getContentResolver().query(collection, projection, whereClause, null,
                sortOrder)) {
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    int columnData = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA);
                    int columnName = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME);
                    do {
                        String file_path = cursor.getString(columnData);
                        String file_name = cursor.getString(columnName);

                        // you can get your pdf files
                        final File file = new File(file_path);
                        if (file_name == null) {
                            break;
                        }
                        if (file.length() != 0) {
                            DocumentModel document = new DocumentModel();
                            document.setFileName_DocModel(file.getName());
                            document.setFileUri_DocModel(file.getAbsolutePath());
                            document.setLength_DocModel(file.length());
                            document.setSrcImage_DocModel(getDocumentSrc(file));
                            document.setLastModified_DocModel(file.lastModified());

                            arrayList.add(document);
                        }
                    } while (cursor.moveToNext());
                }
            }

        }
        return arrayList;
    }

    public static String formatDateToHumanReadable(Long l) {
        return new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(new Date(l));
    }

    public static void chooseFileManager(Activity activity) {
        chooseFileManager(activity, Constants.FILE_TYPE_ALL);
    }

    public static void chooseFileManager(Activity activity, int fileType) {
        if (activity == null) return;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);

        switch (fileType) {
            case Constants.FILE_TYPE_PDF:
                intent.setType("application/pdf");
                break;
            case Constants.FILE_TYPE_WORD:
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                });
                break;
            case Constants.FILE_TYPE_EXCEL:
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                });
                break;
            case Constants.FILE_TYPE_PPT:
                intent.setType("*/*");
                intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                });
                break;
            case Constants.FILE_TYPE_TEXT:
                intent.setType("text/plain");
                break;
            case Constants.FILE_TYPE_ALL:
            default:
                intent.setType("*/*");
                String[] mimetypes = {
                        "application/pdf", "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "text/plain"
                };
                intent.putExtra(Intent.EXTRA_MIME_TYPES, mimetypes);
                break;
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        activity.startActivityForResult(intent, Constants.REQUEST_CODE_FILE_PICKER);
    }

    public static boolean checkPermission(Context mContext) {
        if (SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        } else {
            return ContextCompat.checkSelfPermission(mContext,
                    Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public static void askPermission(Activity mContext) {
        if (SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                intent.setData(Uri.parse("package:" + mContext.getPackageName()));
                mContext.startActivityForResult(intent, REQUEST_CODE_MANAGE_ALL_FILES);
            } catch (Exception e) {
                try {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    mContext.startActivityForResult(intent, REQUEST_CODE_MANAGE_ALL_FILES);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        } else {
            if (ActivityCompat.checkSelfPermission(mContext,
                    Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(mContext,
                        new String[] { Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE },
                        REQUEST_CODE_STORAGE_PERMISSION);
            }
        }
    }

    /**
     * Safely copies a URI (content:// or file://) into app-specific local storage with
     * guaranteed read/write access and correct file extension.
     */
    public static File copyUriToLocalFile(Context context, Uri uri) {
        if (context == null || uri == null) return null;
        try {
            String fileName = "imported_document";
            if ("content".equalsIgnoreCase(uri.getScheme())) {
                try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                        if (idx >= 0) {
                            String name = cursor.getString(idx);
                            if (name != null && !name.isEmpty()) {
                                fileName = name;
                            }
                        }
                    }
                } catch (Exception ignored) {}

                if (!fileName.contains(".")) {
                    String mimeType = context.getContentResolver().getType(uri);
                    if (mimeType != null) {
                        String ext = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
                        if (ext != null && !ext.isEmpty()) {
                            fileName = fileName + "." + ext;
                        }
                    }
                }
            } else if ("file".equalsIgnoreCase(uri.getScheme())) {
                if (uri.getPath() != null) {
                    fileName = new File(uri.getPath()).getName();
                }
            }

            File docsDir = context.getExternalFilesDir("documents");
            if (docsDir == null) {
                docsDir = new File(context.getFilesDir(), "documents");
            }
            if (!docsDir.exists()) docsDir.mkdirs();

            File destFile = new File(docsDir, fileName);
            InputStream in = null;
            if ("file".equalsIgnoreCase(uri.getScheme()) && uri.getPath() != null) {
                File src = new File(uri.getPath());
                if (src.exists() && src.canRead()) {
                    in = new java.io.FileInputStream(src);
                }
            }
            if (in == null) {
                in = context.getContentResolver().openInputStream(uri);
            }
            if (in == null) return null;

            try (InputStream is = in;
                 java.io.FileOutputStream out = new java.io.FileOutputStream(destFile)) {
                byte[] buf = new byte[32768];
                int len;
                while ((len = is.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
                out.flush();
            }

            if (destFile.exists() && destFile.length() > 0) {
                return destFile;
            } else {
                destFile.delete();
                return null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public static void feedbackApp(Activity context) {
        try {
            Intent intent3 = new Intent(Intent.ACTION_VIEW, Uri.parse("mailto:" + Constants.FEEDBACK_EMAIL));
            intent3.putExtra(Intent.EXTRA_SUBJECT, context.getResources().getString(R.string.feed_back_app));
            intent3.putExtra(Intent.EXTRA_TEXT, "");
            context.startActivity(intent3);
        } catch (ActivityNotFoundException ignored) {
        }
    }
    public static void openPrivacyPolicy(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(context, com.arkay.gkinhindi.ui.activities.PrivacyPolicyActivity.class);
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void openTermsConditions(Context context) {
        if (context == null) return;
        try {
            Intent intent = new Intent(context, com.arkay.gkinhindi.ui.activities.PrivacyPolicyActivity.class);
            intent.putExtra(com.arkay.gkinhindi.ui.activities.PrivacyPolicyActivity.EXTRA_IS_TERMS, true);
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void shareApp(Activity context) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            Resources res = context.getResources();

            i.putExtra(Intent.EXTRA_SUBJECT, res.getString(R.string.share_app_title));
            String appUrl = com.arkay.gkinhindi.Constants.getAppStoreUrl(context);
            String shareMessage = String.format(res.getString(R.string.custom_share_message), appUrl);
            i.putExtra(Intent.EXTRA_TEXT, shareMessage);
            context.startActivity(Intent.createChooser(i, res.getString(R.string.share_choose_option)));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public static ArrayList<DocumentModel> getAllDocument() {
        ArrayList<DocumentModel> documents = new ArrayList<>();
        File directory = new File(Environment.getExternalStorageDirectory().toString());
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && isDocumentFile(file)) {
                        DocumentModel document = new DocumentModel();
                        document.setFileName_DocModel(file.getName());
                        document.setFileUri_DocModel(file.getAbsolutePath());
                        document.setLength_DocModel(file.length());
                        document.setSrcImage_DocModel(getDocumentSrc(file));
                        document.setLastModified_DocModel(file.lastModified());
                        documents.add(document);
                    }
                }
            }
        }
        return documents;
    }

    public static ArrayList<DocumentModel> getPdfDocument() {
        ArrayList<DocumentModel> documents = new ArrayList<>();
        File directory = new File(Environment.getExternalStorageDirectory().toString());
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && isPdfFile(file)) {
                        DocumentModel document = new DocumentModel();
                        document.setFileName_DocModel(file.getName());
                        document.setFileUri_DocModel(file.getAbsolutePath());
                        document.setLength_DocModel(file.length());
                        document.setSrcImage_DocModel(getDocumentSrc(file));
                        document.setLastModified_DocModel(file.lastModified());
                        documents.add(document);
                    }
                }
            }
        }
        return documents;
    }

    public static ArrayList<DocumentModel> getWordDocument() {
        ArrayList<DocumentModel> documents = new ArrayList<>();
        File directory = new File(Environment.getExternalStorageDirectory().toString());
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && isWordFile(file)) {
                        DocumentModel document = new DocumentModel();
                        document.setFileName_DocModel(file.getName());
                        document.setFileUri_DocModel(file.getAbsolutePath());
                        document.setLength_DocModel(file.length());
                        document.setSrcImage_DocModel(getDocumentSrc(file));
                        document.setLastModified_DocModel(file.lastModified());
                        documents.add(document);
                    }
                }
            }
        }
        return documents;
    }

    public static ArrayList<DocumentModel> getPPTDocument() {
        ArrayList<DocumentModel> documents = new ArrayList<>();
        File directory = new File(Environment.getExternalStorageDirectory().toString());
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && isPPTFile(file)) {
                        DocumentModel document = new DocumentModel();
                        document.setFileName_DocModel(file.getName());
                        document.setFileUri_DocModel(file.getAbsolutePath());
                        document.setLength_DocModel(file.length());
                        document.setSrcImage_DocModel(getDocumentSrc(file));
                        document.setLastModified_DocModel(file.lastModified());
                        documents.add(document);
                    }
                }
            }
        }
        return documents;
    }

    public static ArrayList<DocumentModel> getExcelDocument() {
        ArrayList<DocumentModel> documents = new ArrayList<>();
        File directory = new File(Environment.getExternalStorageDirectory().toString());
        if (directory.exists() && directory.isDirectory()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile() && isExcelFile(file)) {
                        DocumentModel document = new DocumentModel();
                        document.setFileName_DocModel(file.getName());
                        document.setFileUri_DocModel(file.getAbsolutePath());
                        document.setLength_DocModel(file.length());
                        document.setSrcImage_DocModel(getDocumentSrc(file));
                        document.setLastModified_DocModel(file.lastModified());
                        documents.add(document);
                    }
                }
            }
        }
        return documents;
    }

    public static boolean isDocumentFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".pdf") ||
                fileName.endsWith(".doc") ||
                fileName.endsWith(".docx") ||
                fileName.endsWith(".xls") ||
                fileName.endsWith(".xlsx") ||
                fileName.endsWith(".ppt") ||
                fileName.endsWith(".pptx") ||
                fileName.endsWith(".csv") ||
                fileName.endsWith(".txt");
    }

    public static boolean isExcelFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".xls") || fileName.endsWith(".xlsx") || fileName.endsWith(".csv");
    }

    public static boolean isWordFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".doc") || fileName.endsWith(".docx");
    }

    public static boolean isPPTFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".ppt") || fileName.endsWith(".pptx");
    }

    public static boolean isPdfFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".pdf");
    }

    public static boolean isTxtFile(File file) {
        String fileName = file.getName().toLowerCase();
        return fileName.endsWith(".txt");
    }

    public static int getFileType(File file) {
        if (file == null) return Constants.FILE_TYPE_ALL;
        if (isPdfFile(file)) return Constants.FILE_TYPE_PDF;
        if (isWordFile(file)) return Constants.FILE_TYPE_WORD;
        if (isExcelFile(file)) return Constants.FILE_TYPE_EXCEL;
        if (isPPTFile(file)) return Constants.FILE_TYPE_PPT;
        if (isTxtFile(file)) return Constants.FILE_TYPE_TEXT;
        return Constants.FILE_TYPE_ALL;
    }

    public static boolean matchesFileType(File file, int fileType) {
        if (file == null || !file.exists() || file.length() == 0) return false;
        switch (fileType) {
            case Constants.FILE_TYPE_PDF:
                return isPdfFile(file);
            case Constants.FILE_TYPE_WORD:
                return isWordFile(file);
            case Constants.FILE_TYPE_EXCEL:
                return isExcelFile(file);
            case Constants.FILE_TYPE_PPT:
                return isPPTFile(file);
            case Constants.FILE_TYPE_TEXT:
                return isTxtFile(file);
            case Constants.FILE_TYPE_ALL:
            default:
                return isDocumentFile(file);
        }
    }

    public static int convertQueryTypeToFileType(String queryType) {
        if (queryType == null) return Constants.FILE_TYPE_ALL;
        if (queryType.equals(Constants.QUERY_PDF_FILES)) return Constants.FILE_TYPE_PDF;
        if (queryType.equals(Constants.QUERY_WORD_FILES)) return Constants.FILE_TYPE_WORD;
        if (queryType.equals(Constants.QUERY_EXCEL_FILES)) return Constants.FILE_TYPE_EXCEL;
        if (queryType.equals(Constants.QUERY_PPT_FILES)) return Constants.FILE_TYPE_PPT;
        if (queryType.equals(Constants.QUERY_TEXT_FILES)) return Constants.FILE_TYPE_TEXT;
        return Constants.FILE_TYPE_ALL;
    }

    public static ArrayList<DocumentModel> getUserDocuments(Context context, String queryType) {
        return getUserDocuments(context, convertQueryTypeToFileType(queryType));
    }

    public static ArrayList<DocumentModel> getUserDocuments(Context context, int fileType) {
        ArrayList<DocumentModel> result = new ArrayList<>();
        if (context == null) return result;

        LinkedHashMap<String, DocumentModel> docMap = new LinkedHashMap<>();

        // 1. Tracked documents recorded in DocumentTracker (opened or processed by app)
        try {
            ArrayList<DocumentModel> trackedDocs = DocumentTracker.getInstance(context).getTrackedDocuments(fileType);
            if (trackedDocs != null) {
                for (DocumentModel doc : trackedDocs) {
                    if (doc != null && doc.getFileUri_DocModel() != null) {
                        docMap.put(doc.getFileUri_DocModel(), doc);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 2. Documents recorded in DatabaseHelper (recent / opened documents)
        try {
            ArrayList<DocumentModel> recentDocs = DatabaseHelper.getInstance(context).getRecentDocuments_DatabaseHelper();
            if (recentDocs != null) {
                for (DocumentModel doc : recentDocs) {
                    if (doc != null && doc.getFileUri_DocModel() != null) {
                        File file = new File(doc.getFileUri_DocModel());
                        if (file.exists() && file.length() > 0 && matchesFileType(file, fileType)) {
                            if (!docMap.containsKey(file.getAbsolutePath())) {
                                docMap.put(file.getAbsolutePath(), doc);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        result.addAll(docMap.values());
        result.sort((d1, d2) -> Long.compare(d2.getLastModified_DocModel(), d1.getLastModified_DocModel()));
        return result;
    }

    public static String getWhereClauseForFileType(int fileType) {
        switch (fileType) {
            case Constants.FILE_TYPE_PDF:
                return Constants.QUERY_PDF_FILES;
            case Constants.FILE_TYPE_WORD:
                return Constants.QUERY_WORD_FILES;
            case Constants.FILE_TYPE_EXCEL:
                return Constants.QUERY_EXCEL_FILES;
            case Constants.FILE_TYPE_PPT:
                return Constants.QUERY_PPT_FILES;
            case Constants.FILE_TYPE_TEXT:
                return Constants.QUERY_TEXT_FILES;
            case Constants.FILE_TYPE_ALL:
            default:
                return Constants.QUERY_ALL_DOCUMENT_FILES;
        }
    }

    private static void addDocumentsFromDirectory(Context context, File dir, int fileType, LinkedHashMap<String, DocumentModel> docMap, int depth) {
        if (depth > 5 || dir == null || !dir.exists() || !dir.isDirectory()) return;
        File[] files = dir.listFiles();
        if (files != null) {
            DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
            for (File file : files) {
                if (file.isDirectory()) {
                    addDocumentsFromDirectory(context, file, fileType, docMap, depth + 1);
                } else if (file.isFile() && file.length() > 0 && matchesFileType(file, fileType)) {
                    String absPath = file.getAbsolutePath();
                    if (!docMap.containsKey(absPath)) {
                        DocumentModel model = new DocumentModel();
                        model.setFileName_DocModel(file.getName());
                        model.setFileUri_DocModel(absPath);
                        model.setLength_DocModel(file.length());
                        model.setSrcImage_DocModel(getDocumentSrc(file));
                        model.setLastModified_DocModel(file.lastModified());
                        try {
                            model.setStarred_DocModel(dbHelper.isStared_DatabaseHelper(absPath));
                        } catch (Exception ignored) {}
                        docMap.put(absPath, model);
                    }
                }
            }
        }
    }

    public static int getDocumentSrc(File file) {
        String fileName = file.getName().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            return R.drawable.ic_type_pdf;
        } else if (fileName.endsWith(".doc") || fileName.endsWith(".docx")) {
            return R.drawable.ic_type_word;
        } else if (fileName.endsWith(".xls") || fileName.endsWith(".xlsx") || fileName.endsWith(".csv")) {
            return R.drawable.ic_type_excel;
        } else if (fileName.endsWith(".ppt") || fileName.endsWith(".pptx")) {
            return R.drawable.ic_ppt_document;
        } else if (fileName.endsWith(".txt")) {
            return R.drawable.ic_document_txt;
        }
        return R.drawable.ic_type_word;
    }

    public static void showRateDialog(Activity mContext) {
        if (mContext == null) {
            return;
        }
        AppRateDialog rateDialog = new AppRateDialog(mContext);
        Window window = rateDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        rateDialog.show();
    }

    private static java.lang.ref.WeakReference<RequestPermissionDialog> activePermissionDialogRef;

    public static void showPermissionDialog(Activity mContext) {
        if (mContext == null) {
            return;
        }
        dismissPermissionDialog();
        RequestPermissionDialog permissionDialog = new RequestPermissionDialog(mContext);
        Window window = permissionDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        permissionDialog.show();
        activePermissionDialogRef = new java.lang.ref.WeakReference<>(permissionDialog);
    }

    public static void dismissPermissionDialog() {
        if (activePermissionDialogRef != null) {
            RequestPermissionDialog dialog = activePermissionDialogRef.get();
            if (dialog != null && dialog.isShowing()) {
                dialog.dismiss();
            }
            activePermissionDialogRef = null;
        }
    }

    public static void showMoreDialog(Activity mContext, DocumentModel mDocument, boolean isRecent,
            MoreClickListener moreListener) {
        if (mContext == null) {
            return;
        }
        MoreDialog moreDialog = new MoreDialog(mContext, mDocument, isRecent, moreListener);
        Window window = moreDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        moreDialog.show();
    }

    public static void showSortDialog(Activity mContext, SortingListener listener) {
        if (mContext == null) {
            return;
        }
        SortOptionsDialog moreDialog = new SortOptionsDialog(mContext, listener);
        Window window = moreDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        moreDialog.show();
    }

    private void requestNotificationPermission(Context mContext) {

    }

    public static void showLoadingDialog(Context mContext) {
        if (mContext == null) {
            return;
        }
        AppLoadingDialog loadingDialog = new AppLoadingDialog(mContext);
        Window window = loadingDialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        loadingDialog.show();
    }

    public static void openListFileActivity(MainActivity mainActivity, int i) {
        Intent intent = new Intent(mainActivity, DocumentListActivity.class);
        intent.putExtra(Constants.EXTRA_FILE_TYPE, i);
        mainActivity.startActivity(intent);

    }

    // public static void openListFileActivity(MainActivity mainActivity, int i) {
    // Intent intent = new Intent(mainActivity, ListFileActivity.class);
    // intent.putExtra(GlobalConstant.FILE_TYPE, i);
    // mainActivity.startActivity(intent);
    //
    // }
    public static void setTheme(Context mContext, boolean isDark) {
        if (isDark) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);

        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        PreferenceUtils.getInstance(mContext).setBoolean(Constants.PREF_NIGHT_MODE, isDark);
    }

    public static void createShortcut(Context mContext, DocumentModel document) {
        Intent launchIntentForPackage = mContext.getPackageManager()
                .getLaunchIntentForPackage(mContext.getPackageName());
        if (launchIntentForPackage == null) {
            // Xử lý trường hợp không tìm thấy intent khởi chạy
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Intent intent = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            intent.putExtra(Intent.EXTRA_SHORTCUT_INTENT, launchIntentForPackage);
            intent.putExtra(Intent.EXTRA_SHORTCUT_NAME, document.getFileName_DocModel());
            intent.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                    Intent.ShortcutIconResource.fromContext(mContext, document.getSrcImage_DocModel()));
            intent.putExtra("duplicate", true);
            mContext.sendBroadcast(intent);
        } else {
            ShortcutManager shortcutManager = mContext.getSystemService(ShortcutManager.class);
            if (shortcutManager == null || !shortcutManager.isRequestPinShortcutSupported()) {
                // Xử lý trường hợp không hỗ trợ tạo shortcut
                return;
            }

            Intent shortcutIntent = new Intent(mContext, SplashScreenActivity.class);
            shortcutIntent.setAction(Intent.ACTION_VIEW);
            shortcutIntent.setData(Uri.parse(document.getFileUri_DocModel()));

            File file = new File(document.getFileUri_DocModel());
            ShortcutInfo shortcutInfo = new ShortcutInfo.Builder(mContext, document.getFileName_DocModel())
                    .setShortLabel(file.getName())
                    .setLongLabel(file.getPath())
                    .setIcon(Icon.createWithResource(mContext, document.getSrcImage_DocModel()))
                    .setIntent(shortcutIntent)
                    .build();

            shortcutManager.requestPinShortcut(shortcutInfo, null);
        }
    }

    public static void shareFile(Context mContext, File docFile) {
        try {
            // Quét tệp để có URI
            MediaScannerConnection.scanFile(mContext, new String[] { docFile.getPath() }, null,
                    (path, uri) -> {
                        // Tạo Intent chia sẻ
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);
                        shareIntent.setType("application/*");
                        shareIntent.putExtra(Intent.EXTRA_SUBJECT, mContext.getString(R.string.app_name));
                        shareIntent.putExtra(Intent.EXTRA_TITLE, mContext.getString(R.string.app_name));
                        String appUrl = com.arkay.gkinhindi.Constants.getAppStoreUrl(mContext);
                        String shareMessage = String.format(mContext.getString(R.string.custom_share_message), appUrl);
                        shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
                        // Thêm cờ để tạo một task mới và xóa các task cũ khi chia sẻ hoàn tất
                        shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        // Khởi chạy Intent để chia sẻ
                        mContext.startActivity(
                                Intent.createChooser(shareIntent, mContext.getString(R.string.share_file_using_title)));
                    });

        } catch (Exception e) {
            e.printStackTrace();
            // Xử lý ngoại lệ hoặc hiển thị thông báo lỗi cho người dùng
            Toast.makeText(mContext, mContext.getString(R.string.toast_share_file_error), Toast.LENGTH_SHORT).show();
        }
    }

    public static void showHideView(Context context, View layout, boolean isShow, int dimenId) {
        ValueAnimator valueAnimator;
        ValueAnimator.AnimatorUpdateListener animatorUpdateListener;
        if (layout != null) {
            if (layout.getVisibility() == View.GONE && isShow) {
                int dimensionPixelSize = context.getResources().getDimensionPixelSize(dimenId);
                ViewGroup.LayoutParams layoutParams = layout.getLayoutParams();
                layoutParams.height = 0;
                layout.setLayoutParams(layoutParams);
                layout.setVisibility(View.VISIBLE);
                valueAnimator = ValueAnimator.ofInt(0, dimensionPixelSize);
                valueAnimator.setDuration(350);
                animatorUpdateListener = new showView(layout);
            } else if (layout.getVisibility() == View.VISIBLE) {
                valueAnimator = ValueAnimator.ofInt(layout.getHeight(), 0);
                valueAnimator.setDuration(350);
                animatorUpdateListener = new hideView(layout);
            } else {
                return;
            }
            valueAnimator.addUpdateListener(animatorUpdateListener);
            valueAnimator.start();
        }
    }

    public static class showView implements ValueAnimator.AnimatorUpdateListener {

        public final View linearLayout;

        public showView(View linearLayout) {
            this.linearLayout = linearLayout;
        }

        public final void onAnimationUpdate(ValueAnimator valueAnimator) {
            int intValue = (Integer) valueAnimator.getAnimatedValue();
            View linearLayout = this.linearLayout;
            ViewGroup.LayoutParams layoutParams = linearLayout.getLayoutParams();
            layoutParams.height = intValue;
            linearLayout.setLayoutParams(layoutParams);
        }
    }

    public static class hideView implements ValueAnimator.AnimatorUpdateListener {

        public final View f1287a;

        public hideView(View linearLayout) {
            this.f1287a = linearLayout;
        }

        public final void onAnimationUpdate(ValueAnimator valueAnimator) {
            int intValue = (Integer) valueAnimator.getAnimatedValue();
            View linearLayout = this.f1287a;
            ViewGroup.LayoutParams layoutParams = linearLayout.getLayoutParams();
            layoutParams.height = intValue;
            linearLayout.setLayoutParams(layoutParams);
            if (intValue == 0) {
                linearLayout.setVisibility(View.GONE);
            }
        }
    }
}
