package com.artifex.sonui.editor;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.Rect;
import androidx.core.content.ContextCompat;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import com.artifex.solib.SOSelectionLimits;

import java.util.ArrayList;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.security.MessageDigest;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import android.os.Handler;
import android.os.Looper;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import java.util.concurrent.CountDownLatch;
import com.itextpdf.text.Image;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;
import java.util.List;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.artifex.solib.ConfigOptions;
import com.artifex.solib.SOSelectionLimits;
import com.artifex.solib.c;
import com.artifex.mupdf.fitz.PDFAnnotation;

import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.ColorSelectionAdapter;
import com.arkay.gkinhindi.ui.customviews.EditBtn;
import com.arkay.gkinhindi.ui.customviews.seekbar.RangeSeekBarChangeListener;
import com.arkay.gkinhindi.ui.customviews.seekbar.RangeSeekBar;
import com.arkay.gkinhindi.utils.Utils;
import com.arkay.gkinhindi.ui.dialog.AppLoadingDialog;

public class NUIDocViewPdf extends NUIDocView {
    private EditBtn btnHighLight;
    private EditBtn btnText;
    private EditBtn btnDeleteNote;
    FrameLayout drawSizeOut;
    View drawSizeIn;

    private EditBtn btnDrawNew;
    private EditBtn btnSignature;
    private LinearLayout llBottomDraw;

    // For scroll synchronization
    private ArrayList<View> mAnnotationViews = new ArrayList<>();

    private RecyclerView recyclerViewColor;
    private RangeSeekBar seekBarThickness;

    private TextView tvSize;

    private boolean q = false;
    private View mActiveAnnotationView;
    private String mLoadedPath;
    private String mSidecarBackupPath;

    /*
     * START OF NEW CODE: Circular Magnifier Overlay
     * Why we use this:
     * mCircularMagnifierView displays the circular loupe when a user long-presses on a PDF page,
     * magnifying the content directly beneath their finger while maintaining the rest of the
     * page at its normal size.
     */


    public NUIDocViewPdf(Context var1) {
        super(var1);
        this.a(var1);
    }

    public NUIDocViewPdf(Context var1, AttributeSet var2) {
        super(var1, var2);
        this.a(var1);
    }

    public NUIDocViewPdf(Context var1, AttributeSet var2, int var3) {
        super(var1, var2, var3);
        this.a(var1);
    }

    private void a(Context var1) {
    }

    private void b() {
        if (this.btnSaveAsPdf != null) {
            this.btnSaveAsPdf.setVisibility(GONE);
        }
    }

    private void repositionAnnotations() {
        int[] rootLocation = new int[2];
        this.getLocationOnScreen(rootLocation);

        DocView docView = getPdfDocView();
        if (docView == null)
            return;

        for (View container : mAnnotationViews) {
            Object[] tag = (Object[]) container.getTag();
            if (tag != null && tag.length >= 2) {
                int pageNum = (int) tag[0];
                Point pagePoint = (Point) tag[1];

                // Find the current DocPageView for this page number
                DocPageView pageView = null;
                for (int i = 0; i < docView.getChildCount(); i++) {
                    View child = docView.getChildAt(i);
                    if (child instanceof DocPageView) {
                        DocPageView page = (DocPageView) child;
                        if (page.getPageNumber() == pageNum) {
                            pageView = page;
                            break;
                        }
                    }
                }

                if (pageView != null && pageView.getVisibility() == VISIBLE) {
                    Point screenPoint = pageView.pageToScreen(pagePoint);
                    container.setX(screenPoint.x - rootLocation[0] - (container.getWidth() / 2.0f));
                    container.setY(screenPoint.y - rootLocation[1] - (container.getHeight() / 2.0f));
                    container.setVisibility(VISIBLE);
                } else {
                    container.setVisibility(GONE);
                }
            }
        }
    }

    private void updateAnnotationSelectionUI(View container, boolean selected) {
        if (container == null)
            return;

        View btnCancel = container.findViewById(R.id.btn_cancel);
        View btnFlip = container.findViewById(R.id.btn_flip);
        View btnResize = container.findViewById(R.id.btn_resize);

        int visibility = selected ? VISIBLE : GONE;
        if (btnCancel != null)
            btnCancel.setVisibility(visibility);
        if (btnFlip != null)
            btnFlip.setVisibility(visibility);
        if (btnResize != null)
            btnResize.setVisibility(visibility);

        // Handle border
        View inner = container.findViewById(R.id.annotation_edit_text);
        if (inner == null)
            inner = container.findViewById(R.id.annotation_image_view);

        if (inner != null) {
            android.graphics.drawable.GradientDrawable gd = (android.graphics.drawable.GradientDrawable) inner
                    .getBackground();
            if (gd != null) {
                int strokeWidth = selected ? (int) Utilities.convertDpToPixel(2) : 0;
                gd.setStroke(strokeWidth, selected ? Color.BLACK : Color.TRANSPARENT);
            }
        }

        if (selected) {
            mActiveAnnotationView = container;
            if (inner instanceof EditText) {
                inner.requestFocus();
            }
        } else {
            if (mActiveAnnotationView == container) {
                mActiveAnnotationView = null;
            }
            if (inner instanceof EditText) {
                inner.clearFocus();
            }
        }
    }

    private void deselectAllAnnotations() {
        for (View v : mAnnotationViews) {
            updateAnnotationSelectionUI(v, false);
        }
        mActiveAnnotationView = null;
        Utilities.hideKeyboard(getContext());
    }

    private void applyAnnotationLock(View container) {
        EditText et = container.findViewById(R.id.annotation_edit_text);
        if (et != null) {
            et.setEnabled(false);
            et.setFocusable(false);
            et.setCursorVisible(false);
            et.setKeyListener(null);
        }
        View btnCancel = container.findViewById(R.id.btn_cancel);
        View btnFlip = container.findViewById(R.id.btn_flip);
        View btnResize = container.findViewById(R.id.btn_resize);
        if (btnCancel != null)
            btnCancel.setVisibility(GONE);
        if (btnFlip != null)
            btnFlip.setVisibility(GONE);
        if (btnResize != null)
            btnResize.setVisibility(GONE);
        container.setOnTouchListener(null);
    }

    private String getAnnotationFilePath() {
        if (this.mSession == null || this.mSession.getFileState() == null)
            return null;
        String path = this.mSession.getFileState().getOpenedPath();
        Log.d("ANNOTATION_DEBUG", "getAnnotationFilePath: current openedPath=" + path);
        return getAnnotationFilePath(path);
    }

