package com.artifex.sonui.editor;

import android.app.Activity;
import android.content.Context;
import android.supportv1.v4.content.ContextCompat;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;

import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.ui.customviews.BottomButtonView;

public class NUIDocViewOther extends NUIDocView {
    private BottomButtonView btnPrintTab;

    public NUIDocViewOther(Context var1) {
        super(var1);
        this.a();
    }

    public NUIDocViewOther(Context var1, AttributeSet var2) {
        super(var1, var2);
        this.a();
    }

    public NUIDocViewOther(Context var1, AttributeSet var2, int var3) {
        super(var1, var2, var3);
        this.a();
    }

    private void a() {
    }

    protected void updateUndoUIAppearance() {
        this.btnUndo.setVisibility(GONE);
        this.btnRedo.setVisibility(GONE);
    }

    private String getFileExtension() {
        if (this.mStartUri != null) {
            return com.artifex.solib.a.a(this.getContext(), this.mStartUri);
        } else {
            String var1;
            if (this.mSession != null) {
                var1 = this.mSession.getUserPath();
            } else if (this.mState != null) {
                var1 = this.mState.getInternalPath();
            } else {
                var1 = "";
            }
            return com.artifex.solib.a.g(var1);
        }
    }

    private boolean isImageFile() {
        String ext = getFileExtension();
        return ext != null && (ext.equalsIgnoreCase("png") || ext.equalsIgnoreCase("jpg") 
                || ext.equalsIgnoreCase("jpeg") || ext.equalsIgnoreCase("gif") 
                || ext.equalsIgnoreCase("bmp") || ext.equalsIgnoreCase("webp"));
    }

    protected void afterFirstLayoutComplete() {
        super.afterFirstLayoutComplete();
        this.btnPrintTab = (BottomButtonView) this.createToolbarButton(R.id.btnPrintTab);
        
        // Hide edit tab in bottom bar for all files in NUIDocViewOther (txt and images)
        if (this.btnEditTab != null) {
            this.btnEditTab.setVisibility(GONE);
        }

        // Hide save button and its circular background container in top bar
        if (this.btnSave != null) {
            this.btnSave.setVisibility(GONE);
            if (this.btnSave.getParent() instanceof View) {
                ((View) this.btnSave.getParent()).setVisibility(GONE);
            }
        }

        // When displaying an image file, also hide the search tab button
        if (isImageFile()) {
            if (this.btnSearchTab != null) {
                this.btnSearchTab.setVisibility(GONE);
            }
        }
    }

    @Override
    public void setConfigurableButtons() {
        super.setConfigurableButtons();
        if (this.btnSave != null) {
            this.btnSave.setVisibility(GONE);
            if (this.btnSave.getParent() instanceof View) {
                ((View) this.btnSave.getParent()).setVisibility(GONE);
            }
        }
        if (this.btnEditTab != null) {
            this.btnEditTab.setVisibility(GONE);
        }
    }

    @Override
    protected void updateSaveUIAppearance() {
        super.updateSaveUIAppearance();
        if (this.btnSave != null) {
            this.btnSave.setVisibility(GONE);
            if (this.btnSave.getParent() instanceof View) {
                ((View) this.btnSave.getParent()).setVisibility(GONE);
            }
        }
    }

    protected PageAdapter createAdapter() {
        return new PageAdapter(this.activity(), this, 1);
    }

    protected void createEditButtons() {
    }

    protected void createEditButtons2() {
    }

    protected void createInputView() {
    }

    protected void createInsertButtons() {
    }

    protected DocView createMainView(Activity var1) {
        return new MagnifierDocTextView(var1);
    }

    public int getBorderColor() {
        return ContextCompat.getColor(this.getContext(), R.color.editor_selected_page_border_color);
    }

    protected int getLayoutId() {
        return R.layout.document_view_other;
    }

    protected boolean hasRedo() {
        return false;
    }

    protected boolean hasSearch() {
        String var1 = this.getFileExtension();
        return var1 != null && var1.compareToIgnoreCase("txt") == 0;
    }

    protected boolean hasUndo() {
        return false;
    }

    protected boolean inputViewHasFocus() {
        return false;
    }

    public void onClick(View var1) {
        super.onClick(var1);
        if (var1 == btnPrintTab) {
            Log.d("NUIDocViewOther", "btnPrintTab clicked in bottom bar");
            this.onPrintButton();
        }
    }

    @Override
    public void onPrintButton() {
        String ext = getFileExtension();
        Log.d("NUIDocViewOther", "onPrintButton called, fileExt=" + ext);
        if (isImageFile()) {
            printImage();
        } else if ("txt".equalsIgnoreCase(ext)) {
            printTxtFile();
        } else {
            super.onPrintButton();
        }
    }

