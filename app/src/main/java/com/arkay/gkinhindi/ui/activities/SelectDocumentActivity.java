package com.arkay.gkinhindi.ui.activities;

import android.content.Intent;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.appcompat.widget.Toolbar;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.ActivityBase;
import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FilePickerAdapter;

import com.arkay.gkinhindi.database.DatabaseHelper;
import com.arkay.gkinhindi.AppExecutor.FavoriteRemovalExecutor;
import com.arkay.gkinhindi.clickListener.OnItemSelectListener;
import com.arkay.gkinhindi.clickListener.OnConfirmClickListener;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.ui.customviews.EmptyStateRecyclerView;
import com.arkay.gkinhindi.ui.dialog.FileProgressDialog;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.DialogManagerUtils;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Objects;

public class SelectDocumentActivity extends ActivityBase implements View.OnClickListener, OnItemSelectListener {
    public EmptyStateRecyclerView documentRecyclerView;
    public FilePickerAdapter filePickerAdapter;
    public Toolbar topToolbar;
    private LinearLayout shareButtonLayout;
    private LinearLayout moveButtonLayout;
    private LinearLayout deleteButtonLayout;
    private AppCompatImageView shareIconImageView;
    private AppCompatImageView moveIconImageView;
    private AppCompatImageView deleteIconImageView;
    private AppCompatTextView shareTextView;
    private AppCompatTextView moveTextView;
    public ArrayList<DocumentModel> documentList;
    public ConstraintLayout mainContainerLayout;
    private Menu optionsMenu;
    private int selectedFileType;

    private AppCompatButton btnAddFiles;
    private LinearLayout layoutBottomAction;
    private ProgressBar progressBar;

    private AppCompatTextView deleteTextView;
    private android.widget.ImageView ivBack;
    private android.widget.TextView tvToolbarName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setContentView(R.layout.act_select);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        initToolbar();
        readIntentData();
        initViews();

        updateActionButtonsState(false);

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

    private void initToolbar() {
        topToolbar = findViewById(R.id.toolbar);
        ivBack = findViewById(R.id.iv_back);
        tvToolbarName = findViewById(R.id.tv_name);

        ivBack.setOnClickListener(v -> finish());
        tvToolbarName.setText(getString(R.string.label_items_selected, String.valueOf(0)));

        setSupportActionBar(topToolbar);
        if (getSupportActionBar() != null) {
            Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setDisplayShowHomeEnabled(false);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            selectedFileType = getIntent().getIntExtra(Constants.EXTRA_FILE_TYPE,
                    Constants.FILE_TYPE_ALL);
        }

    }