    private String getAnnotationFilePath(String path) {
        if (path == null)
            return null;
        try {
            String resolvedPath = path;
            android.content.Context context = getContext();
            if (context instanceof android.app.Activity) {
                android.content.Intent intent = ((android.app.Activity) context).getIntent();
                if (intent != null) {
                    String originalPath = intent.getStringExtra("selected_file_uri");
                    if (originalPath != null && !originalPath.isEmpty()) {
                        File cacheDocsDir = new File(context.getCacheDir(), "docs_cache");
                        if (path.startsWith(cacheDocsDir.getAbsolutePath())) {
                            resolvedPath = originalPath;
                        }
                    }
                }
            }

            if (resolvedPath.startsWith("file://")) {
                resolvedPath = resolvedPath.substring(7);
            }

            // Use canonical path to ensure consistency (handles symlinks, relative
            // segments, etc.)
            File f = new File(resolvedPath);
            String canonicalPath = f.getCanonicalPath();

            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(canonicalPath.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            String fileName = "annotations_" + sb.toString() + ".json";
            String fullPath = getContext().getFilesDir() + "/" + fileName;
            Log.d("ANNOTATION_DEBUG", "getAnnotationFilePath: path=[" + path + "], resolved=[" + resolvedPath
                    + "], canonical=[" + canonicalPath + "], hashFile=[" + fileName + "]");
            return fullPath;
        } catch (Exception e) {
            Log.e("ANNOTATION_DEBUG", "getAnnotationFilePath error", e);
            e.printStackTrace();
            return null;
        }
    }

    private void copySidecar(String oldPath, String newPath) {
        Log.d("ANNOTATION_DEBUG", "copySidecar: old=" + oldPath + ", new=" + newPath);
        String oldSidecar = getAnnotationFilePath(oldPath);
        String newSidecar = getAnnotationFilePath(newPath);
        if (oldSidecar == null || newSidecar == null || oldSidecar.equals(newSidecar)) {
            Log.d("ANNOTATION_DEBUG", "copySidecar: paths null or equal, skipping");
            return;
        }

        File oldFile = new File(oldSidecar);
        if (!oldFile.exists()) {
            Log.d("ANNOTATION_DEBUG", "copySidecar: old sidecar does not exist: " + oldSidecar);
            return;
        }

        Log.d("ANNOTATION_DEBUG", "copySidecar: copying " + oldSidecar + " to " + newSidecar);
        File newFile = new File(newSidecar);
        try (java.io.InputStream in = new java.io.FileInputStream(oldFile);
                java.io.OutputStream out = new java.io.FileOutputStream(newFile)) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = in.read(buffer)) > 0) {
                out.write(buffer, 0, length);
            }
            Log.d("ANNOTATION_DEBUG", "copySidecar: copy success");
        } catch (IOException e) {
            Log.e("ANNOTATION_DEBUG", "copySidecar error", e);
            e.printStackTrace();
        }
    }

    public void saveCustomAnnotations() {
        saveCustomAnnotations(null, true);
    }

    public void saveCustomAnnotations(String overridePath) {
        saveCustomAnnotations(overridePath, true);
    }

    public void saveCustomAnnotations(String overridePath, boolean lock) {
        Log.d("ANNOTATION_DEBUG",
                "saveCustomAnnotations called, overridePath=" + overridePath + ", mLoadedPath=" + mLoadedPath);

        String filePath;
        if (overridePath != null) {
            filePath = getAnnotationFilePath(overridePath);
        } else {
            filePath = getAnnotationFilePath();
        }

        if (filePath == null) {
            Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: filePath is null");
            return;
        }
        Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: saving to " + filePath);

        try {
            JSONArray array = new JSONArray();
            Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: found " + mAnnotationViews.size() + " views in list");
            for (View container : mAnnotationViews) {
                JSONObject obj = new JSONObject();
                Object[] tag = (Object[]) container.getTag();
                if (tag == null) {
                    Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: container tag is null, skipping");
                    continue;
                }
                if (tag.length < 2) {
                    Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: container tag length < 2, skipping");
                    continue;
                }

                int pageNum = (int) tag[0];
                Point pagePoint = (Point) tag[1];

                obj.put("page", pageNum);
                obj.put("px", pagePoint.x);
                obj.put("py", pagePoint.y);
                obj.put("locked", lock); // control lock state

                EditText et = container.findViewById(R.id.annotation_edit_text);
                ImageView iv = container.findViewById(R.id.annotation_image_view);

                if (et != null) {
                    obj.put("type", "text");
                    obj.put("text", et.getText().toString());
                    obj.put("width", et.getWidth());
                    obj.put("height", et.getHeight());
                    obj.put("scaleX", (double) et.getScaleX());
                } else if (iv != null) {
                    obj.put("type", "image");
                    obj.put("path", container.getTag(R.id.annotation_image_view));
                    obj.put("width", iv.getWidth());
                    obj.put("height", iv.getHeight());
                    obj.put("scaleX", (double) iv.getScaleX());
                }
                array.put(obj);
            }

            File file = new File(filePath);
            FileWriter writer = new FileWriter(file);
            writer.write(array.toString());
            writer.close();
            Log.d("ANNOTATION_DEBUG", "saveCustomAnnotations: Saved " + array.length() + " annotations");

            // Immediately lock annotations in UI if requested
            if (lock) {
                for (View container : mAnnotationViews) {
                    applyAnnotationLock(container);
                }
                deselectAllAnnotations();
            }
        } catch (Exception e) {
            Log.e("ANNOTATION_DEBUG", "saveCustomAnnotations error", e);
            e.printStackTrace();
        }
    }

    private static class CapturedAnnotation {
        int pageNum;
        Point pagePoint;
        byte[] imageBytes;
        float widthInPoints;
        float heightInPoints;

        CapturedAnnotation(int pageNum, Point pagePoint, byte[] imageBytes, float widthInPoints, float heightInPoints) {
            this.pageNum = pageNum;
            this.pagePoint = pagePoint;
            this.imageBytes = imageBytes;
            this.widthInPoints = widthInPoints;
            this.heightInPoints = heightInPoints;
        }
    }

    private void captureAnnotationsOnUIThread(List<CapturedAnnotation> capturedList) {
        deselectAllAnnotations();
        DocView docView = getPdfDocView();
        for (View container : mAnnotationViews) {
            Object[] tag = (Object[]) container.getTag();
            if (tag == null || tag.length < 2) continue;

            int pageNum = (int) tag[0];
            Point pagePoint = (Point) tag[1];

            DocPageView pageView = null;
            if (docView != null) {
                for (int i = 0; i < docView.getChildCount(); i++) {
                    View child = docView.getChildAt(i);
                    if (child instanceof DocPageView) {
                        DocPageView page = (DocPageView) child;
                        if (page.getPageNumber() == pageNum) {
                            pageView = page;
                            break;
                        }
                    }
                }
            }
            if (pageView == null && docView != null) {
                for (int i = 0; i < docView.getChildCount(); i++) {
                    View child = docView.getChildAt(i);
                    if (child instanceof DocPageView) {
                        pageView = (DocPageView) child;
                        break;
                    }
                }
            }

            double factor = (pageView != null) ? pageView.getFactor() : 1.0;
            if (factor <= 0) factor = 1.0;

            View innerView = container.findViewById(R.id.annotation_edit_text);
            if (innerView == null) {
                innerView = container.findViewById(R.id.annotation_image_view);
            }
            if (innerView == null) continue;

            int viewWidth = innerView.getWidth();
            int viewHeight = innerView.getHeight();
            if (viewWidth <= 0 || viewHeight <= 0) continue;

            // Render the view to a Bitmap at 4x scale for high quality
            float scale = 4.0f;
            Bitmap bitmap = Bitmap.createBitmap((int) (viewWidth * scale), (int) (viewHeight * scale), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(scale, scale);
            innerView.draw(canvas);

            java.io.ByteArrayOutputStream stream = new java.io.ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
            byte[] byteArray = stream.toByteArray();
            bitmap.recycle();

            float widthInPoints = (float) (viewWidth / factor);
            float heightInPoints = (float) (viewHeight / factor);

            capturedList.add(new CapturedAnnotation(pageNum, pagePoint, byteArray, widthInPoints, heightInPoints));
        }
    }

    public void flattenAnnotationsIntoPdf(String pdfPath) {
        Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: path=" + pdfPath + ", count=" + mAnnotationViews.size());
        if (mAnnotationViews.isEmpty()) {
            return;
        }

        File file = new File(pdfPath);
        if (!file.exists()) {
            Log.e("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: file does not exist");
            return;
        }

        final List<CapturedAnnotation> capturedList = new java.util.ArrayList<>();
        if (Looper.myLooper() == Looper.getMainLooper()) {
            captureAnnotationsOnUIThread(capturedList);
        } else {
            final CountDownLatch latch = new CountDownLatch(1);
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        captureAnnotationsOnUIThread(capturedList);
                    } finally {
                        latch.countDown();
                    }
                }
            });
            try {
                latch.await();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        if (capturedList.isEmpty()) {
            Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: capturedList is empty, skipping stamp");
            return;
        }

        // Temporary file for stamped output
        File tempFile = new File(getContext().getCacheDir(), "temp_flatten_" + System.currentTimeMillis() + ".pdf");
        
        PdfReader reader = null;
        PdfStamper stamper = null;
        try {
            reader = new PdfReader(pdfPath);
            stamper = new PdfStamper(reader, new java.io.FileOutputStream(tempFile));

            for (CapturedAnnotation cap : capturedList) {
                Image image = Image.getInstance(cap.imageBytes);

                int itextPageNum = cap.pageNum + 1; // iText is 1-indexed
                if (itextPageNum > reader.getNumberOfPages() || itextPageNum <= 0) {
                    Log.e("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: page number " + itextPageNum + " out of bounds");
                    continue;
                }

                Rectangle pageSize = reader.getPageSizeWithRotation(itextPageNum);
                float pageHeight = pageSize.getHeight();

                // Calculate PDF coordinates (origin at bottom-left)
                float pdfX = (float) cap.pagePoint.x - (cap.widthInPoints / 2.0f);
                float pdfY = pageHeight - ((float) cap.pagePoint.y + (cap.heightInPoints / 2.0f));

                image.setAbsolutePosition(pdfX, pdfY);
                image.scaleAbsolute(cap.widthInPoints, cap.heightInPoints);

                PdfContentByte content = stamper.getOverContent(itextPageNum);
                if (content != null) {
                    content.addImage(image);
                    Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: stamped image on page " + itextPageNum + " at (" + pdfX + ", " + pdfY + ")");
                }
            }

            stamper.close();
            reader.close();
            stamper = null;
            reader = null;

            // Replace original file
            if (tempFile.exists()) {
                if (file.delete()) {
                    if (tempFile.renameTo(file)) {
                        Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: Replaced original PDF successfully");
                    } else {
                        copyFile(tempFile, file);
                        tempFile.delete();
                        Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: Copied temp file to original PDF successfully");
                    }
                } else {
                    // Try copying directly if delete failed
                    copyFile(tempFile, file);
                    tempFile.delete();
                    Log.d("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf: Overwritten original PDF using copyFile");
                }
            }
        } catch (Exception e) {
            Log.e("ANNOTATION_DEBUG", "flattenAnnotationsIntoPdf error", e);
            e.printStackTrace();
        } finally {
            try {
                if (stamper != null) stamper.close();
            } catch (Exception e) {}
            try {
                if (reader != null) reader.close();
            } catch (Exception e) {}
            if (tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    private void clearAllAnnotations() {
        Log.d("ANNOTATION_DEBUG", "clearAllAnnotations: removing " + mAnnotationViews.size() + " views");
        Log.d("ANNOTATION_DEBUG", "clearAllAnnotations: removing " + mAnnotationViews.size() + " views");
        for (View v : mAnnotationViews) {
            removeView(v);
        }
        mAnnotationViews.clear();
        Log.d("ANNOTATION_DEBUG", "clearAllAnnotations: mAnnotationViews cleared");
        mActiveAnnotationView = null;
    }

    private void loadCustomAnnotations() {
        Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations called");

        // If we already have annotations in memory, just reposition them after the
        // delay
        // This prevents the "blinking" effect during document refreshes (e.g. after
        // highlight)
        if (!mAnnotationViews.isEmpty()) {
            Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations: already loaded, repositioning instead");
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    repositionAnnotations();
                }
            }, 500);
            return;
        }

        clearAllAnnotations();
        final String filePath = getAnnotationFilePath();
        if (filePath == null) {
            Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations: filePath is null");
            return;
        }

        // Create a backup of the sidecar when we first load it
        File file = new File(filePath);
        if (file.exists()) {
            mSidecarBackupPath = filePath + ".bak";
            copyFile(file, new File(mSidecarBackupPath));
            Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations: created backup at " + mSidecarBackupPath);
        } else {
            mSidecarBackupPath = null;
        }
        if (!file.exists()) {
            Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations: sidecar file does not exist: " + filePath);
            return;
        }

        Log.d("ANNOTATION_DEBUG", "loadCustomAnnotations: loading from " + filePath);

        try {
            StringBuilder content = new StringBuilder();
            FileReader reader = new FileReader(file);
            char[] buffer = new char[1024];
            int size;
            while ((size = reader.read(buffer)) != -1) {
                content.append(buffer, 0, size);
            }
            reader.close();

            final JSONArray array = new JSONArray(content.toString());
            Log.d("ANNOTATION_DEBUG", "Loading " + array.length() + " annotations from " + filePath);

            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    DocView docView = getPdfDocView();
                    if (docView == null)
                        return;

                    for (int i = 0; i < array.length(); i++) {
                        try {
                            JSONObject obj = array.getJSONObject(i);
                            int pageNum = obj.getInt("page");
                            int px = obj.getInt("px");
                            int py = obj.getInt("py");
                            String type = obj.getString("type");

                            boolean locked = obj.optBoolean("locked", false);

                            if (type.equals("text")) {
                                String text = obj.getString("text");
                                int width = obj.getInt("width");
                                int height = obj.getInt("height");
                                float scaleX = (float) obj.getDouble("scaleX");
                                showTextBoxAt(0, 0, pageNum, px, py, text, width, height, scaleX, locked);
                            } else if (type.equals("image")) {
                                String path = obj.getString("path");
                                int width = obj.getInt("width");
                                int height = obj.getInt("height");
                                float scaleX = (float) obj.getDouble("scaleX");
                                showImageAt(0, 0, pageNum, px, py, path, width, height, scaleX, locked);
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                        }
                    }
                    repositionAnnotations();
                    deselectAllAnnotations();
                }
            }, 1000); // Wait for pages to layout

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showTextBoxAt(float rawX, float rawY) {
        DocView docView = getPdfDocView();
        if (docView == null)
            return;

        DocPageView targetPage = null;
        for (int i = 0; i < docView.getChildCount(); i++) {
            View child = docView.getChildAt(i);
            if (child instanceof DocPageView) {
                DocPageView page = (DocPageView) child;
                Rect r = page.screenRect();
                if (r.contains((int) rawX, (int) rawY)) {
                    targetPage = page;
                    break;
                }
            }
        }

        if (targetPage == null)
            return;

        Point pagePoint = targetPage.screenToPage((int) rawX, (int) rawY);
        showTextBoxAt(rawX, rawY, targetPage.getPageNumber(), pagePoint.x, pagePoint.y, null, -1, -1, 1.0f, false);
    }

    private void showTextBoxAt(float rawX, float rawY, int pageNum, int px, int py, String text, int w, int h,
            float scaleX, boolean locked) {
        Log.d("ANNOTATION_DEBUG", "showTextBoxAt: text=[" + text + "], page=" + pageNum + ", locked=" + locked);
        final View container = LayoutInflater.from(getContext()).inflate(R.layout.layout_text_annotation, this, false);
        container.setTag(new Object[] { pageNum, new Point(px, py) }); // Store anchor info

        final EditText editText = container.findViewById(R.id.annotation_edit_text);
        if (text != null)
            editText.setText(text);
        if (w > 0 && h > 0) {
            ViewGroup.LayoutParams elp = editText.getLayoutParams();
            elp.width = w;
            elp.height = h;
            editText.setLayoutParams(elp);
        }
        editText.setScaleX(scaleX);
        final View btnCancel = container.findViewById(R.id.btn_cancel);
        final View btnFlip = container.findViewById(R.id.btn_flip);
        final View btnResize = container.findViewById(R.id.btn_resize);

        int[] rootLocation = new int[2];
        this.getLocationOnScreen(rootLocation);
        float lx = rawX - rootLocation[0];
        float ly = rawY - rootLocation[1];

        container.setX(lx - Utilities.convertDpToPixel(50)); // Center it roughly
        container.setY(ly - Utilities.convertDpToPixel(20));

        this.mAnnotationViews.add(container);
        Log.d("ANNOTATION_DEBUG", "showTextBoxAt: added to mAnnotationViews, new size=" + mAnnotationViews.size());
        if (locked) {
            applyAnnotationLock(container);
        } else {
            this.mActiveAnnotationView = container;

            // Cancel/Delete logic
            btnCancel.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    removeView(container);
                    mAnnotationViews.remove(container);
                    Log.d("ANNOTATION_DEBUG", "showTextBoxAt (Cancel): removed from mAnnotationViews, new size="
                            + mAnnotationViews.size());
                    if (mActiveAnnotationView == container)
                        mActiveAnnotationView = null;
                }
            });

            // Flip logic
            btnFlip.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    float currentScale = editText.getScaleX();
                    editText.setScaleX(currentScale * -1);
                }
            });

            // Resize logic
            btnResize.setOnTouchListener(new OnTouchListener() {
                private float lastX, lastY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            float dx = event.getRawX() - lastX;
                            float dy = event.getRawY() - lastY;

                            ViewGroup.LayoutParams elp = editText.getLayoutParams();
                            elp.width = (int) Math.max(Utilities.convertDpToPixel(50), editText.getWidth() + dx);
                            elp.height = (int) Math.max(Utilities.convertDpToPixel(30), editText.getHeight() + dy);
                            editText.setLayoutParams(elp);

                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                    }
                    return false;
                }
            });

            // Movement logic (Drag the whole container)
            container.setOnTouchListener(new OnTouchListener() {
                private float lastX, lastY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            editText.requestFocus();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            float dx = event.getRawX() - lastX;
                            float dy = event.getRawY() - lastY;
                            v.setX(v.getX() + dx);
                            v.setY(v.getY() + dy);

                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_UP:
                            // Update the anchored page point when moved manually
                            Object[] tag = (Object[]) container.getTag();
                            int pageNum = (int) tag[0];
                            DocView docView = getPdfDocView();
                            DocPageView pageView = null;
                            if (docView != null) {
                                for (int i = 0; i < docView.getChildCount(); i++) {
                                    View child = docView.getChildAt(i);
                                    if (child instanceof DocPageView) {
                                        DocPageView page = (DocPageView) child;
                                        if (page.getPageNumber() == pageNum) {
                                            pageView = page;
                                            break;
                                        }
                                    }
                                }
                            }

                            if (pageView != null) {
                                int[] loc = new int[2];
                                v.getLocationOnScreen(loc);
                                int centerX = loc[0] + v.getWidth() / 2;
                                int centerY = loc[1] + v.getHeight() / 2;

                                Point newPagePoint = pageView.screenToPage(centerX, centerY);
                                tag[1] = newPagePoint;
                            }

                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                    }
                    return false;
                }
            });
        }

        // Focus behavior
        if (!locked) {
            editText.setOnFocusChangeListener(new OnFocusChangeListener() {
                @Override
                public void onFocusChange(View v, boolean hasFocus) {
                    if (hasFocus) {
                        updateAnnotationSelectionUI(container, true);
                    }
                }
            });
        }

        this.addView(container);
        if (text == null) {
            updateAnnotationSelectionUI(container, true);
            // Show keyboard for new text boxes
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT);
            }
        } else {
            updateAnnotationSelectionUI(container, false);
        }

        setIsAddTextMode(false);
        this.updateUIAppearance();
        repositionAnnotations();
    }

    @Override
    protected void setupMagnifierOverlay() {
        super.setupMagnifierOverlay();
        if (mCircularMagnifierView != null) {
            mCircularMagnifierView.setExtraDrawCallback(new CircularMagnifierView.ExtraDrawCallback() {
                @Override
                public void onDrawExtras(Canvas canvas, float touchScreenX, float touchScreenY, float zoomFactor, float radius) {
                    if (mAnnotationViews == null || mAnnotationViews.isEmpty()) {
                        return;
                    }

                    int[] annoLoc = new int[2];
                    for (View container : mAnnotationViews) {
                        if (container != null && container.getVisibility() == VISIBLE) {
                            container.getLocationInWindow(annoLoc);
                            float annoRelX = annoLoc[0] - touchScreenX;
                            float annoRelY = annoLoc[1] - touchScreenY;

                            canvas.save();
                            canvas.translate(annoRelX, annoRelY);
                            container.draw(canvas);
                            canvas.restore();
                        }
                    }
                }
            });
        }
    }

    protected void afterFirstLayoutComplete() {
        super.afterFirstLayoutComplete();

        try {
            com.artifex.solib.ConfigOptions.a().j(true);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // Ensure we listen for scroll/zoom changes to reposition
        DocView docView = getPdfDocView();
        if (docView != null) {
            docView.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    repositionAnnotations();
                }
            });
        }
        this.btnHighLight = (EditBtn) this.createToolbarButton(R.id.btnHighlight);
        this.drawSizeOut = this.findViewById(R.id.paint_size_container);
        this.drawSizeIn = this.findViewById(R.id.paint_size);
        this.btnDeleteNote = (EditBtn) this.createToolbarButton(R.id.btnDelete);
        this.btnDrawNew = (EditBtn) this.createToolbarButton(R.id.btnDrawNew);
        this.btnText = (EditBtn) this.createToolbarButton(R.id.btnText);
        this.btnSignature = (EditBtn) this.createToolbarButton(R.id.btn_signature);

        if (this.btnSignature != null) {
            this.btnSignature.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    hideDrawingToolbox();
                    showSignatureDialog();
                }
            });
        }

        this.llBottomDraw = this.findViewById(R.id.pdf_bottom_draw);
        this.recyclerViewColor = this.findViewById(R.id.recyclerColor);

        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL,
                false);
        recyclerViewColor.setLayoutManager(layoutManager);
        recyclerViewColor.setHasFixedSize(true);

        tvSize = this.findViewById(R.id.sizeTv);

        ColorSelectionAdapter adapter = new ColorSelectionAdapter(Constants.getColorDrawList(), 3,
                new ColorSelectionAdapter.ColorChangedListener_ColorSelection() {
                    @Override
                    public void onColorChanged(String var1) {
                        DocPdfView var2 = NUIDocViewPdf.this.getPdfDocView();
                        int var2x = Color.parseColor(var1);
                        var2.setInkLineColor(var2x);
                    }
                });
        recyclerViewColor.setAdapter(adapter);

        this.b();
        seekBarThickness = this.findViewById(R.id.thickness_seekBar);

        if (getPdfDocView() != null) {
            getPdfDocView().setOnTouchListener(new OnTouchListener() {
                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    // Always deselect on touch down if we have an active annotation or selection toolbar
                    if (event.getAction() == MotionEvent.ACTION_DOWN) {
                        if (mActiveAnnotationView != null) {
                            deselectAllAnnotations();
                        }
                        hideSelectionToolbar();
                    }

                    if (!getIsAddTextMode()) {
                        // If we are in drawing mode, ensure parents don't intercept
                        if (event.getAction() == MotionEvent.ACTION_DOWN && getPdfDocView() != null
                                && getPdfDocView().getDrawMode()) {
                            v.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        return false;
                    }

                    if (event.getAction() == MotionEvent.ACTION_UP) {
                        Log.d("ANNOTATION_DEBUG", "TouchListener: ACTION_UP, mIsAddTextMode=" + getIsAddTextMode());
                        float rawX = event.getRawX();
                        float rawY = event.getRawY();
                        showTextBoxAt(rawX, rawY);
                        return true;
                    }
                    return true;
                }
            });
        }

        View ivCloseDraw = this.findViewById(R.id.iv_close_draw);
        if (ivCloseDraw != null) {
            ivCloseDraw.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (llBottomDraw.getVisibility() == VISIBLE) {
                        Utils.showHideView(getContext(), llBottomDraw, false, R.dimen.cm_dp_102);
                        onDrawButton();
                        if (btnDrawNew != null) {
                            btnDrawNew.setChoose(false);
                        }
                    }
                }
            });
        }

        seekBarThickness.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    if (NUIDocViewPdf.this.drawSizeOut != null)
                        NUIDocViewPdf.this.drawSizeOut.setVisibility(VISIBLE);
                } else if (event.getAction() == MotionEvent.ACTION_UP) {
                    if (NUIDocViewPdf.this.drawSizeOut != null)
                        NUIDocViewPdf.this.drawSizeOut.setVisibility(GONE);
                }
                return false;
            }
        });

        seekBarThickness.setOnRangeChangedListener(new RangeSeekBarChangeListener() {
            @Override
            public void onRangeValueChanged(RangeSeekBar view, float leftValue, float rightValue, boolean isFromUser) {
                activity().runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        int value = (int) leftValue;
                        if (tvSize != null)
                            tvSize.setText(String.valueOf(value));
                        DocPdfView docPdfView = NUIDocViewPdf.this.getPdfDocView();
                        if (docPdfView != null && docPdfView.getDrawMode()) {
                            docPdfView.setInkLineThickness(value);
                        }
                        if (drawSizeIn != null) {
                            LayoutParams layoutParams = (LayoutParams) drawSizeIn.getLayoutParams();
                            layoutParams.width = value;
                            layoutParams.height = value;
                            layoutParams.gravity = 17;
                            drawSizeIn.setLayoutParams(layoutParams);
                        }
                    }
                });
            }

            @Override
            public void onTrackingStarted(RangeSeekBar view, boolean isLeft) {
            }

            @Override
            public void onTrackingStopped(RangeSeekBar view, boolean isLeft) {
            }
        });

    }

    protected void checkXFA() {
        if (ConfigOptions.a().x()) {
            boolean var1;
            var1 = this.mPageCount == 0;

            if (var1) {
                boolean var2 = this.getDoc().x();
                boolean var3 = this.getDoc().y();
                if (var2 && !var3) {
                    Utilities.showMessage((Activity) this.getContext(),
                            this.getContext().getString(R.string.editor_xfa_title),
                            this.getContext().getString(R.string.editor_xfa_body));
                }
            }
        }

    }

    protected PageAdapter createAdapter() {
        return new PageAdapter(this.activity(), this, 2);
    }

    protected void createEditButtons() {
    }

    protected void createEditButtons2() {
    }

    @Override
    protected void createRecyclerColor() {

    }

    @Override
    protected void createInputView() {
        mInputView = new InputView(this.getContext(), null, this);
        this.addView(mInputView);
    }

    @Override
    protected void createInsertButtons() {
        super.createInsertButtons();
    }

    @Override
    protected void updateInsertUIAppearance() {
        if (this.btnInsertImage != null) {
            this.btnInsertImage.setEnable(true);
        }
    }

    @Override
    public void doInsertImage(String var1) {
        var1 = Utilities.preInsertImage(this.getContext(), var1);

        // Place at center of viewport
        Rect r = new Rect();
        this.getDocView().getGlobalVisibleRect(r);
        float centerX = (r.left + r.right) / 2.0f;
        float centerY = (r.top + r.bottom) / 2.0f;

        DocView docView = getPdfDocView();
        DocPageView targetPage = null;
        if (docView != null) {
            for (int i = 0; i < docView.getChildCount(); i++) {
                View child = docView.getChildAt(i);
                if (child instanceof DocPageView) {
                    DocPageView page = (DocPageView) child;
                    Rect pr = page.screenRect();
                    if (pr.contains((int) centerX, (int) centerY)) {
                        targetPage = page;
                        break;
                    }
                }
            }
        }

        if (targetPage != null) {
            Point pagePoint = targetPage.screenToPage((int) centerX, (int) centerY);
            showImageAt(centerX, centerY, targetPage.getPageNumber(), pagePoint.x, pagePoint.y, var1, -1, -1, 1.0f,
                    false);
        }
    }

    private void showImageAt(float rawX, float rawY, String imagePath) {
        // Find page at rawX, rawY
        DocView docView = getPdfDocView();
        DocPageView targetPage = null;
        if (docView != null) {
            for (int i = 0; i < docView.getChildCount(); i++) {
                View child = docView.getChildAt(i);
                if (child instanceof DocPageView) {
                    DocPageView page = (DocPageView) child;
                    Rect pr = page.screenRect();
                    if (pr.contains((int) rawX, (int) rawY)) {
                        targetPage = page;
                        break;
                    }
                }
            }
        }
        if (targetPage != null) {
            Point pagePoint = targetPage.screenToPage((int) rawX, (int) rawY);
            showImageAt(rawX, rawY, targetPage.getPageNumber(), pagePoint.x, pagePoint.y, imagePath, -1, -1, 1.0f,
                    false);
        }
        repositionAnnotations();
    }

    private void showImageAt(float rawX, float rawY, int pageNum, int px, int py, String imagePath, int w, int h,
            float scaleX, boolean locked) {
        Log.d("ANNOTATION_DEBUG", "showImageAt: path=[" + imagePath + "], page=" + pageNum + ", locked=" + locked);
        final View container = LayoutInflater.from(getContext()).inflate(R.layout.layout_image_annotation, this, false);
        container.setTag(new Object[] { pageNum, new Point(px, py) });
        container.setTag(R.id.annotation_image_view, imagePath); // Store path for persistence

        final ImageView imageView = container.findViewById(R.id.annotation_image_view);
        try {
            imageView.setImageURI(android.net.Uri.fromFile(new java.io.File(imagePath)));
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (w > 0 && h > 0) {
            ViewGroup.LayoutParams elp = imageView.getLayoutParams();
            elp.width = w;
            elp.height = h;
            imageView.setLayoutParams(elp);
        }
        imageView.setScaleX(scaleX);

        final View btnCancel = container.findViewById(R.id.btn_cancel);
        final View btnFlip = container.findViewById(R.id.btn_flip);
        final View btnResize = container.findViewById(R.id.btn_resize);

        int[] rootLocation = new int[2];
        this.getLocationOnScreen(rootLocation);
        float lx = rawX - rootLocation[0];
        float ly = rawY - rootLocation[1];

        container.setX(lx - Utilities.convertDpToPixel(75));
        container.setY(ly - Utilities.convertDpToPixel(75));

        this.mAnnotationViews.add(container);
        Log.d("ANNOTATION_DEBUG", "showImageAt: added to mAnnotationViews, new size=" + mAnnotationViews.size());
        if (locked) {
            applyAnnotationLock(container);
        } else {
            this.mActiveAnnotationView = container;

            btnCancel.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    removeView(container);
                    mAnnotationViews.remove(container);
                    Log.d("ANNOTATION_DEBUG",
                            "showImageAt (Cancel): removed from mAnnotationViews, new size=" + mAnnotationViews.size());
                    if (mActiveAnnotationView == container)
                        mActiveAnnotationView = null;
                }
            });

            btnFlip.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    float currentScale = imageView.getScaleX();
                    imageView.setScaleX(currentScale * -1);
                }
            });

            btnResize.setOnTouchListener(new OnTouchListener() {
                private float lastX, lastY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            float dx = event.getRawX() - lastX;
                            float dy = event.getRawY() - lastY;

                            ViewGroup.LayoutParams elp = imageView.getLayoutParams();
                            elp.width = (int) Math.max(Utilities.convertDpToPixel(50), imageView.getWidth() + dx);
                            elp.height = (int) Math.max(Utilities.convertDpToPixel(50), imageView.getHeight() + dy);
                            imageView.setLayoutParams(elp);

                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                    }
                    return false;
                }
            });

            container.setOnTouchListener(new OnTouchListener() {
                private float lastX, lastY;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    switch (event.getAction()) {
                        case MotionEvent.ACTION_DOWN:
                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            deselectAllAnnotations();
                            updateAnnotationSelectionUI(container, true);
                            return true;
                        case MotionEvent.ACTION_MOVE:
                            float dx = event.getRawX() - lastX;
                            float dy = event.getRawY() - lastY;
                            v.setX(v.getX() + dx);
                            v.setY(v.getY() + dy);

                            Object[] tag = (Object[]) container.getTag();
                            int pageNum = (int) tag[0];
                            DocView docView = getPdfDocView();
                            DocPageView pageView = null;
                            if (docView != null) {
                                for (int i = 0; i < docView.getChildCount(); i++) {
                                    View child = docView.getChildAt(i);
                                    if (child instanceof DocPageView) {
                                        DocPageView page = (DocPageView) child;
                                        if (page.getPageNumber() == pageNum) {
                                            pageView = page;
                                            break;
                                        }
                                    }
                                }
                            }

                            if (pageView != null) {
                                int[] loc = new int[2];
                                v.getLocationOnScreen(loc);
                                int centerX = loc[0] + v.getWidth() / 2;
                                int centerY = loc[1] + v.getHeight() / 2;
                                Point newPagePoint = pageView.screenToPage(centerX, centerY);
                                tag[1] = newPagePoint;
                            }

                            lastX = event.getRawX();
                            lastY = event.getRawY();
                            return true;
                    }
                    return false;
                }
            });
        }

        this.addView(container);
        updateAnnotationSelectionUI(container, w <= 0); // Only select if new
        setIsAddTextMode(false);
        this.updateUIAppearance();
        repositionAnnotations();
    }

    /*
     * OLD CODE:
     * protected DocView createMainView(Activity var1) {
     *     return new DocPdfView(var1);
     * }
     */

    /*
     * START OF NEW CODE: createMainView
     * Why we use this:
     * Replaces standard DocPdfView with MagnifierDocPdfView. MagnifierDocPdfView intercepts
     * long-press gestures to display the circular loupe (magnifier_effect_for_zooming.xml)
     * over the touched content beneath the user's finger instead of zooming the entire document.
     */
    @Override
    protected DocView createMainView(Activity var1) {
        return new MagnifierDocPdfView(var1);
    }

    public int getBorderColor() {
        return ContextCompat.getColor(this.getContext(), R.color.editor_header_pdf_color);
    }

    private InputView mInputView;

    @Override
    public InputView getInputView() {
        return mInputView;
    }

    protected int getLayoutId() {
        return R.layout.document_view_pdf;
    }

    public DocPdfView getPdfDocView() {
        return (DocPdfView) this.getDocView();
    }

    @Override
    public boolean documentHasBeenModified() {
        if (mAnnotationViews != null && !mAnnotationViews.isEmpty()) {
            return true;
        }
        return super.documentHasBeenModified();
    }

    protected void goBack() {
        super.goBack();
    }

    protected boolean inputViewHasFocus() {
        return false;
    }

    // @Override
    // protected boolean isRedactionMode() {
    // String var1 = this.getCurrentTab();
    // return var1 != null && var1.equals("REDACT");
    // }

    protected void layoutAfterPageLoad() {
    }

    public void onClick(View var1) {
        super.onClick(var1);

        if (var1 == this.btnEditTab) {
            if (this.getPdfDocView().getDrawMode()) {
                this.getPdfDocView().onDrawMode();
            }
            if (!this.isEditingSelection()) {
                try {
                    this.getDoc().clearSelection();
                } catch (IndexOutOfBoundsException e) {
                    e.printStackTrace();
                }
            }
        }

        if (var1 == this.btnDrawNew) {
            if (llBottomDraw.getVisibility() == VISIBLE) {
                Utils.showHideView(getContext(), llBottomDraw, false, R.dimen.cm_dp_162);
                this.onDrawButton();
                btnDrawNew.setChoose(false);

            } else if (llBottomDraw.getVisibility() == GONE) {
                Utils.showHideView(getContext(), llBottomDraw, true, R.dimen.cm_dp_162);
                this.onDrawButton();
                btnDrawNew.setChoose(true);
            }
        }
        if (var1 == this.btnHighLight) {
            hideDrawingToolbox();
            this.onHighlightButton();
            if (this.isEditingSelection()) {
                this.setEditingSelection(false);
                this.clearActiveSelection(true);
            }
        }

        if (var1 == this.btnText) {
            hideDrawingToolbox();
            this.onTextButton();
        }

        if (var1 == this.findViewById(R.id.btn_insert_image)) {
            hideDrawingToolbox();
        }

        if (var1 == this.btnSignature) {
            hideDrawingToolbox();
        }

        if (var1 == this.btnDrawNew || var1 == this.btnHighLight || var1 == this.btnDeleteNote) {
            this.mIsAddTextMode = false;
            if (mActiveAnnotationView != null) {
                EditText et = mActiveAnnotationView.findViewById(R.id.annotation_edit_text);
                if (et != null)
                    et.clearFocus();
                Utilities.hideKeyboard(getContext());
            }
        }

        if (var1 == this.btnDeleteNote) {
            this.onDeleteButton();
        }

        if (var1 == this.btnCloseEdit) {
            saveCustomAnnotations();
            this.getPdfDocView().saveNoteData();

            if (llBottomDraw.getVisibility() == VISIBLE) {
                this.onDrawButton();

                Utils.showHideView(getContext(), llBottomDraw, false, R.dimen.cm_dp_102);

            }
        }

    }

    public void onDeleteButton() {
        saveCustomAnnotations(null, false);
        // Handle deletion of our custom annotation view first
        if (mActiveAnnotationView != null) {
            EditText et = mActiveAnnotationView.findViewById(R.id.annotation_edit_text);
            if (et != null && et.isFocused()) {
                this.removeView(mActiveAnnotationView);
                mActiveAnnotationView = null;
                this.updateUIAppearance();
                return;
            }
        }

        DocPdfView var2 = this.getPdfDocView();
        c var12 = (c) this.getDoc();
        SOSelectionLimits var13 = var2.getSelectionLimits();
        boolean hasSelection = var13 != null && var13.getIsActive();

        // 1. Try deleting the currently selected annotation
        PDFAnnotation ann = var12.m();
        if (ann != null) {
            try {
                ann.destroy();
                ann.update();
            } catch (Exception e) {
                e.printStackTrace();
            }

            var12.clearSelection();
            this.updateUIAppearance();
            return;
        }

        // 2. Try deleting highlight annotation explicitly
        try {
            var12.deleteHighlightAnnotation();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 3. If text selection can be deleted
        if (this.getDoc().getSelectionCanBeDeleted()) {
            try {
                this.getDoc().selectionDelete();
            } catch (IndexOutOfBoundsException e) {
                e.printStackTrace();
            }
        }

        // 4. If selection exists but highlight still not removed
        if (hasSelection) {
            var12.clearSelection();
        } else {
            // 5. Handle drawing erase
            if (var2.getDrawMode()) {
                var2.clearInk();
            }
        }

        this.updateUIAppearance();
    }

    protected void onDeviceSizeChange() {
        super.onDeviceSizeChange();
        a.b();
    }

    @Override
    protected void onPauseCommon() {
        super.onPauseCommon();
        Log.d("ANNOTATION_DEBUG", "onPauseCommon: auto-saving annotations");
        saveCustomAnnotations();
    }

    protected void onDocCompleted() {
        if (!this.mFinished) {
            try {
                if (!this.q) {
                    this.mSession.getDoc().clearSelection();
                    this.q = true;
                }
                this.mPageCount = this.mSession.getDoc().r();
                String var1;
                if (this.mPageCount <= 0) {
                    var1 = Utilities.getOpenErrorDescription(this.getContext(), 17);
                    Utilities.showMessage((Activity) this.getContext(),
                            this.getContext().getString(R.string.editor_error), var1);
                } else {
                    this.mAdapter.setCount(this.mPageCount);
                    this.layoutNow();
                    com.artifex.solib.k.a(this.getDoc(), new com.artifex.solib.k.a() {
                        public void a(int var1, int var2, int var3, String var4, String var5, float var6, float var7) {

                        }
                    });
                    if (this.mSession.getDoc().getAuthor() == null) {
                        var1 = Utilities.getApplicationName(this.activity());
                        var1 = Utilities.getStringPreference(Utilities.getPreferencesObject(this.activity(), "general"),
                                "DocAuthKey", var1);
                        this.mSession.getDoc().setAuthor(var1);
                    }
                    mLoadedPath = this.mSession.getFileState().getOpenedPath(); // Initialize mLoadedPath
                    if (this.n instanceof com.artifex.sonui.SaveAsPdfHandler) {
                        ((com.artifex.sonui.SaveAsPdfHandler) this.n).setNUIDocView(this);
                    }
                    loadCustomAnnotations();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void hideDrawingToolbox() {
        if (llBottomDraw != null && llBottomDraw.getVisibility() == VISIBLE) {
            Utils.showHideView(getContext(), llBottomDraw, false, R.dimen.cm_dp_162);
            if (getPdfDocView().getDrawMode()) {
                onDrawButton();
            }
            if (btnDrawNew != null) {
                btnDrawNew.setChoose(false);
            }
        }
    }

    public void onDrawButton() {
        try {
            this.getPdfDocView().onDrawMode();
            this.updateUIAppearance();
        } catch (IndexOutOfBoundsException e) {
            e.printStackTrace();
        }
    }

    public void onHighlightButton() {
        saveCustomAnnotations(null, false);
        try {
            this.getDoc().addHighlightAnnotation();
        } catch (IndexOutOfBoundsException e) {
            e.printStackTrace();
        }
    }

    public void onTextButton() {
        this.mIsAddTextMode = !this.mIsAddTextMode;
        Log.d("TEXT_TOOL_DEBUG", "onTextButton called, mIsAddTextMode: " + this.mIsAddTextMode);
        if (this.mIsAddTextMode) {
            this.getPdfDocView().resetModes();
        }
        this.updateUIAppearance();
    }

    protected void onPageLoaded(int var1) {
        this.checkXFA();
        super.onPageLoaded(var1);
    }

    // public void onRedactApply() {
    // Utilities.yesNoMessage((Activity) this.getContext(), "",
    // this.getContext().getString(R.string.sodk_editor_redact_confirm_apply_body),
    // this.getContext().getString(R.string.sodk_editor_yes),
    // this.getContext().getString(R.string.sodk_editor_no), new Runnable() {
    // public void run() {
    // c var1 = (c) NUIDocViewPdf.this.getDoc();
    // var1.u();
    // var1.clearSelection();
    // NUIDocViewPdf.this.updateUIAppearance();
    // }
    // }, new Runnable() {
    // public void run() {
    // }
    // });
    // }

    // public void onRedactMark(View var1) {
    // c var2 = (c) this.getDoc();
    // var2.s();
    // var2.clearSelection();
    // this.updateUIAppearance();
    // }

    // public void onRedactRemove(View var1) {
    // if (this.getDoc().getSelectionCanBeDeleted()) {
    // this.getDoc().selectionDelete();
    // this.updateUIAppearance();
    // }
    //
    // }

    public void onRedoButton(View var1) {
        super.onRedoButton(var1);
    }

    protected void onSearch() {
        super.onSearch();
    }

    public void onUndoButton(View var1) {
        super.onUndoButton(var1);
    }

    protected void preSaveQuestion(final Runnable var1, final Runnable var2) {
        if (!((c) this.getDoc()).t()) {
            if (var1 != null) {
                var1.run();
            }

        } else {
            Utilities.yesNoMessage((Activity) this.getContext(), "",
                    this.getContext().getString(R.string.editor_redact_confirm_save),
                    this.getContext().getString(R.string.editor_yes), this.getContext().getString(R.string.editor_no),
                    new Runnable() {
                        public void run() {
                            if (var1 != null) {
                                var1.run();
                            }

                        }
                    }, new Runnable() {
                        public void run() {
                            if (var2 != null) {
                                var2.run();
                            }

                        }
                    });
        }
    }

    private void showSignatureDialog() {
        SignatureDialogFragment dialog = new SignatureDialogFragment();
        dialog.setOnSignatureListener(new SignatureDialogFragment.OnSignatureListener() {
            @Override
            public void onSignatureCaptured(String path) {
                // Place at center of viewport
                Rect r = new Rect();
                getDocView().getGlobalVisibleRect(r);
                float centerX = (r.left + r.right) / 2.0f;
                float centerY = (r.top + r.bottom) / 2.0f;

                DocView docView = getPdfDocView();
                DocPageView targetPage = null;
                if (docView != null) {
                    for (int i = 0; i < docView.getChildCount(); i++) {
                        View child = docView.getChildAt(i);
                        if (child instanceof DocPageView) {
                            DocPageView page = (DocPageView) child;
                            Rect pr = page.screenRect();
                            if (pr.contains((int) centerX, (int) centerY)) {
                                targetPage = page;
                                break;
                            }
                        }
                    }
                }

                if (targetPage != null) {
                    Point pagePoint = targetPage.screenToPage((int) centerX, (int) centerY);
                    showImageAt(centerX, centerY, targetPage.getPageNumber(), pagePoint.x, pagePoint.y, path, -1, -1,
                            1.0f, false);
                } else {
                    // Fallback to first visible page or first page if center is not over any page
                    DocPageView fallbackPage = null;
                    if (docView != null && docView.getChildCount() > 0) {
                        for (int i = 0; i < docView.getChildCount(); i++) {
                            View child = docView.getChildAt(i);
                            if (child instanceof DocPageView && child.getVisibility() == VISIBLE) {
                                fallbackPage = (DocPageView) child;
                                break;
                            }
                        }
                        if (fallbackPage == null && docView.getChildCount() > 0) {
                            View child = docView.getChildAt(0);
                            if (child instanceof DocPageView)
                                fallbackPage = (DocPageView) child;
                        }
                    }

                    if (fallbackPage != null) {
                        Rect pr = fallbackPage.screenRect();
                        float fx = (pr.left + pr.right) / 2.0f;
                        float fy = (pr.top + pr.bottom) / 2.0f;
                        Point pagePoint = fallbackPage.screenToPage((int) fx, (int) fy);
                        showImageAt(fx, fy, fallbackPage.getPageNumber(), pagePoint.x, pagePoint.y, path, -1, -1, 1.0f,
                                false);
                    } else {
                        showImageAt(centerX, centerY, path);
                    }
                }
            }
        });
        dialog.show(((androidx.fragment.app.FragmentActivity) getContext()).getSupportFragmentManager(), "signature");
    }

    protected void prepareToGoBack() {
        saveCustomAnnotations();
        if (this.mSession == null || this.mSession.getDoc() != null) {
            if (this.getPdfDocView() != null) {
                this.getPdfDocView().resetModes();
            }
        }
    }

    public void preSave() {
        Log.d("ANNOTATION_DEBUG", "preSave called");
        // Removed saveCustomAnnotations() from here to fix "Save As" issue.
        // Saving is now handled by SaveAsPdfHandler.performSave(path)
        super.preSave();
    }

    @Override
    public void prefinish() {
        Log.d("ANNOTATION_DEBUG", "prefinish called, mIsSaving=" + mIsSaving);
        String sidecarPath = getAnnotationFilePath();

        if (mIsSaving) {
            // Document was saved successfully, commit the sidecar by deleting the backup
            if (mSidecarBackupPath != null) {
                new File(mSidecarBackupPath).delete();
                Log.d("ANNOTATION_DEBUG", "prefinish: save successful, deleted backup");
            }
        } else {
            // Document was DISCARDED or closed without saving
            if (mSidecarBackupPath != null) {
                // Restore from backup
                File mainFile = new File(sidecarPath);
                File backupFile = new File(mSidecarBackupPath);
                if (backupFile.exists()) {
                    copyFile(backupFile, mainFile);
                    backupFile.delete();
                    Log.d("ANNOTATION_DEBUG", "prefinish: discarded changes, restored sidecar from backup");
                }
            } else {
                // No backup existed (it was a new sidecar), delete it
                File mainFile = new File(sidecarPath);
                if (mainFile.exists()) {
                    mainFile.delete();
                    Log.d("ANNOTATION_DEBUG", "prefinish: discarded changes, deleted new sidecar");
                }
            }
        }
        super.prefinish();
    }

    private void copyFile(File src, File dst) {
        try (java.io.FileInputStream in = new java.io.FileInputStream(src);
                java.io.FileOutputStream out = new java.io.FileOutputStream(dst)) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
        } catch (IOException e) {
            Log.e("ANNOTATION_DEBUG", "copyFile error", e);
        }
    }

    public void reloadFile() {
        Log.d("ANNOTATION_DEBUG", "reloadFile called");
        String oldPath = mLoadedPath;
        c cVar = (c) getDoc();
        String openedPath = this.mSession.getFileState().getOpenedPath();
        Log.d("ANNOTATION_DEBUG", "reloadFile: oldPath=" + oldPath + ", openedPath=" + openedPath);

        if (cVar != null && openedPath != null) {
            // Handle Save As: copy sidecar to new path hash
            if (oldPath != null && !oldPath.equals(openedPath)) {
                Log.d("ANNOTATION_DEBUG", "reloadFile: path changed, copying sidecar");
                // Save current annotations to OLD path first to ensure they are captured
                saveCustomAnnotations(oldPath);
                copySidecar(oldPath, openedPath);
            }
            mLoadedPath = openedPath;
            Log.d("ANNOTATION_DEBUG", "reloadFile: mLoadedPath updated to " + mLoadedPath);

            if (!cVar.h()) {
                if (!cVar.f()) {
                    if (com.artifex.solib.a.a(openedPath) < cVar.a()) {
                        return;
                    }
                } else {
                    return;
                }
            }

            // Postponing reload to ensure file is not locked by save-as process
            Log.d("ANNOTATION_DEBUG", "reloadFile: postponing reload by 300ms");
            final String finalPath = openedPath;
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    Log.d("ANNOTATION_DEBUG", "reloadFile: performing postponed reload for " + finalPath);
                    cVar.a(false);
                    cVar.a(finalPath);
                    final AppLoadingDialog createAndShowWaitSpinner = new AppLoadingDialog(getContext());
                    if (createAndShowWaitSpinner.getWindow() != null) {
                        createAndShowWaitSpinner.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    }
                    createAndShowWaitSpinner.show();
                    cVar.a(new c.c() {
                        public void a() {
                            if (NUIDocViewPdf.this.getDocView() != null) {
                                NUIDocViewPdf.this.getDocView().onReloadFile();
                            }
                            if (NUIDocViewPdf.this.usePagesView() && NUIDocViewPdf.this.getDocListPagesView() != null) {
                                NUIDocViewPdf.this.getDocListPagesView().onReloadFile();
                            }
                            createAndShowWaitSpinner.dismiss();
                        }
                    });
                }
            }, 300);
        } else {
            Log.i("Thangfix", "loi null roi");
        }
    }

    public void setConfigurableButtons() {
        super.setConfigurableButtons();
        this.b();
    }

    protected boolean shouldConfigureSaveAsPDFButton() {
        return false;
    }

    protected void updateUIAppearance() {
        DocPdfView var1 = this.getPdfDocView();
        this.updateSaveUIAppearance();
        this.updateUndoUIAppearance();
        if (!this.isDocViewReady() || var1 == null || this.getDoc() == null) {
            return;
        }
        SOSelectionLimits var2 = var1.getSelectionLimits();
        if (var2 != null && var2.getIsActive()) {
            var2.getIsCaret();
        }

        boolean var3 = this.getDoc().getSelectionCanBeDeleted();
        boolean var4 = this.getDoc().getSelectionIsAlterableTextSelection();
        boolean isActive = var2 != null && var2.getIsActive();

        boolean var6 = var1.getDrawMode();
        this.btnDrawNew.setSelected(var6);
        boolean var5 = ((DocPdfView) this.getDocView()).hasNotSavedInk();
        EditBtn var11 = this.btnDeleteNote;
        c var12 = (c) this.getDoc();
        boolean isAnnotation = var12.n();
        
        // Match the reference logic for enablement
        boolean canDelete = (var6 && var5) || var3 || isAnnotation || var4;
        var11.setEnable(canDelete);
        
        // Hide/Disable other tools when drawing
        boolean otherToolsEnabled = !var6;
        var11.setEnable(otherToolsEnabled || canDelete); 
        this.btnHighLight.setSelected(false); // Highlight is currently one-shot, can be updated if mode added
        this.btnText.setSelected(this.mIsAddTextMode);
        this.btnSignature.setSelected(false);
        this.btnDeleteNote.setSelected(false);

        if (var3) {
            var12.n();
        }

        this.getPdfDocView().onSelectionChanged();
    }

    protected void updateUndoUIAppearance() {
        this.btnUndo.setVisibility(GONE);
        this.btnRedo.setVisibility(GONE);
    }

    @Override
    protected String getPageNumberText() {
        return "Page " + (this.pageNumber + 1) + " of " + this.getPageCount();
    }
}