    private void printTxtFile() {
        Log.d("NUIDocViewOther", "printTxtFile called");
        try {
            PrintHelperPdf.setPrinting(false);

            Context context = getContext();
            Activity activity = this.activity();
            if (activity == null && context instanceof Activity) {
                activity = (Activity) context;
            }
            if (activity == null || activity.isFinishing()) {
                Log.e("NUIDocViewOther", "printTxtFile: activity is null or finishing");
                return;
            }

            // Resolve file path / URI
            String path = null;
            if (getSession() != null && getSession().getUserPath() != null) {
                path = getSession().getUserPath();
            }
            if (path == null && getSession() != null && getSession().getFileState() != null) {
                path = getSession().getFileState().getOpenedPath();
                if (path == null) path = getSession().getFileState().getUserPath();
                if (path == null) path = getSession().getFileState().getInternalPath();
            }
            if (path == null && this.mStartUri != null && "file".equalsIgnoreCase(this.mStartUri.getScheme())) {
                path = this.mStartUri.getPath();
            }

            Log.d("NUIDocViewOther", "printTxtFile: resolved path=" + path + ", mStartUri=" + this.mStartUri);

            Uri targetUri = null;
            if (path != null) {
                File f = new File(path);
                if (f.exists() && f.canRead()) {
                    targetUri = Uri.fromFile(f);
                }
            }
            if (targetUri == null && this.mStartUri != null) {
                targetUri = this.mStartUri;
            }

            if (targetUri != null) {
                Log.d("NUIDocViewOther", "printTxtFile: delegating to PdfPrintUtils.printTxt_Utils with " + targetUri);
                com.arkay.gkinhindi.docHelper.PdfPrintUtils.printTxt_Utils(activity, targetUri);
            } else {
                Log.e("NUIDocViewOther", "printTxtFile: targetUri is null");
                Toast.makeText(activity, "Cannot find text file to print", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("NUIDocViewOther", "printTxtFile exception", e);
            e.printStackTrace();
        }
    }

    private void printImage() {
        try {
            // Reset any disabled-printing flag that might block the print dialog
            PrintHelperPdf.setPrinting(false);

            Context context = getContext();
            Activity activity = this.activity();
            if (activity == null && context instanceof Activity) {
                activity = (Activity) context;
            }
            if (activity == null || activity.isFinishing()) {
                Log.e("NUIDocViewOther", "Cannot print image: activity context is null or finishing");
                return;
            }

            // Resolve image path
            String path = null;
            if (getSession() != null && getSession().getUserPath() != null) {
                path = getSession().getUserPath();
            }
            if (path == null && getSession() != null && getSession().getFileState() != null) {
                path = getSession().getFileState().getOpenedPath();
                if (path == null) path = getSession().getFileState().getUserPath();
                if (path == null) path = getSession().getFileState().getInternalPath();
            }
            if (path == null && this.mStartUri != null && "file".equalsIgnoreCase(this.mStartUri.getScheme())) {
                path = this.mStartUri.getPath();
            }

            // Attempt to load bitmap safely
            Bitmap bitmap = null;
            if (path != null) {
                File imgFile = new File(path);
                if (imgFile.exists() && imgFile.canRead()) {
                    bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                }
            }
            if (bitmap == null && this.mStartUri != null) {
                try (InputStream is = activity.getContentResolver().openInputStream(this.mStartUri)) {
                    if (is != null) {
                        bitmap = BitmapFactory.decodeStream(is);
                    }
                } catch (Exception ignored) {}
            }

            final Activity act = activity;
            final Bitmap finalBitmap = bitmap;
            final Uri finalUri = (this.mStartUri != null) ? this.mStartUri : (path != null ? Uri.fromFile(new File(path)) : null);
            final String jobName = (path != null) ? new File(path).getName() : "Print Image";

            act.runOnUiThread(() -> {
                try {
                    androidx.print.PrintHelper printHelper = new androidx.print.PrintHelper(act);
                    printHelper.setScaleMode(androidx.print.PrintHelper.SCALE_MODE_FIT);
                    if (finalBitmap != null) {
                        printHelper.printBitmap(jobName, finalBitmap);
                    } else if (finalUri != null) {
                        printHelper.printBitmap(jobName, finalUri);
                    } else {
                        Toast.makeText(act, "Cannot find image to print", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    Toast.makeText(act, "Error opening print dialog: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    protected void onFullScreenHide() {
        super.onFullScreenHide();
        this.layoutNow();
    }

    public void onPause() {
        this.onPauseCommon();
    }

    public void onRedoButton(View var1) {
        super.onRedoButton(var1);
    }

    public void onResume() {
        this.onResumeCommon();
    }

    public void onUndoButton(View var1) {
        super.onUndoButton(var1);
    }

    protected void scaleHeader() {
        this.scaleToolbar();

    }

    public void showUI(boolean var1) {
        super.showUI(var1);
        this.layoutNow();
    }

    @Override
    protected void createRecyclerColor() {

    }

    protected void updateUIAppearance() {
        this.updateUndoUIAppearance();

    }

    protected boolean usePagesView() {
        return false;
    }
}
