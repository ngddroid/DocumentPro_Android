package com.docpro.scanner.engine;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.constraintlayout.motion.widget.MotionLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.airbnb.lottie.LottieAnimationView;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.MyApplication;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.AppExecutor.FileCompressionExecutor;
import com.arkay.gkinhindi.AppExecutor.PdfMergeManager;
import com.arkay.gkinhindi.AppExecutor.ImageToPdfConverter;
import com.arkay.gkinhindi.AppExecutor.RemovePasswordExecutor;
import com.arkay.gkinhindi.AppExecutor.SetPasswordManager;
import com.arkay.gkinhindi.AppExecutor.SplitDocExecutor;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import com.arkay.gkinhindi.ui.dialog.AppLoadingDialog;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.util.ArrayList;

public class ProcessingTaskActivity extends AppCompatActivity {

    public AppCompatTextView txtProgressPercent;
    public ProgressBar taskProgressBar;
    public AppCompatTextView txtToolTitle;
    public TextView txtDocumentName;
    public TextView txtDocumentPath;
    public TextView txtExecutionResult;
    public View btnShareResult;
    public View btnOpenResult;
    public MotionLayout layoutPhase1;
    public View layoutPhase2;
    public LottieAnimationView animSuccess;
    public LottieAnimationView animWorkingBackground;
    public AppCompatImageView btnAbortTask;
    public AppCompatImageView imgDocPreview;

    public AppCompatTextView txtCurrentPageStatus;
    public AppCompatTextView txtStatusInfo;

    public PDFReaderModel finalPdfResult;
    public AppCompatImageView btnStopTaskExecutor;

    // Aliases for compatibility with old executors
    public AppCompatImageView btnClose;
    public AppCompatImageView btnStopExecutor;
    public ProgressBar progressBar;
    public AppCompatTextView tvTool;
    public AppCompatTextView tvPercent;
    public MotionLayout motionLayout1;
    public View motionLayout2;
    public LottieAnimationView ltAnimBg;
    public LottieAnimationView ltAnimDone;
    public TextView tvPdfName;
    public TextView tvPdfPath;
    public TextView tvResult;
    public AppCompatImageView imgThumbnail;
    public TextView tvPageNumber;
    public PDFReaderModel pdfModelFinal;

    public FileCompressionExecutor coreCompressExecutor;
    public ImageToPdfConverter corePhotoToPdfExecutor;
    public PdfMergeManager coreMergeExecutor;
    public SetPasswordManager coreLockExecutor;
    public SplitDocExecutor coreSplitExecutor;
    public RemovePasswordExecutor coreUnlockExecutor;

