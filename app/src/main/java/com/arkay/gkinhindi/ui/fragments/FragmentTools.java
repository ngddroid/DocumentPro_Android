package com.arkay.gkinhindi.ui.fragments;

import com.docpro.scanner.result.ResultViewerActivity;
import com.docpro.scanner.selector.DocPickerActivity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.MyApplication;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FavoriteCardItemsAdapter;
import com.arkay.gkinhindi.adapter_reader.RecentFilesAdapter;
import com.arkay.gkinhindi.clickListener.DocClickListener;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.model_reader.ToolsModel;
import com.arkay.gkinhindi.photopick.Matisse;
import com.arkay.gkinhindi.photopick.MimeType;
import com.arkay.gkinhindi.photoPickReader.engineReader.GlideEngineManager;
import com.arkay.gkinhindi.ui.activities.MergeSelectFileActivity;
import com.arkay.gkinhindi.ui.activities.SelectDocumentActivity;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.Utils;
import com.arkay.gkinhindi.viewmodel.DataSingletonFavorite;
import com.arkay.gkinhindi.viewmodel.DataSingletonRecent;

public class FragmentTools extends Fragment {

    ToolsModel selectedTool;
    private Activity activityContext;
    private RecyclerView recentRecyclerView;
    private RecyclerView favoriteRecyclerView;
    private RecentFilesAdapter recentFilesAdapter;
    private FavoriteCardItemsAdapter favoriteCardAdapter;
    private View recentCard;
    private View recentEmpty;

    // Filter Chips
    private TextView chipRecentAll;
    private TextView chipRecentPdf;
    private TextView chipRecentWord;
    private TextView chipRecentExcel;
    private TextView chipRecentPpt;
    private TextView chipRecentTxt;
    private int selectedRecentType = Constants.FILE_TYPE_ALL;
    private String recentSearchQuery = "";

    public FragmentTools() {
    }

    public FragmentTools(Activity mActivity) {
        this.activityContext = mActivity;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.frag_tools, container, false);
        initViews(view);