    private void initViews() {
        mainContainerLayout = findViewById(R.id.main);
        layoutBottomAction = findViewById(R.id.layout_bottom_action);
        shareButtonLayout = findViewById(R.id.ll_share);
        shareButtonLayout.setOnClickListener(this);
        moveButtonLayout = findViewById(R.id.ll_remove);
        moveButtonLayout.setOnClickListener(this);
        deleteButtonLayout = findViewById(R.id.ll_delete);
        deleteButtonLayout.setOnClickListener(this);
        shareTextView = findViewById(R.id.tv_share);
        moveTextView = findViewById(R.id.tv_remove);
        deleteTextView = findViewById(R.id.tv_delete);
        shareIconImageView = findViewById(R.id.iv_share);
        moveIconImageView = findViewById(R.id.iv_remove);
        deleteIconImageView = findViewById(R.id.iv_delete);
        progressBar = findViewById(R.id.loadingView);

        btnAddFiles = findViewById(R.id.btn_add_files);
        if (btnAddFiles != null) {
            btnAddFiles.setOnClickListener(v -> Utils.chooseFileManager(SelectDocumentActivity.this, selectedFileType));
        }

        documentRecyclerView = findViewById(R.id.rcv_select_file_list);
        documentRecyclerView.setHasFixedSize(true);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        documentRecyclerView.setLayoutManager(layoutManager);
        documentRecyclerView.setEmptyView(findViewById(R.id.empty_layout));

        documentRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (btnAddFiles != null && btnAddFiles.getVisibility() == View.VISIBLE) {
                    if (dy > 12 && btnAddFiles.getTranslationY() == 0) {
                        btnAddFiles.animate().translationY(btnAddFiles.getHeight() + 40).setDuration(200).start();
                    } else if (dy < -12 && btnAddFiles.getTranslationY() != 0) {
                        btnAddFiles.animate().translationY(0).setDuration(200).start();
                    }
                }
            }
        });

        loadDocuments();
    }

    public void loadDocuments() {
        if (selectedFileType == Constants.FILE_TYPE_ALL) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_all_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_ALL);
        } else if (selectedFileType == Constants.FILE_TYPE_EXCEL) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_excel_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_excel_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_excel_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_EXCEL);
        } else if (selectedFileType == Constants.FILE_TYPE_PDF) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_pdf_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_pdf_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_pdf_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_PDF);
        } else if (selectedFileType == Constants.FILE_TYPE_PPT) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_ppt_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_ppt_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_ppt_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_PPT);
        } else if (selectedFileType == Constants.FILE_TYPE_WORD) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_word_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_word_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_word_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_WORD);
        } else if (selectedFileType == Constants.FILE_TYPE_TEXT) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_all_list_bg));
            moveButtonLayout.setVisibility(View.GONE);
            documentList = Utils.getUserDocuments(this, Constants.FILE_TYPE_TEXT);
        } else if (selectedFileType == Constants.FILE_TYPE_FAVORITE) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_all_list_bg));
            moveButtonLayout.setVisibility(View.VISIBLE);
            documentList = DatabaseHelper.getInstance(this).getStarredDocuments_DatabaseHelper();
            moveIconImageView.setImageResource(R.drawable.ic_un_bookmark);
            moveTextView.setText(getResources().getString(R.string.action_remove_favorite));
        } else if (selectedFileType == Constants.FILE_TYPE_RECENT) {
            mainContainerLayout.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            topToolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.app_all_list_bg));
            getWindow().setStatusBarColor(ContextCompat.getColor(getApplicationContext(), R.color.app_all_list_bg));
            moveButtonLayout.setVisibility(View.VISIBLE);
            documentList = DatabaseHelper.getInstance(this).getRecentDocuments_DatabaseHelper();
            moveIconImageView.setImageResource(R.drawable.ic_remove);
            moveTextView.setText(R.string.move_out);
        }

        boolean isRecentOrFavorite = (selectedFileType == Constants.FILE_TYPE_RECENT
                || selectedFileType == Constants.FILE_TYPE_FAVORITE);
        if (btnAddFiles != null) {
            btnAddFiles.setVisibility(isRecentOrFavorite ? View.GONE : View.VISIBLE);
            btnAddFiles.setTranslationY(0);
        }

        if (documentRecyclerView != null) {
            int bottomPadding = isRecentOrFavorite
                    ? (int) (16 * getResources().getDisplayMetrics().density)
                    : (int) (76 * getResources().getDisplayMetrics().density);
            documentRecyclerView.setPadding(
                    documentRecyclerView.getPaddingLeft(),
                    documentRecyclerView.getPaddingTop(),
                    documentRecyclerView.getPaddingRight(),
                    bottomPadding
            );
        }

        boolean hasData = documentList != null && !documentList.isEmpty();
        if (layoutBottomAction != null) {
            layoutBottomAction.setVisibility(hasData ? View.VISIBLE : View.GONE);
        }

        filePickerAdapter = new FilePickerAdapter(this, documentList, this);
        documentRecyclerView.setAdapter(filePickerAdapter);
        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }
        updateActionButtonsState(false);
        updateSelectAllIcon(R.drawable.ic_select_all_equal);
        if (tvToolbarName != null) {
            tvToolbarName.setText(getString(R.string.label_items_selected, String.valueOf(0)));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (filePickerAdapter == null || filePickerAdapter.getSelected_FilePicker().isEmpty()) {
            loadDocuments();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Constants.REQUEST_CODE_FILE_PICKER && resultCode == RESULT_OK && data != null) {
            new Thread(() -> {
                ArrayList<Uri> uris = new ArrayList<>();
                if (data.getClipData() != null) {
                    for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                        Uri uri = data.getClipData().getItemAt(i).getUri();
                        if (uri != null) uris.add(uri);
                    }
                } else if (data.getData() != null) {
                    uris.add(data.getData());
                }

                File firstOpenedFile = null;
                for (Uri uri : uris) {
                    File file = Utils.copyUriToLocalFile(SelectDocumentActivity.this, uri);
                    if (file != null && file.exists() && file.length() > 0) {
                        if (firstOpenedFile == null) {
                            firstOpenedFile = file;
                        }
                    }
                }

                if (firstOpenedFile != null) {
                    final File toOpen = firstOpenedFile;
                    runOnUiThread(() -> {
                        Utils.openFile(SelectDocumentActivity.this, toOpen);
                        loadDocuments();
                    });
                }
            }).start();
        }
    }

    @Override
    public void onClick(View v) {
        int idView = v.getId();
        if (idView == R.id.ll_share) {
            if (filePickerAdapter.getSelected_FilePicker().size() < 50) {
                try {
                    ArrayList<Uri> arrayList = new ArrayList<>();
                    for (int i = 0; i < filePickerAdapter.getSelected_FilePicker().size(); i++) {
                        arrayList.add(FileProvider.getUriForFile(this,
                                getApplicationContext().getPackageName() + ".provider",
                                new File(filePickerAdapter.getSelected_FilePicker().get(i).getFileUri_DocModel())));
                    }
                    Intent intent = new Intent();
                    intent.setAction(Intent.ACTION_SEND_MULTIPLE);
                    intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_via));
                    intent.setType("application/pdf");
                    String appUrl = com.arkay.gkinhindi.Constants.getAppStoreUrl(this);
                    String shareMessage = String.format(getString(R.string.custom_share_message), appUrl);
                    intent.putExtra(Intent.EXTRA_TEXT, shareMessage);
                    intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayList);
                    startActivity(intent);
                } catch (IllegalArgumentException e) {
                    e.printStackTrace();
                }

            } else {
                Toast.makeText(this, getString(R.string.toast_maximum_file_share), Toast.LENGTH_SHORT).show();
            }
        } else if (idView == R.id.ll_remove) {
            if (selectedFileType == Constants.FILE_TYPE_RECENT) {
                DialogManagerUtils.showConfirmationDialog(SelectDocumentActivity.this,
                        Constants.DIALOG_CONFIRM_REMOVE_RECENT, new OnConfirmClickListener() {
                            @Override
                            public void onConfirmClickListener() {
                                new RemoveRecent(SelectDocumentActivity.this).execute();
                            }
                        });
            } else if (selectedFileType == Constants.FILE_TYPE_FAVORITE) {
                DialogManagerUtils.showConfirmationDialog(SelectDocumentActivity.this,
                        Constants.DIALOG_CONFIRM_REMOVE_FAVORITE, new OnConfirmClickListener() {
                            @Override
                            public void onConfirmClickListener() {
                                FavoriteRemovalExecutor removeFavoriteExecutor = new FavoriteRemovalExecutor(
                                        SelectDocumentActivity.this);
                                removeFavoriteExecutor.executeTask_removeFav();
                            }
                        });
            }
        } else if (idView == R.id.ll_delete) {
            DialogManagerUtils.showConfirmationDialog(SelectDocumentActivity.this,
                    Constants.DIALOG_CONFIRM_DELETE, new OnConfirmClickListener() {
                        @Override
                        public void onConfirmClickListener() {
                            new DeleteMultiFile(SelectDocumentActivity.this).execute();
                        }
                    });
        }

    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        this.optionsMenu = menu;
        inflater.inflate(R.menu.menu_act_select, menu);

        MenuItem selectAllItem = menu.findItem(R.id.item_select_all);
        if (selectAllItem != null && selectAllItem.getActionView() != null) {
            selectAllItem.getActionView().setOnClickListener(v -> toggleSelectAll());
        }
        return true;
    }

    public void toggleSelectAll() {
        if (filePickerAdapter == null || documentList == null || documentList.isEmpty()) {
            return;
        }

        if (filePickerAdapter.isSelectedAll_FilePicker) {
            filePickerAdapter.setUnSelectedAll_FilePicker();
            updateSelectAllIcon(R.drawable.ic_select_all_equal);
            updateActionButtonsState(false);
        } else {
            filePickerAdapter.setSelectedAll_FilePicker();
            updateSelectAllIcon(R.drawable.ic_unselect_all_equal);
            updateActionButtonsState(true);
        }
        tvToolbarName.setText(getString(R.string.label_items_selected,
                String.valueOf(filePickerAdapter.getSelected_FilePicker().size())));
    }

    public void updateSelectAllIcon(int drawableRes) {
        if (optionsMenu != null) {
            MenuItem selectAllItem = optionsMenu.findItem(R.id.item_select_all);
            if (selectAllItem != null) {
                View actionView = selectAllItem.getActionView();
                if (actionView != null) {
                    android.widget.ImageView iv = actionView instanceof android.widget.ImageView
                            ? (android.widget.ImageView) actionView
                            : actionView.findViewById(R.id.item_multi_select);
                    if (iv != null) {
                        iv.setImageResource(drawableRes);
                        return;
                    }
                }
                selectAllItem.setIcon(ContextCompat.getDrawable(this, drawableRes));
            }
        }
    }

    public void updateActionButtonsState(boolean onOff) {
        shareButtonLayout.setClickable(onOff);
        shareButtonLayout.setFocusable(onOff);
        deleteButtonLayout.setClickable(onOff);
        deleteButtonLayout.setFocusable(onOff);
        moveButtonLayout.setClickable(onOff);
        moveButtonLayout.setFocusable(onOff);

        if (onOff) {
            shareIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.app_primary_text));
            moveIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.app_primary_text));
            deleteIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.app_primary_text));

            shareTextView.setTextColor(ContextCompat.getColor(this, R.color.app_primary_text));
            moveTextView.setTextColor(ContextCompat.getColor(this, R.color.app_primary_text));
            deleteTextView.setTextColor(ContextCompat.getColor(this, R.color.app_primary_text));

        } else {
            shareIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.color_disable_button));
            moveIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.color_disable_button));
            deleteIconImageView.setColorFilter(ContextCompat.getColor(this, R.color.color_disable_button));

            shareTextView.setTextColor(ContextCompat.getColor(this, R.color.color_disable_button));
            moveTextView.setTextColor(ContextCompat.getColor(this, R.color.color_disable_button));
            deleteTextView.setTextColor(ContextCompat.getColor(this, R.color.color_disable_button));
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
        } else if (item.getItemId() == R.id.item_select_all) {
            toggleSelectAll();
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onItemSelected() {
        updateActionButtonsState(!filePickerAdapter.getSelected_FilePicker().isEmpty());
        tvToolbarName.setText(getString(R.string.label_items_selected,
                String.valueOf(filePickerAdapter.getSelected_FilePicker().size())));
        if (filePickerAdapter.getSelected_FilePicker().size() == documentList.size()) {
            updateSelectAllIcon(R.drawable.ic_unselect_all_equal);
            filePickerAdapter.isSelectedAll_FilePicker = true;
        } else {
            updateSelectAllIcon(R.drawable.ic_select_all_equal);
            filePickerAdapter.isSelectedAll_FilePicker = false;
        }
    }

    public static class DeleteMultiFile extends AsyncTask<Void, Integer, Void> {
        WeakReference<SelectDocumentActivity> weakReference;
        FileProgressDialog dialog;
        int progress;

        public DeleteMultiFile(SelectDocumentActivity activity) {
            this.weakReference = new WeakReference<>(activity);

        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            progress = 0;
            dialog = new FileProgressDialog(weakReference.get());
            dialog.setTitleText(weakReference.get().getString(R.string.action_deleting));
            Window window5 = dialog.getWindow();
            assert window5 != null;
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window5.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.show();
        }

        @Override
        protected Void doInBackground(Void... voids) {
            ArrayList<DocumentModel> arrayList1 = weakReference.get().filePickerAdapter.getSelected_FilePicker();
            for (int i = 0; i < arrayList1.size(); i++) {
                DocumentModel pdfModel = arrayList1.get(i);
                File file = new File(pdfModel.getFileUri_DocModel());
                file.delete();
                MediaScannerConnection.scanFile(weakReference.get(), new String[] { pdfModel.getFileUri_DocModel() },
                        null, null);
                if (DatabaseHelper.getInstance(weakReference.get())
                        .isStared_DatabaseHelper(pdfModel.getFileUri_DocModel())) {
                    DatabaseHelper.getInstance(weakReference.get())
                            .removeStaredDocument_DatabaseHelper(pdfModel.getFileUri_DocModel());

                }
                if (DatabaseHelper.getInstance(weakReference.get())
                        .isRecent_DatabaseHelper(pdfModel.getFileUri_DocModel())) {
                    DatabaseHelper.getInstance(weakReference.get())
                            .removeRecentDocument_DatabaseHelper(pdfModel.getFileUri_DocModel());

                }
            }
            for (int i = 0; i < 100; i++) {
                SystemClock.sleep(10);
                publishProgress(i);
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void unused) {
            super.onPostExecute(unused);
            dialog.dismiss();

            if (weakReference.get().selectedFileType == Constants.FILE_TYPE_ALL) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_ALL);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_EXCEL) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_EXCEL);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_PDF) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_PDF);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_PPT) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_PPT);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_WORD) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_WORD);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_TEXT) {
                weakReference.get().documentList = Utils.getUserDocuments(weakReference.get(),
                        Constants.FILE_TYPE_TEXT);
            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_FAVORITE) {
                weakReference.get().documentList = DatabaseHelper.getInstance(weakReference.get())
                        .getStarredDocuments_DatabaseHelper();

            } else if (weakReference.get().selectedFileType == Constants.FILE_TYPE_RECENT) {
                weakReference.get().documentList = DatabaseHelper.getInstance(weakReference.get())
                        .getRecentDocuments_DatabaseHelper();
            }

            weakReference.get().filePickerAdapter = new FilePickerAdapter(weakReference.get(),
                    weakReference.get().documentList, weakReference.get());
            weakReference.get().documentRecyclerView.setAdapter(weakReference.get().filePickerAdapter);

            weakReference.get().updateActionButtonsState(
                    !weakReference.get().filePickerAdapter.getSelected_FilePicker().isEmpty());
            weakReference.get().tvToolbarName.setText(weakReference.get().getString(R.string.label_items_selected,
                    String.valueOf(weakReference.get().filePickerAdapter.getSelected_FilePicker().size())));
            weakReference.get().updateSelectAllIcon(R.drawable.ic_select_all_equal);

            boolean hasData = weakReference.get().documentList != null && !weakReference.get().documentList.isEmpty();
            if (weakReference.get().layoutBottomAction != null) {
                weakReference.get().layoutBottomAction.setVisibility(hasData ? View.VISIBLE : View.GONE);
            }

        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            super.onProgressUpdate(values);
            int number = values[0];
            dialog.updateProgress(number);
            dialog.setPercentText(number + "%");
        }
    }

    public static class RemoveRecent extends AsyncTask<Void, Integer, Void> {
        WeakReference<SelectDocumentActivity> weakReference;
        FileProgressDialog dialog;
        int progress;

        public RemoveRecent(SelectDocumentActivity activity) {
            this.weakReference = new WeakReference<>(activity);

        }

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            progress = 0;
            dialog = new FileProgressDialog(weakReference.get());
            dialog.setTitleText(weakReference.get().getString(R.string.action_removing));
            Window window6 = dialog.getWindow();
            assert window6 != null;
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            window6.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.show();
        }

        @Override
        protected Void doInBackground(Void... voids) {
            ArrayList<DocumentModel> arrayListRemove = weakReference.get().filePickerAdapter.getSelected_FilePicker();
            for (int i = 0; i < arrayListRemove.size(); i++) {
                DocumentModel pdfModel = arrayListRemove.get(i);
                if (DatabaseHelper.getInstance(weakReference.get())
                        .isRecent_DatabaseHelper(pdfModel.getFileUri_DocModel())) {
                    DatabaseHelper.getInstance(weakReference.get())
                            .removeRecentDocument_DatabaseHelper(pdfModel.getFileUri_DocModel());
                }
            }
            for (int i = 0; i < 100; i++) {
                SystemClock.sleep(10);
                publishProgress(i);
            }

            return null;
        }

        @Override
        protected void onPostExecute(Void unused) {
            super.onPostExecute(unused);
            dialog.dismiss();
            this.weakReference.get().documentList = DatabaseHelper.getInstance(weakReference.get())
                    .getRecentDocuments_DatabaseHelper();

            if (weakReference.get().documentList.isEmpty()) {
                weakReference.get().finish();
            } else {
                weakReference.get().filePickerAdapter = new FilePickerAdapter(weakReference.get(),
                        weakReference.get().documentList, weakReference.get());
                weakReference.get().documentRecyclerView.setAdapter(weakReference.get().filePickerAdapter);
                weakReference.get().updateActionButtonsState(
                        !weakReference.get().filePickerAdapter.getSelected_FilePicker().isEmpty());
                weakReference.get().tvToolbarName.setText(weakReference.get().getString(R.string.label_items_selected,
                        String.valueOf(weakReference.get().filePickerAdapter.getSelected_FilePicker().size())));
                weakReference.get().updateSelectAllIcon(R.drawable.ic_select_all_equal);
            }
        }

        @Override
        protected void onProgressUpdate(Integer... values) {
            super.onProgressUpdate(values);
            int number = values[0];
            dialog.updateProgress(number);
            dialog.setPercentText(number + "%");
        }
    }

}