    private int activeTaskId = -1;
    private boolean redirectedToResult = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.layout_task_processor);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.lay_task_processor_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        bindViews();
        processIntentTask();
    }

    private void processIntentTask() {
        Intent taskIntent = getIntent();
        if (taskIntent != null) {
            int taskId = taskIntent.getIntExtra(Constants.EXTRA_TOOL_TYPE, 1);
            activeTaskId = taskId;
            if (taskId == Constants.TOOL_ID_COMPRESS) {
                PDFReaderModel model = (PDFReaderModel) taskIntent
                        .getSerializableExtra(Constants.EXTRA_PDF_MODEL);
                if (model != null) {
                    coreCompressExecutor = new FileCompressionExecutor(this, model.getAbsolutePath_PDFModel());
                    coreCompressExecutor.executeTask_FileCompression();
                }
            } else if (taskId == Constants.TOOL_ID_MERGE) {
                String name = taskIntent.getStringExtra(Constants.MERGE_PDF_FILE);
                ArrayList<PDFReaderModel> models = MyApplication.getInstance().getMergedPdfList();
                ArrayList<String> filePaths = new ArrayList<>();
                for (int i = 0; i < models.size(); i++) {
                    filePaths.add(models.get(i).getAbsolutePath_PDFModel());
                }
                coreMergeExecutor = new PdfMergeManager(this, filePaths, name);
                coreMergeExecutor.executeTask_PdfMergeManager();
            } else if (taskId == Constants.TOOL_ID_SPLIT) {
                PDFReaderModel model = (PDFReaderModel) taskIntent
                        .getSerializableExtra(Constants.EXTRA_PDF_MODEL);
                if (model != null) {
                    String name = taskIntent.getStringExtra(Constants.EXTRA_PDF_FILE_NAME);
                    coreSplitExecutor = new SplitDocExecutor(this, name,
                            MyApplication.getInstance().getArrayListSplit(), model.getAbsolutePath_PDFModel());
                    coreSplitExecutor.executeTask_SplitDoc();
                }
            } else if (taskId == Constants.TOOL_ID_LOCK_PDF) {
                PDFReaderModel model = (PDFReaderModel) taskIntent
                        .getSerializableExtra(Constants.EXTRA_PDF_MODEL);
                String pass = taskIntent.getStringExtra(Constants.PDF_SET_PASSWORD);
                if (model != null && pass != null) {
                    coreLockExecutor = new SetPasswordManager(ProcessingTaskActivity.this, pass, model);
                    coreLockExecutor.executeTask_setPW();
                }
            } else if (taskId == Constants.TOOL_ID_UNLOCK_PDF) {
                PDFReaderModel model = (PDFReaderModel) taskIntent
                        .getSerializableExtra(Constants.EXTRA_PDF_MODEL);
                String pass = taskIntent.getStringExtra(Constants.PDF_SET_PASSWORD);
                if (model != null && pass != null) {
                    coreUnlockExecutor = new RemovePasswordExecutor(ProcessingTaskActivity.this, pass, model);
                    coreUnlockExecutor.executeTask_removePW();
                }
            } else if (taskId == Constants.TOOL_ID_PHOTO_TO_PDF) {
                String name = taskIntent.getStringExtra(Constants.PHOTO_TO_PDF_FILE_NAME);
                corePhotoToPdfExecutor = new ImageToPdfConverter(this, name,
                        MyApplication.getInstance().getSplitIndices());
                corePhotoToPdfExecutor.executeTask_ImageToPdfConverter();
            }
        }
    }

    public void showCompletionUI(Runnable successUIRunner) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        AppLoadingDialog dialog = new AppLoadingDialog(this);
        dialog.setMessage(getString(R.string.sodk_editor_please_wait));
        dialog.show();

        new Handler(getMainLooper()).postDelayed(() -> {
            try {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                dialog.dismiss();
                if (successUIRunner != null) {
                    successUIRunner.run();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 1000);
    }

    public void redirectToResultsAfterDone() {
        // Redirection is now manual via ResultViewerActivity if needed,
        // or we just show the success UI in this Activity.
        // Keeping the method for compatibility but it will do nothing now
        // as we want to stay on the success screen.
    }

    private void bindViews() {
        btnStopTaskExecutor = findViewById(R.id.btnStopExecutor);
        txtProgressPercent = findViewById(R.id.operateProgressTv);
        taskProgressBar = findViewById(R.id.progressbar);
        txtToolTitle = findViewById(R.id.operateDescTv);

        txtDocumentName = findViewById(R.id.fileNameTv);
        txtDocumentPath = findViewById(R.id.filePathTv);
        txtExecutionResult = findViewById(R.id.titleTv);
        txtStatusInfo = findViewById(R.id.resultTv);
        btnShareResult = findViewById(R.id.shareTv);
        btnOpenResult = findViewById(R.id.openTv);
        animWorkingBackground = findViewById(R.id.bgAnimView);
        animSuccess = findViewById(R.id.animationView);
        btnAbortTask = findViewById(R.id.operateCloseImg);
        imgDocPreview = findViewById(R.id.previewImg);
        txtCurrentPageStatus = findViewById(R.id.indexTv);
        layoutPhase1 = findViewById(R.id.inc_task_progress);
        layoutPhase2 = findViewById(R.id.inc_task_completion);

        // Bind aliases
        btnClose = btnAbortTask;
        btnStopExecutor = btnStopTaskExecutor;
        progressBar = taskProgressBar;
        tvTool = txtToolTitle;
        tvPercent = txtProgressPercent;
        motionLayout1 = layoutPhase1;
        motionLayout2 = layoutPhase2;
        ltAnimBg = animWorkingBackground;
        ltAnimDone = animSuccess;
        tvPdfName = txtDocumentName;
        tvPdfPath = txtDocumentPath;
        tvResult = txtStatusInfo;
        imgThumbnail = imgDocPreview;
        tvPageNumber = txtCurrentPageStatus;
        // pdfModelFinal will be set by executors directly as before

        btnOpenResult.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                File targetFile = new File(pdfModelFinal.getAbsolutePath_PDFModel());
                Utils.openFile(ProcessingTaskActivity.this, targetFile);
            }
        });
        btnShareResult.setOnClickListener(
                v -> Utils.shareFile(ProcessingTaskActivity.this, new File(pdfModelFinal.getFileUri_PDFModel())));

        // Bind and handle new Home button click listener
        View btnHome = findViewById(R.id.operateHomeImg);
        if (btnHome != null) {
            btnHome.setOnClickListener(v -> navigateToMainTools());
        }
    }

    private void navigateToMainTools() {
        Intent intent = new Intent(this, com.arkay.gkinhindi.ui.activities.MainActivity.class);
        intent.putExtra("EXTRA_START_TAB", 1); // 1 = Tools tab
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (coreCompressExecutor != null)
            coreCompressExecutor.shutdownNow_FileCompression();
        if (corePhotoToPdfExecutor != null)
            corePhotoToPdfExecutor.shutdownNow_ImageToPdfConverter();
        if (coreMergeExecutor != null)
            coreMergeExecutor.shutdownNow_PdfMergeManager();
        if (coreLockExecutor != null)
            coreLockExecutor.shutdownNow_setPW();
        if (coreUnlockExecutor != null)
            coreUnlockExecutor.shutdownNow_removePW();
        if (coreSplitExecutor != null)
            coreSplitExecutor.shutdownNow_SplitDoc();
    }
}
