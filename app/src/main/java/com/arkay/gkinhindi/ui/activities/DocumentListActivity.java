package com.arkay.gkinhindi.ui.activities;

import static com.arkay.gkinhindi.Constants.EXTRA_FILE_TYPE;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.Toolbar;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.airbnb.lottie.LottieAnimationView;
import com.arkay.gkinhindi.ActivityBase;
import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FileListAdapter;

import com.arkay.gkinhindi.clickListener.DocClickListener;
import com.arkay.gkinhindi.clickListener.SortingListener;
import com.arkay.gkinhindi.database.DocumentTracker;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.ui.customviews.EmptyStateRecyclerView;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class DocumentListActivity extends ActivityBase implements DocClickListener, SortingListener {
    private Toolbar topToolbar;
    private ConstraintLayout mainContainerLayout;
    private EmptyStateRecyclerView documentRecyclerView;
    private LottieAnimationView loadingAnimationView;
    private FileListAdapter documentListAdapter;
    private ArrayList<DocumentModel> documentList;
    private android.widget.ImageView ivBack;
    private android.widget.TextView tvToolbarName;
    private AppCompatButton btnAddFiles;
    private String selectedFileType;
    private int fileType;
    private final Executor executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setContentView(R.layout.act_list_file);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.cl_main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        if (getIntent() != null) {
            fileType = getIntent().getIntExtra(EXTRA_FILE_TYPE, Constants.FILE_TYPE_ALL);
        }
        initializeViews();

        setUpToolbar();
        loadDocuments(selectedFileType);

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
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedFileType != null) {
            loadDocuments(selectedFileType);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Constants.REQUEST_CODE_FILE_PICKER && resultCode == RESULT_OK && data != null) {
            executor.execute(() -> {
                ArrayList<Uri> uris = new ArrayList<>();
                if (data.getClipData() != null) {
                    for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                        Uri uri = data.getClipData().getItemAt(i).getUri();
                        if (uri != null) uris.add(uri);
                    }
                } else if (data.getData() != null) {
                    uris.add(data.getData());
                }

                boolean hasAddedFile = false;
                for (Uri uri : uris) {
                    File file = Utils.copyUriToLocalFile(DocumentListActivity.this, uri);
                    if (file != null && file.exists() && file.length() > 0) {
                        DocumentTracker.getInstance(DocumentListActivity.this)
                                .recordDocument(file, DocumentTracker.SOURCE_PROCESSED);
                        hasAddedFile = true;
                    }
                }

                if (hasAddedFile) {
                    runOnUiThread(() -> {
                        if (selectedFileType != null) {
                            loadDocuments(selectedFileType);
                        }
                    });
                }
            });
        }
    }

    private void loadDocuments(String fileType) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                documentList = Utils.getUserDocuments(DocumentListActivity.this, fileType);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        documentListAdapter = new FileListAdapter(DocumentListActivity.this, documentList,
                                DocumentListActivity.this);
                        documentRecyclerView.setAdapter(documentListAdapter);
                        boolean hasData = documentList != null && !documentList.isEmpty();
                        documentRecyclerView.setVisibility(hasData ? View.VISIBLE : View.GONE);
                        View emptyLayout = findViewById(R.id.empty_layout);
                        if (emptyLayout != null) {
                            emptyLayout.setVisibility(hasData ? View.GONE : View.VISIBLE);
                        }
                        loadingAnimationView.setVisibility(View.GONE);
                    }
                });
            }
        });
    }

    private void setUpToolbar() {
        setSupportActionBar(topToolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);
        getSupportActionBar().setDisplayShowHomeEnabled(false);
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        applyToolbarTheme(fileType);
    }

    private void initializeViews() {
        mainContainerLayout = findViewById(R.id.cl_main);
        documentRecyclerView = findViewById(R.id.recycler);
        loadingAnimationView = findViewById(R.id.loadingView);
        topToolbar = findViewById(R.id.toolbar_list_file);
        ivBack = findViewById(R.id.iv_back);
        tvToolbarName = findViewById(R.id.tv_name);

        ivBack.setOnClickListener(v -> finish());

        btnAddFiles = findViewById(R.id.btn_add_files);
        if (btnAddFiles != null) {
            boolean isRecentOrFavorite = (fileType == Constants.FILE_TYPE_RECENT || fileType == Constants.FILE_TYPE_FAVORITE);
            if (isRecentOrFavorite) {
                btnAddFiles.setVisibility(View.GONE);
            } else {
                btnAddFiles.setVisibility(View.VISIBLE);
                btnAddFiles.setOnClickListener(v -> Utils.chooseFileManager(DocumentListActivity.this, fileType));
            }
        }

        documentRecyclerView.setHasFixedSize(true);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        documentRecyclerView.setLayoutManager(layoutManager);
        documentRecyclerView.setEmptyView(findViewById(R.id.empty_layout));
        documentList = new ArrayList<>();
    }

    private void applyToolbarTheme(int fileType) {
        int colorCode = R.color.app_all_list_bg;
        int title = R.string.tittle_toolbar_all;
        selectedFileType = Constants.QUERY_ALL_DOCUMENT_FILES;
        if (fileType == Constants.FILE_TYPE_EXCEL) {
            colorCode = R.color.app_excel_list_bg;
            title = R.string.title_toolbar_excel;
            selectedFileType = Constants.QUERY_EXCEL_FILES;
        } else if (fileType == Constants.FILE_TYPE_PDF) {
            colorCode = R.color.app_pdf_list_bg;
            selectedFileType = Constants.QUERY_PDF_FILES;
            title = R.string.tittle_toolbar_pdf;
        } else if (fileType == Constants.FILE_TYPE_PPT) {
            colorCode = R.color.app_ppt_list_bg;
            title = R.string.title_toolbar_powerpoint;
            selectedFileType = Constants.QUERY_PPT_FILES;
        } else if (fileType == Constants.FILE_TYPE_WORD) {
            colorCode = R.color.app_word_list_bg;
            title = R.string.tittle_toolbar_word;
            selectedFileType = Constants.QUERY_WORD_FILES;
        } else if (fileType == Constants.FILE_TYPE_TEXT) {
            colorCode = R.color.app_txt_list_bg;
            title = R.string.tittle_toolbar_txt;
            selectedFileType = Constants.QUERY_TEXT_FILES;
        }

        topToolbar.setBackgroundColor(ContextCompat.getColor(this, colorCode));
        getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), colorCode));
        mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, colorCode));
        tvToolbarName.setText(getResources().getString(title));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.activity_file_list_menu, menu);

        // Wire click listeners for custom action layouts (they bypass
        // onOptionsItemSelected)
        View searchView = menu.findItem(R.id.item_search).getActionView();
        if (searchView != null)
            searchView.setOnClickListener(v -> {
                Intent intent = new Intent(DocumentListActivity.this, SearchDocumentActivity.class);
                intent.putExtra(Constants.EXTRA_FILE_TYPE, fileType);
                startActivity(intent);
                finish();
            });

        View multiSelectView = menu.findItem(R.id.item_multi_select).getActionView();
        if (multiSelectView != null)
            multiSelectView.setOnClickListener(v -> {
                Intent intent = new Intent(DocumentListActivity.this, SelectDocumentActivity.class);
                intent.putExtra(Constants.EXTRA_FILE_TYPE, fileType);
                startActivity(intent);
                finish();
            });

        View sortView = menu.findItem(R.id.item_sort).getActionView();
        if (sortView != null)
            sortView.setOnClickListener(v -> {
                if (documentListAdapter != null && documentListAdapter.getItemCount() == 0) {
                    Toast.makeText(DocumentListActivity.this, R.string.no_files_yet, Toast.LENGTH_SHORT).show();
                } else {
                    Utils.showSortDialog(DocumentListActivity.this, DocumentListActivity.this);
                }
            });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int idView = item.getItemId();

        if (idView == android.R.id.home) {
            finish();
        } else if (idView == R.id.item_search) {
            Intent intent = new Intent(DocumentListActivity.this, SearchDocumentActivity.class);
            intent.putExtra(Constants.EXTRA_FILE_TYPE, fileType);
            startActivity(intent);
            finish();

        } else if (idView == R.id.item_sort) {
            if (documentListAdapter.getItemCount() == 0) {
                Toast.makeText(DocumentListActivity.this, R.string.no_files_yet, Toast.LENGTH_SHORT).show();
            } else {
                Utils.showSortDialog(DocumentListActivity.this, this);
            }
        } else if (idView == R.id.item_multi_select) {

            Intent intent = new Intent(DocumentListActivity.this, SelectDocumentActivity.class);
            intent.putExtra(Constants.EXTRA_FILE_TYPE, fileType);
            startActivity(intent);
            finish();
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onDocClick(DocumentModel document) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (document == null || document.getFileUri_DocModel() == null || document.getFileUri_DocModel().trim().isEmpty()) {
            Toast.makeText(this, "Document not found or path is invalid.", Toast.LENGTH_SHORT).show();
            return;
        }
        Utils.openFile(this, document);
    }

    @Override
    public void onSortingByDateNewest() {
        documentList.sort(DocumentModel.sortDateDescendingComparator_DocModel);
        documentListAdapter.setData(documentList);
    }

    @Override
    public void onSortingDateOldest() {
        documentList.sort(DocumentModel.sortDateAscendingComparator_DocModel);
        documentListAdapter.setData(documentList);
    }

    @Override
    public void onSortingZtoA() {
        documentList.sort(DocumentModel.sortNameZAComparator_DocModel);
        documentListAdapter.setData(documentList);
    }

    @Override
    public void onSortingAtoZ() {
        documentList.sort(DocumentModel.sortNameAZComparator_DocModel);
        documentListAdapter.setData(documentList);
    }

    @Override
    public void onSortingFileSizeDown() {
        documentList.sort(DocumentModel.sortFileSizeDescendingComparator_DocModel);
        documentListAdapter.setData(documentList);
    }

    @Override
    public void onSortingFileSizeUp() {
        documentList.sort(DocumentModel.sortFileSizeAscendingComparator_DocModel);
        documentListAdapter.setData(documentList);
    }
}