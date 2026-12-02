package com.docpro.scanner.selector;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.airbnb.lottie.LottieAnimationView;
import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FileSelectionAdapter;
import com.arkay.gkinhindi.docHelper.PdfPrintUtils;
import com.arkay.gkinhindi.clickListener.PdfSelectionListener;
import com.arkay.gkinhindi.clickListener.PasswordClickListener;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.ui.activities.SharePdfAsImageActivity;
import com.arkay.gkinhindi.ui.activities.SplitChooseFileActivity;
import com.docpro.scanner.engine.ProcessingTaskActivity;
import com.arkay.gkinhindi.ui.customviews.EmptyStateRecyclerView;
import com.arkay.gkinhindi.ui.dialog.PasswordSetupDialog;
import com.arkay.gkinhindi.utils.DialogManagerUtils;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class DocPickerActivity extends AppCompatActivity implements PdfSelectionListener {
    private EmptyStateRecyclerView rvPicker;
    private FileSelectionAdapter pickerAdapter;
    private LottieAnimationView lottieLoader;
    private ArrayList<PDFReaderModel> docList;
    private int operationMode;
    private final Executor asyncExecutor = Executors.newSingleThreadExecutor();
    private android.widget.ImageView ivBack;
    private android.widget.TextView tvToolbarName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.layout_picker_doc);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.lay_picker_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        configureToolbar();
        setupPickerViews();
        extractIntentData();
        fetchFilesAsync();
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            operationMode = intent.getIntExtra(Constants.EXTRA_TOOL_TYPE, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchFilesAsync();
    }

    private void configureToolbar() {
        Toolbar topToolbar = findViewById(R.id.toolbar_doc_picker);
        ivBack = findViewById(R.id.iv_back);
        tvToolbarName = findViewById(R.id.tv_name);

        ivBack.setOnClickListener(v -> finish());
        tvToolbarName.setText(R.string.toolbar_title_select_file);

        setSupportActionBar(topToolbar);
        if (getSupportActionBar() != null) {
            Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setDisplayShowHomeEnabled(false);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupPickerViews() {
        lottieLoader = findViewById(R.id.lottie_loading_picker);
        rvPicker = findViewById(R.id.rv_document_picker);
        rvPicker.setHasFixedSize(true);
        LinearLayoutManager pickerLayoutManager = new LinearLayoutManager(this);
        rvPicker.setLayoutManager(pickerLayoutManager);
        rvPicker.setEmptyView(findViewById(R.id.txt_empty_doc_label));
        docList = new ArrayList<>();
    }

    private void fetchFilesAsync() {
        asyncExecutor.execute(new Runnable() {
            @Override
            public void run() {
                if (operationMode == Constants.TOOL_ID_UNLOCK_PDF) {
                    docList = Utils.getLockPDF(DocPickerActivity.this);
                } else {
                    docList = Utils.getUnLockPDF(DocPickerActivity.this);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        pickerAdapter = new FileSelectionAdapter(DocPickerActivity.this, docList,
                                DocPickerActivity.this);
                        rvPicker.setAdapter(pickerAdapter);
                        lottieLoader.setVisibility(View.GONE);
                        rvPicker.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    @Override
    public void onPdfSelect(PDFReaderModel pdfModel_listener, int position) {
        if (operationMode == Constants.TOOL_ID_PRINT) {
            if (pdfModel_listener.isProtected_PDFModel()) {
                DialogManagerUtils.showProtectedFileDialog(DocPickerActivity.this,
                        R.string.toast_print_password_protected);
            } else {
                PdfPrintUtils.printPdf_Utils(this,
                        Uri.fromFile(new File(pdfModel_listener.getAbsolutePath_PDFModel())));
            }
        } else if (operationMode == Constants.TOOL_ID_COMPRESS) {
            if (pdfModel_listener.isProtected_PDFModel()) {
                DialogManagerUtils.showProtectedFileDialog(DocPickerActivity.this,
                        R.string.toast_compress_password_protected);
            } else {
                AdsUtils.showRewardedAdSave(
                        DocPickerActivity.this,
                        BuildConfig.reward_save_2ID,
                        BuildConfig.reward_save,
                        Constants.reward_save_2ID,
                        Constants.reward_save,
                        () -> {
                            Intent taskIntent = new Intent(DocPickerActivity.this, ProcessingTaskActivity.class);
                            taskIntent.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_COMPRESS);
                            taskIntent.putExtra(Constants.EXTRA_PDF_MODEL, pdfModel_listener);
                            startActivity(taskIntent);
                            finish();
                        }
                );
            }
        } else if (operationMode == Constants.TOOL_ID_SPLIT) {
            if (pdfModel_listener.isProtected_PDFModel()) {
                DialogManagerUtils.showProtectedFileDialog(DocPickerActivity.this,
                        R.string.toast_split_password_protected);
            } else {
                Intent splitIntent = new Intent(this, SplitChooseFileActivity.class);
                splitIntent.putExtra(Constants.EXTRA_PDF_MODEL, pdfModel_listener);
                startActivity(splitIntent);
                finish();
            }
        } else if (operationMode == Constants.TOOL_PDF_TO_PHOTO) {
            if (pdfModel_listener.isProtected_PDFModel()) {
                DialogManagerUtils.showProtectedFileDialog(DocPickerActivity.this,
                        R.string.toast_convert_password_protected);
            } else {
                Intent convertIntent = new Intent(this, SharePdfAsImageActivity.class);
                convertIntent.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_PDF_TO_PHOTO);
                convertIntent.putExtra(Constants.EXTRA_PDF_MODEL, pdfModel_listener);
                startActivity(convertIntent);
                finish();
            }
        } else if (operationMode == Constants.TOOL_ID_LOCK_PDF) {
            if (pdfModel_listener.isProtected_PDFModel()) {
                DialogManagerUtils.showProtectedFileDialog(DocPickerActivity.this,
                        R.string.toast_convert_password_protected);
            } else {
                final PasswordSetupDialog[] passwordDialogArr = new PasswordSetupDialog[1];
                passwordDialogArr[0] = DialogManagerUtils.showPasswordSetup(this, new PasswordClickListener() {
                    @Override
                    public void onOkClickListener(String pass) {
                        if (passwordDialogArr[0] != null) {
                            passwordDialogArr[0].dismiss();
                        }
                        AdsUtils.showRewardedAdSave(
                                DocPickerActivity.this,
                                BuildConfig.reward_save_2ID,
                                BuildConfig.reward_save,
                                Constants.reward_save_2ID,
                                Constants.reward_save,
                                () -> {
                                    Intent taskIntent = new Intent(DocPickerActivity.this, ProcessingTaskActivity.class);
                                    taskIntent.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_LOCK_PDF);
                                    taskIntent.putExtra(Constants.EXTRA_PDF_MODEL, pdfModel_listener);
                                    taskIntent.putExtra(Constants.PDF_SET_PASSWORD, pass);
                                    startActivity(taskIntent);
                                    finish();
                                }
                        );
                    }
                });
            }
        } else if (operationMode == Constants.TOOL_ID_UNLOCK_PDF) {
            DialogManagerUtils.showPdfPasswordRemoval(this, pdfModel_listener, new PasswordClickListener() {
                @Override
                public void onOkClickListener(String pass) {
                    AdsUtils.showRewardedAdSave(
                            DocPickerActivity.this,
                            BuildConfig.reward_save_2ID,
                            BuildConfig.reward_save,
                            Constants.reward_save_2ID,
                            Constants.reward_save,
                            () -> {
                                Intent taskIntent = new Intent(DocPickerActivity.this, ProcessingTaskActivity.class);
                                taskIntent.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_UNLOCK_PDF);
                                taskIntent.putExtra(Constants.EXTRA_PDF_MODEL, pdfModel_listener);
                                taskIntent.putExtra(Constants.PDF_SET_PASSWORD, pass);
                                startActivity(taskIntent);
                                finish();
                            }
                    );
                }

            });
        }
    }
}
