package com.arkay.gkinhindi.ui.fragments;

import static android.app.Activity.RESULT_OK;
import static com.arkay.gkinhindi.Constants.REQUEST_CODE_MANAGE_ALL_FILES;
import static com.arkay.gkinhindi.Constants.REQUEST_CODE_STORAGE_PERMISSION;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.clickListener.DocClickListener;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.ui.activities.MainActivity;
import com.arkay.gkinhindi.ui.activities.SelectDocumentActivity;
import com.arkay.gkinhindi.ui.customviews.DocumentTypeItemView;
import com.arkay.gkinhindi.ui.customviews.smartrefresh.api.SmartRefreshLayout;
import com.arkay.gkinhindi.ui.customviews.smartrefresh.header.ClassicRefreshHeaderView;
import com.arkay.gkinhindi.ui.customviews.smartrefresh.listener.RefreshListener;
import com.arkay.gkinhindi.adapter_reader.RecentFilesAdapter;
import com.arkay.gkinhindi.adapter_reader.FavoriteCardItemsAdapter;
import com.arkay.gkinhindi.photopick.Matisse;
import com.arkay.gkinhindi.photopick.MimeType;
import com.arkay.gkinhindi.photoPickReader.engineReader.GlideEngineManager;
import com.arkay.gkinhindi.ui.activities.MergeSelectFileActivity;
import com.arkay.gkinhindi.MyApplication;
import com.docpro.scanner.selector.DocPickerActivity;
import android.content.pm.ActivityInfo;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.viewmodel.DataSingletonRecent;
import com.arkay.gkinhindi.viewmodel.DataSingletonFavorite;
import com.arkay.gkinhindi.utils.Utils;
import com.docpro.scanner.result.ResultViewerActivity;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class FragmentFiles extends Fragment implements View.OnClickListener {

    // Context
    private MainActivity activityContext;

    private LinearLayout permissionContainer;
    private DocumentTypeItemView allButton;
    private DocumentTypeItemView pdfButton;
    private DocumentTypeItemView wordButton;
    private DocumentTypeItemView excelButton;
    private DocumentTypeItemView pptButton;
    private DocumentTypeItemView txtButton;
    
    private RecyclerView recentRecyclerView;
    private RecyclerView favoriteRecyclerView;
    private RecentFilesAdapter recentFilesAdapter;
    private FavoriteCardItemsAdapter favoriteCardAdapter;
    
    ArrayList<DocumentModel> excelFile;
    ArrayList<DocumentModel> pdfFile;
    ArrayList<DocumentModel> wordFile;
    ArrayList<DocumentModel> pptFile;
    private final Executor executor = Executors.newSingleThreadExecutor();

    public FragmentFiles() {

    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.frag_files, container, false);

        initViews(view);
        initAction(view);
        checkPermission();
        getData();

        return view;

    }

    private void initAction(View view) {
        View tvGoToSet = view.findViewById(R.id.tv_go_to_set);
        if (tvGoToSet != null) tvGoToSet.setOnClickListener(this);
        if (allButton != null) allButton.setOnClickListener(this);
        if (pdfButton != null) pdfButton.setOnClickListener(this);
        if (wordButton != null) wordButton.setOnClickListener(this);
        if (excelButton != null) excelButton.setOnClickListener(this);
        if (pptButton != null) pptButton.setOnClickListener(this);
        if (txtButton != null) txtButton.setOnClickListener(this);
        View cvSearchBar = view.findViewById(R.id.cv_search_bar);
        if (cvSearchBar != null) cvSearchBar.setOnClickListener(this);
        
        View btnRecentViewAll = view.findViewById(R.id.btn_recent_view_all);
        if (btnRecentViewAll != null) btnRecentViewAll.setOnClickListener(this);
        View btnFavoriteViewAll = view.findViewById(R.id.btn_favorite_view_all);
        if (btnFavoriteViewAll != null) btnFavoriteViewAll.setOnClickListener(this);

        View cardHomeMerge = view.findViewById(R.id.card_home_merge);
        if (cardHomeMerge != null) cardHomeMerge.setOnClickListener(this);
        View cardMergePdf = view.findViewById(R.id.card_merge_pdf);
        if (cardMergePdf != null) cardMergePdf.setOnClickListener(this);

        View cardHomeCompress = view.findViewById(R.id.card_home_compress);
        if (cardHomeCompress != null) cardHomeCompress.setOnClickListener(this);
        View cardCompressPdf = view.findViewById(R.id.card_compress_pdf);
        if (cardCompressPdf != null) cardCompressPdf.setOnClickListener(this);

        View cardSplitPdf = view.findViewById(R.id.card_split_pdf);
        if (cardSplitPdf != null) cardSplitPdf.setOnClickListener(this);

        View cardViewPdf = view.findViewById(R.id.card_view_pdf);
        if (cardViewPdf != null) cardViewPdf.setOnClickListener(this);

        View cardPrintPdf = view.findViewById(R.id.card_print_pdf);
        if (cardPrintPdf != null) cardPrintPdf.setOnClickListener(this);

        View cardHomeLock = view.findViewById(R.id.card_home_lock);
        if (cardHomeLock != null) cardHomeLock.setOnClickListener(this);
        View cardLockPdf = view.findViewById(R.id.card_lock_pdf);
        if (cardLockPdf != null) cardLockPdf.setOnClickListener(this);

        View cardUnlockPdf = view.findViewById(R.id.card_unlock_pdf);
        if (cardUnlockPdf != null) cardUnlockPdf.setOnClickListener(this);

        View cardHomeImgToPdf = view.findViewById(R.id.card_home_img_to_pdf);
        if (cardHomeImgToPdf != null) cardHomeImgToPdf.setOnClickListener(this);
        View cardImageToPdf = view.findViewById(R.id.card_image_to_pdf);
        if (cardImageToPdf != null) cardImageToPdf.setOnClickListener(this);

        View cardSaveAsImage = view.findViewById(R.id.card_save_as_image);
        if (cardSaveAsImage != null) cardSaveAsImage.setOnClickListener(this);
    }

    private void getData() {
        Intent intentData = activityContext.getIntent();
        if (intentData != null) {
            String st = intentData.getStringExtra(Constants.EXTRA_DATA_FROM_OUTSIDE);
            if (st != null) {
                Uri uri = Uri.parse(st);

                try {
                    if (uri.getScheme() != null) {
                        new SendIncomingDataTask(activityContext, uri)
                                .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
                    } else {
                        if (uri.getPath() != null) {
                            File file = new File(uri.getPath());
                            Utils.openFile(activityContext, file);
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } catch (Throwable throwable) {
                    throwable.addSuppressed(throwable);
                }

            }
        }
    }

    private void initViews(View view) {
        permissionContainer = view.findViewById(R.id.llPermission_container);
        
        recentRecyclerView = view.findViewById(R.id.recyclerRecentHome);
        if (recentRecyclerView != null) {
            recentRecyclerView.setLayoutManager(new LinearLayoutManager(activityContext) {
                @Override
                public boolean canScrollVertically() {
                    return false;
                }
            });
            recentRecyclerView.setHasFixedSize(true);
            recentFilesAdapter = new RecentFilesAdapter(activityContext, new DocClickListener() {
                @Override
                public void onDocClick(DocumentModel document) {
                    AdsUtils.showInterstitialAdFunction(
                            activityContext,
                            BuildConfig.interstitial_function_2ID,
                            BuildConfig.interstitial_function,
                            Constants.interstitial_function_2ID,
                            Constants.interstitial_function,
                            () -> Utils.openFile(activityContext, document)
                    );
                }
            }, true);
            recentRecyclerView.setAdapter(recentFilesAdapter);
        }

        favoriteRecyclerView = view.findViewById(R.id.recyclerFavoriteHome);
        if (favoriteRecyclerView != null) {
            favoriteRecyclerView.setLayoutManager(new LinearLayoutManager(activityContext, LinearLayoutManager.HORIZONTAL, false) {
                @Override
                public boolean canScrollHorizontally() {
                    return true;
                }
                @Override
                public boolean canScrollVertically() {
                    return false;
                }
            });
            favoriteRecyclerView.setHasFixedSize(false);
            favoriteCardAdapter = new FavoriteCardItemsAdapter(activityContext, new DocClickListener() {
                @Override
                public void onDocClick(DocumentModel document) {
                    AdsUtils.showInterstitialAdFunction(
                            activityContext,
                            BuildConfig.interstitial_function_2ID,
                            BuildConfig.interstitial_function,
                            Constants.interstitial_function_2ID,
                            Constants.interstitial_function,
                            () -> Utils.openFile(activityContext, document)
                    );
                }
            });
            favoriteRecyclerView.setAdapter(favoriteCardAdapter);
        }

        DataSingletonRecent.getInstance().getRecentDocumentsLiveData().observe(getViewLifecycleOwner(),
                documents -> {
                    if (recentFilesAdapter != null) {
                        recentFilesAdapter.refreshData();
                    }
                    View recentCard = view.findViewById(R.id.card_recent_container);
                    View recentEmpty = view.findViewById(R.id.recent_empty_layout);
                    if (documents == null || documents.isEmpty()) {
                        if (recentCard != null) recentCard.setVisibility(View.GONE);
                        if (recentEmpty != null) recentEmpty.setVisibility(View.VISIBLE);
                    } else {
                        if (recentCard != null) recentCard.setVisibility(View.VISIBLE);
                        if (recentEmpty != null) recentEmpty.setVisibility(View.GONE);
                    }
                    countFiles();
                });

        DataSingletonFavorite.getInstance().getFavoriteDocumentsLiveData().observe(getViewLifecycleOwner(),
                documents -> {
                    if (favoriteCardAdapter != null) {
                        favoriteCardAdapter.refreshData();
                    }
                    View favoriteEmpty = view.findViewById(R.id.favorite_empty_layout);
                    if (documents == null || documents.isEmpty()) {
                        if (favoriteRecyclerView != null) favoriteRecyclerView.setVisibility(View.GONE);
                        if (favoriteEmpty != null) favoriteEmpty.setVisibility(View.VISIBLE);
                    } else {
                        if (favoriteRecyclerView != null) favoriteRecyclerView.setVisibility(View.VISIBLE);
                        if (favoriteEmpty != null) favoriteEmpty.setVisibility(View.GONE);
                    }
                });

        allButton = view.findViewById(R.id.btnAll);
        pdfButton = view.findViewById(R.id.btnPdf);
        wordButton = view.findViewById(R.id.btnWord);
        excelButton = view.findViewById(R.id.btnExcel);
        pptButton = view.findViewById(R.id.btnPpt);
        txtButton = view.findViewById(R.id.btnTxt);
        
        SmartRefreshLayout refreshLayout = view.findViewById(R.id.smartRefreshLayout);
        if (refreshLayout != null) {
            refreshLayout.setHeaderRefresh(new ClassicRefreshHeaderView(activityContext));
            refreshLayout.setRefreshListener(new RefreshListener() {
                @Override
                public void refresh(@NonNull SmartRefreshLayout refreshLayout) {
                    countFiles();
                    refreshLayout.completeRefresh(800);
                }
            });
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_MANAGE_ALL_FILES) {
            if (Utils.checkPermission(activityContext)) {
                Utils.dismissPermissionDialog();
                if (permissionContainer != null) {
                    permissionContainer.setVisibility(View.GONE);
                }
                countFiles();
            } else {
                if (permissionContainer != null) {
                    permissionContainer.setVisibility(View.VISIBLE);
                }
            }
        }
        if (requestCode == Constants.REQUEST_CODE_FILE_PICKER) {
            if (resultCode == RESULT_OK && data != null) {
                Uri selectedUri = data.getData();
                new SendIncomingDataTask(activityContext, selectedUri)
                        .executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);

            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_STORAGE_PERMISSION) {
            if (Utils.checkPermission(activityContext)) {
                Utils.dismissPermissionDialog();
                if (permissionContainer != null) {
                    permissionContainer.setVisibility(View.GONE);
                }
                countFiles();
            } else {
                if (permissionContainer != null) {
                    permissionContainer.setVisibility(View.VISIBLE);
                }
            }
        }
    }

    private void countFiles() {
        executor.execute(() -> {
            excelFile = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_EXCEL);
            pdfFile = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_PDF);
            wordFile = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_WORD);
            pptFile = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_PPT);
            ArrayList<DocumentModel> txtFile = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_TEXT);
            
            int excelCount = (excelFile != null) ? excelFile.size() : 0;
            int pdfCount = (pdfFile != null) ? pdfFile.size() : 0;
            int wordCount = (wordFile != null) ? wordFile.size() : 0;
            int pptCount = (pptFile != null) ? pptFile.size() : 0;
            int txtCount = (txtFile != null) ? txtFile.size() : 0;
            int allCount = excelCount + pdfCount + wordCount + pptCount + txtCount;
            
            if (activityContext != null) {
                activityContext.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isAdded() && getContext() != null) {
                            allButton.setTvCount(String.valueOf(allCount));
                            pdfButton.setTvCount(String.valueOf(pdfCount));
                            excelButton.setTvCount(String.valueOf(excelCount));
                            wordButton.setTvCount(String.valueOf(wordCount));
                            pptButton.setTvCount(String.valueOf(pptCount));
                            txtButton.setTvCount(String.valueOf(txtCount));
                        }
                    }
                });
            }
        });
    }

    public FragmentFiles(MainActivity activityContext) {
        this.activityContext = activityContext;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Activity) {
            this.activityContext = (MainActivity) context;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (Utils.checkPermission(activityContext)) {
            Utils.dismissPermissionDialog();
            if (permissionContainer != null) {
                permissionContainer.setVisibility(View.GONE);
            }
        } else {
            if (permissionContainer != null) {
                permissionContainer.setVisibility(View.VISIBLE);
            }
        }
        countFiles();
        if (recentFilesAdapter != null) {
            recentFilesAdapter.refreshData();
        }
        if (favoriteCardAdapter != null) {
            favoriteCardAdapter.refreshData();
        }
    }

    private void openFileList(int allFileType) {
        if (!Utils.checkPermission(activityContext)) {
            Utils.showPermissionDialog(activityContext);
            return;
        }
        AdsUtils.showInterstitialAdFunction(
                activityContext,
                BuildConfig.interstitial_function_2ID,
                BuildConfig.interstitial_function,
                Constants.interstitial_function_2ID,
                Constants.interstitial_function,
                () -> Utils.openListFileActivity(activityContext, allFileType)
        );
    }

    private void checkPermission() {
        if (Utils.checkPermission(activityContext)) {
            if (permissionContainer != null) {
                permissionContainer.setVisibility(View.GONE);
            }
            countFiles();
        } else {
            Utils.showPermissionDialog(activityContext);
            if (permissionContainer != null) {
                permissionContainer.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    public void onClick(View v) {
        int idView = v.getId();
        if (idView == R.id.tv_go_to_set) {
            Utils.askPermission(activityContext);
        } else if (idView == R.id.btn_recent_view_all) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            AdsUtils.showInterstitialAdFunction(
                    activityContext,
                    BuildConfig.interstitial_function_2ID,
                    BuildConfig.interstitial_function,
                    Constants.interstitial_function_2ID,
                    Constants.interstitial_function,
                    () -> {
                        Intent intentRecent = new Intent(activityContext, SelectDocumentActivity.class);
                        intentRecent.putExtra(Constants.EXTRA_FILE_TYPE, Constants.FILE_TYPE_RECENT);
                        startActivity(intentRecent);
                    }
            );
        } else if (idView == R.id.btn_favorite_view_all) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            AdsUtils.showInterstitialAdFunction(
                    activityContext,
                    BuildConfig.interstitial_function_2ID,
                    BuildConfig.interstitial_function,
                    Constants.interstitial_function_2ID,
                    Constants.interstitial_function,
                    () -> {
                        Intent intentFavorite = new Intent(activityContext, SelectDocumentActivity.class);
                        intentFavorite.putExtra(Constants.EXTRA_FILE_TYPE, Constants.FILE_TYPE_FAVORITE);
                        startActivity(intentFavorite);
                    }
            );
        } else if (idView == R.id.btnAll) {
            openFileList(Constants.FILE_TYPE_ALL);
        } else if (idView == R.id.btnPdf) {
            openFileList(Constants.FILE_TYPE_PDF);
        } else if (idView == R.id.btnExcel) {
            openFileList(Constants.FILE_TYPE_EXCEL);
        } else if (idView == R.id.btnWord) {
            openFileList(Constants.FILE_TYPE_WORD);
        } else if (idView == R.id.btnPpt) {
            openFileList(Constants.FILE_TYPE_PPT);
        } else if (idView == R.id.btnTxt) {
            openFileList(Constants.FILE_TYPE_TEXT);
        } else if (idView == R.id.cv_search_bar) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentSearch = new Intent(activityContext,
                    com.arkay.gkinhindi.ui.activities.SearchDocumentActivity.class);
            startActivity(intentSearch);
        } else if (idView == R.id.card_home_merge || idView == R.id.card_merge_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            startActivity(new Intent(activityContext, MergeSelectFileActivity.class));
            MyApplication.getInstance().clearArrayListMerge();
        } else if (idView == R.id.card_home_img_to_pdf || idView == R.id.card_image_to_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Matisse.from(activityContext)
                    .choose(MimeType.ofImage(), false)
                    .countable(true)
                    .maxSelectable(9)
                    .showSingleMediaType(true)
                    .gridExpectedSize(getResources().getDimensionPixelSize(R.dimen.grid_expected_size))
                    .restrictOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .thumbnailScale(0.85f)
                    .imageEngine(new GlideEngineManager())
                    .showPreview(false)
                    .forResult(11);
        } else if (idView == R.id.card_home_compress || idView == R.id.card_compress_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentCompress = new Intent(activityContext, DocPickerActivity.class);
            intentCompress.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_COMPRESS);
            startActivity(intentCompress);
        } else if (idView == R.id.card_split_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentSplit = new Intent(activityContext, DocPickerActivity.class);
            intentSplit.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_SPLIT);
            startActivity(intentSplit);
            MyApplication.getInstance().clearArrayListSplit();
        } else if (idView == R.id.card_view_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            startActivity(new Intent(activityContext, ResultViewerActivity.class));
        } else if (idView == R.id.card_print_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentPrint = new Intent(activityContext, DocPickerActivity.class);
            intentPrint.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_PRINT);
            startActivity(intentPrint);
        } else if (idView == R.id.card_home_lock || idView == R.id.card_lock_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentLock = new Intent(activityContext, DocPickerActivity.class);
            intentLock.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_LOCK_PDF);
            startActivity(intentLock);
        } else if (idView == R.id.card_unlock_pdf) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentUnlock = new Intent(activityContext, DocPickerActivity.class);
            intentUnlock.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_UNLOCK_PDF);
            startActivity(intentUnlock);
        } else if (idView == R.id.card_save_as_image) {
            if (!Utils.checkPermission(activityContext)) {
                Utils.showPermissionDialog(activityContext);
                return;
            }
            Intent intentSaveAsImage = new Intent(activityContext, DocPickerActivity.class);
            intentSaveAsImage.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_PDF_TO_PHOTO);
            startActivity(intentSaveAsImage);
        }
    }

    public static class SendIncomingDataTask extends AsyncTask<Void, Void, Void> {
        WeakReference<MainActivity> weakReference;
        Intent intent;
        Uri intentData;

        public SendIncomingDataTask(MainActivity activity, Uri uri) {
            this.weakReference = new WeakReference<>(activity);
            this.intentData = uri;
        }

        @Override
        protected Void doInBackground(Void... voids) {
            MainActivity activity = weakReference != null ? weakReference.get() : null;
            if (activity != null && intentData != null) {
                File file = Utils.copyUriToLocalFile(activity, intentData);
                if (file != null && file.exists() && file.length() > 0) {
                    activity.runOnUiThread(() -> Utils.openFile(activity, file));
                }
            }
            return null;
        }

        @Override
        protected void onPostExecute(Void unused) {
            super.onPostExecute(unused);
        }
    }

}