        return view;
    }

    private void initViews(View view) {
        View ivBack = view.findViewById(R.id.iv_back);
        if (ivBack != null) {
            ivBack.setOnClickListener(v -> {
                Activity activity = getActivityContext();
                if (activity != null) {
                    activity.onBackPressed();
                }
            });
        }

        View recentViewAll = view.findViewById(R.id.btn_recent_tools_view_all);
        if (recentViewAll != null) {
            recentViewAll.setOnClickListener(v -> {
                Activity activity = getActivityContext();
                if (activity == null || activity.isFinishing()) return;
                if (!Utils.checkPermission(activity)) {
                    Utils.showPermissionDialog(activity);
                    return;
                }
                AdsUtils.showInterstitialAdFunction(
                        activity,
                        BuildConfig.interstitial_function_2ID,
                        BuildConfig.interstitial_function,
                        Constants.interstitial_function_2ID,
                        Constants.interstitial_function,
                        () -> {
                            Intent intentRecent = new Intent(activity, SelectDocumentActivity.class);
                            intentRecent.putExtra(Constants.EXTRA_FILE_TYPE, Constants.FILE_TYPE_RECENT);
                            startActivity(intentRecent);
                        }
                );
            });
        }

        View favoriteViewAll = view.findViewById(R.id.btn_favorite_tools_view_all);
        if (favoriteViewAll != null) {
            favoriteViewAll.setOnClickListener(v -> {
                Activity activity = getActivityContext();
                if (activity == null || activity.isFinishing()) return;
                if (!Utils.checkPermission(activity)) {
                    Utils.showPermissionDialog(activity);
                    return;
                }
                AdsUtils.showInterstitialAdFunction(
                        activity,
                        BuildConfig.interstitial_function_2ID,
                        BuildConfig.interstitial_function,
                        Constants.interstitial_function_2ID,
                        Constants.interstitial_function,
                        () -> {
                            Intent intentFavorite = new Intent(activity, SelectDocumentActivity.class);
                            intentFavorite.putExtra(Constants.EXTRA_FILE_TYPE, Constants.FILE_TYPE_FAVORITE);
                            startActivity(intentFavorite);
                        }
                );
            });
        }

        chipRecentAll = view.findViewById(R.id.chip_recent_all);
        chipRecentPdf = view.findViewById(R.id.chip_recent_pdf);
        chipRecentWord = view.findViewById(R.id.chip_recent_word);
        chipRecentExcel = view.findViewById(R.id.chip_recent_excel);
        chipRecentPpt = view.findViewById(R.id.chip_recent_ppt);
        chipRecentTxt = view.findViewById(R.id.chip_recent_txt);

        if (chipRecentAll != null) chipRecentAll.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_ALL; applyRecentFilter(); });
        if (chipRecentPdf != null) chipRecentPdf.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_PDF; applyRecentFilter(); });
        if (chipRecentWord != null) chipRecentWord.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_WORD; applyRecentFilter(); });
        if (chipRecentExcel != null) chipRecentExcel.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_EXCEL; applyRecentFilter(); });
        if (chipRecentPpt != null) chipRecentPpt.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_PPT; applyRecentFilter(); });
        if (chipRecentTxt != null) chipRecentTxt.setOnClickListener(v -> { selectedRecentType = Constants.FILE_TYPE_TEXT; applyRecentFilter(); });

        EditText etSearchRecent = view.findViewById(R.id.et_search_recent);
        ImageView ivClearRecentSearch = view.findViewById(R.id.iv_clear_recent_search);
        if (etSearchRecent != null) {
            etSearchRecent.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    recentSearchQuery = s != null ? s.toString().trim() : "";
                    if (ivClearRecentSearch != null) {
                        ivClearRecentSearch.setVisibility(recentSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                    applyRecentFilter();
                }
                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
        if (ivClearRecentSearch != null) {
            ivClearRecentSearch.setOnClickListener(v -> {
                if (etSearchRecent != null) {
                    etSearchRecent.setText("");
                }
            });
        }

        recentCard = view.findViewById(R.id.card_recent_container);
        recentEmpty = view.findViewById(R.id.recent_empty_layout);

        recentRecyclerView = view.findViewById(R.id.recyclerRecentTools);
        if (recentRecyclerView != null) {
            recentRecyclerView.setLayoutManager(new LinearLayoutManager(getActivityContext()) {
                @Override
                public boolean canScrollVertically() {
                    return false;
                }
            });
            recentRecyclerView.setHasFixedSize(true);
            recentFilesAdapter = new RecentFilesAdapter(getActivityContext(), new DocClickListener() {
                @Override
                public void onDocClick(DocumentModel document) {
                    Activity activity = getActivityContext();
                    if (activity == null) return;
                    AdsUtils.showInterstitialAdFunction(
                            activity,
                            BuildConfig.interstitial_function_2ID,
                            BuildConfig.interstitial_function,
                            Constants.interstitial_function_2ID,
                            Constants.interstitial_function,
                            () -> Utils.openFile(activity, document)
                    );
                }
            }, true);
            recentRecyclerView.setAdapter(recentFilesAdapter);
        }

        favoriteRecyclerView = view.findViewById(R.id.recyclerFavoriteTools);
        if (favoriteRecyclerView != null) {
            favoriteRecyclerView.setLayoutManager(new LinearLayoutManager(getActivityContext(), LinearLayoutManager.HORIZONTAL, false) {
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
            favoriteCardAdapter = new FavoriteCardItemsAdapter(getActivityContext(), new DocClickListener() {
                @Override
                public void onDocClick(DocumentModel document) {
                    Activity activity = getActivityContext();
                    if (activity == null) return;
                    AdsUtils.showInterstitialAdFunction(
                            activity,
                            BuildConfig.interstitial_function_2ID,
                            BuildConfig.interstitial_function,
                            Constants.interstitial_function_2ID,
                            Constants.interstitial_function,
                            () -> Utils.openFile(activity, document)
                    );
                }
            });
            favoriteRecyclerView.setAdapter(favoriteCardAdapter);
        }

        DataSingletonRecent.getInstance().getRecentDocumentsLiveData().observe(getViewLifecycleOwner(),
                documents -> applyRecentFilter());

        View favoriteEmpty = view.findViewById(R.id.favorite_empty_layout);
        DataSingletonFavorite.getInstance().getFavoriteDocumentsLiveData().observe(getViewLifecycleOwner(),
                documents -> {
                    if (favoriteCardAdapter != null) {
                        favoriteCardAdapter.refreshData();
                    }
                    if (favoriteRecyclerView != null && favoriteEmpty != null) {
                        if (documents == null || documents.isEmpty()) {
                            favoriteRecyclerView.setVisibility(View.GONE);
                            favoriteEmpty.setVisibility(View.VISIBLE);
                        } else {
                            favoriteRecyclerView.setVisibility(View.VISIBLE);
                            favoriteEmpty.setVisibility(View.GONE);
                        }
                    }
                });

        applyRecentFilter();

        View cardViewPdf = view.findViewById(R.id.card_view_pdf);
        if (cardViewPdf != null) cardViewPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_YOUR_PDF));
        View cardMergePdf = view.findViewById(R.id.card_merge_pdf);
        if (cardMergePdf != null) cardMergePdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_MERGE));
        View cardCompressPdf = view.findViewById(R.id.card_compress_pdf);
        if (cardCompressPdf != null) cardCompressPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_COMPRESS));
        View cardPrintPdf = view.findViewById(R.id.card_print_pdf);
        if (cardPrintPdf != null) cardPrintPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_PRINT));
        View cardSplitPdf = view.findViewById(R.id.card_split_pdf);
        if (cardSplitPdf != null) cardSplitPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_SPLIT));
        View cardLockPdf = view.findViewById(R.id.card_lock_pdf);
        if (cardLockPdf != null) cardLockPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_LOCK_PDF));
        View cardUnlockPdf = view.findViewById(R.id.card_unlock_pdf);
        if (cardUnlockPdf != null) cardUnlockPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_UNLOCK_PDF));
        View cardImageToPdf = view.findViewById(R.id.card_image_to_pdf);
        if (cardImageToPdf != null) cardImageToPdf.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_ID_PHOTO_TO_PDF));
        View cardSaveAsImage = view.findViewById(R.id.card_save_as_image);
        if (cardSaveAsImage != null) cardSaveAsImage.setOnClickListener(v -> executeToolWithPermissionCheck(Constants.TOOL_PDF_TO_PHOTO));
    }

    private void applyRecentFilter() {
        ArrayList<DocumentModel> allRecent = DataSingletonRecent.getInstance().getRecentDocumentsLiveData().getValue();
        if (allRecent == null) {
            Activity act = getActivityContext();
            if (act != null) {
                allRecent = com.arkay.gkinhindi.database.DatabaseHelper.getInstance(act).getRecentDocuments_DatabaseHelper();
            }
        }
        ArrayList<DocumentModel> filtered = filterDocuments(allRecent, selectedRecentType);
        if (recentSearchQuery != null && !recentSearchQuery.trim().isEmpty()) {
            String queryLower = recentSearchQuery.trim().toLowerCase();
            ArrayList<DocumentModel> searchMatches = new ArrayList<>();
            for (DocumentModel doc : filtered) {
                if (doc != null && doc.getFileName_DocModel() != null && doc.getFileName_DocModel().toLowerCase().contains(queryLower)) {
                    searchMatches.add(doc);
                }
            }
            filtered = searchMatches;
            if (recentFilesAdapter != null) {
                recentFilesAdapter.setIsLimited(false);
            }
        } else {
            if (recentFilesAdapter != null) {
                recentFilesAdapter.setIsLimited(true);
            }
        }
        if (recentFilesAdapter != null) {
            recentFilesAdapter.setDocumentList(filtered);
        }
        if (recentCard != null && recentEmpty != null) {
            if (filtered == null || filtered.isEmpty()) {
                recentCard.setVisibility(View.GONE);
                recentEmpty.setVisibility(View.VISIBLE);
            } else {
                recentCard.setVisibility(View.VISIBLE);
                recentEmpty.setVisibility(View.GONE);
            }
        }
        updateRecentChipSelection();
    }

    private void updateRecentChipSelection() {
        if (chipRecentAll != null) chipRecentAll.setSelected(selectedRecentType == Constants.FILE_TYPE_ALL);
        if (chipRecentPdf != null) chipRecentPdf.setSelected(selectedRecentType == Constants.FILE_TYPE_PDF);
        if (chipRecentWord != null) chipRecentWord.setSelected(selectedRecentType == Constants.FILE_TYPE_WORD);
        if (chipRecentExcel != null) chipRecentExcel.setSelected(selectedRecentType == Constants.FILE_TYPE_EXCEL);
        if (chipRecentPpt != null) chipRecentPpt.setSelected(selectedRecentType == Constants.FILE_TYPE_PPT);
        if (chipRecentTxt != null) chipRecentTxt.setSelected(selectedRecentType == Constants.FILE_TYPE_TEXT);
    }

    private ArrayList<DocumentModel> filterDocuments(java.util.List<DocumentModel> list, int type) {
        if (list == null) return new java.util.ArrayList<>();
        if (type == Constants.FILE_TYPE_ALL) {
            return new java.util.ArrayList<>(list);
        }
        java.util.ArrayList<DocumentModel> filtered = new java.util.ArrayList<>();
        for (DocumentModel doc : list) {
            if (doc == null || doc.getFileName_DocModel() == null) continue;
            String name = doc.getFileName_DocModel().toLowerCase();
            switch (type) {
                case Constants.FILE_TYPE_PDF:
                    if (name.endsWith(".pdf")) filtered.add(doc);
                    break;
                case Constants.FILE_TYPE_WORD:
                    if (name.endsWith(".doc") || name.endsWith(".docx")) filtered.add(doc);
                    break;
                case Constants.FILE_TYPE_EXCEL:
                    if (name.endsWith(".xls") || name.endsWith(".xlsx") || name.endsWith(".csv")) filtered.add(doc);
                    break;
                case Constants.FILE_TYPE_PPT:
                    if (name.endsWith(".ppt") || name.endsWith(".pptx")) filtered.add(doc);
                    break;
                case Constants.FILE_TYPE_TEXT:
                    if (name.endsWith(".txt")) filtered.add(doc);
                    break;
            }
        }
        return filtered;
    }

    @Override
    public void onResume() {
        super.onResume();
        applyRecentFilter();
        if (favoriteCardAdapter != null) {
            favoriteCardAdapter.refreshData();
        }
    }

    private Activity getActivityContext() {
        if (activityContext != null && !activityContext.isFinishing()) {
            return activityContext;
        }
        return getActivity();
    }

    private void executeToolWithPermissionCheck(int toolType) {
        Activity activity = getActivityContext();
        if (activity == null || activity.isFinishing()) return;
        if (Utils.checkPermission(activity)) {
            executeTool(toolType);
        } else {
            Utils.showPermissionDialog(activity);
        }
    }

    private void executeTool(int toolType) {
        Activity activity = getActivityContext();
        if (activity == null || activity.isFinishing()) return;

        if (toolType == Constants.TOOL_YOUR_PDF) {
            startActivity(new Intent(activity, ResultViewerActivity.class));
        } else if (toolType == Constants.TOOL_ID_MERGE) {
            startActivity(new Intent(activity, MergeSelectFileActivity.class));
            MyApplication.getInstance().clearArrayListMerge();
        } else if (toolType == Constants.TOOL_ID_COMPRESS) {
            Intent intentCompress = new Intent(activity, DocPickerActivity.class);
            intentCompress.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_COMPRESS);
            startActivity(intentCompress);

        } else if (toolType == Constants.TOOL_ID_SPLIT) {
            Intent intentSplit = new Intent(activity, DocPickerActivity.class);
            intentSplit.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_SPLIT);
            startActivity(intentSplit);
            MyApplication.getInstance().clearArrayListSplit();
        } else if (toolType == Constants.TOOL_ID_BROWSE_PDF) {
            Utils.chooseFileManager(activity);
        } else if (toolType == Constants.TOOL_ID_PRINT) {
            Intent intentPrint = new Intent(activity, DocPickerActivity.class);
            intentPrint.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_PRINT);
            startActivity(intentPrint);
        } else if (toolType == Constants.TOOL_ID_PHOTO_TO_PDF) {
            Matisse.from(activity)
                    .choose(MimeType.ofImage(), false)
                    .countable(true)
                    .maxSelectable(9)
                    .showSingleMediaType(true)
                    .gridExpectedSize(getResources().getDimensionPixelSize(R.dimen.grid_expected_size))
                    .restrictOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED)
                    .thumbnailScale(0.85f)
                    .imageEngine(new GlideEngineManager())
                    .showPreview(false) // Default is `true`
                    .forResult(11);

        } else if (toolType == Constants.TOOL_PDF_TO_PHOTO) {
            Intent intentPDF = new Intent(activity, DocPickerActivity.class);
            intentPDF.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_PDF_TO_PHOTO);
            startActivity(intentPDF);
        } else if (toolType == Constants.TOOL_ID_LOCK_PDF) {
            Intent intentLock = new Intent(activity, DocPickerActivity.class);
            intentLock.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_LOCK_PDF);
            startActivity(intentLock);

        } else if (toolType == Constants.TOOL_ID_UNLOCK_PDF) {
            Intent intentLock = new Intent(activity, DocPickerActivity.class);
            intentLock.putExtra(Constants.EXTRA_TOOL_TYPE, Constants.TOOL_ID_UNLOCK_PDF);
            startActivity(intentLock);
        }
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Activity) {
            this.activityContext = (Activity) context;
        }
    }
}
