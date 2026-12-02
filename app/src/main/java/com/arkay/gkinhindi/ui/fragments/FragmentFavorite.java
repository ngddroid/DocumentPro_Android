package com.arkay.gkinhindi.ui.fragments;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FavoriteItemsAdapter;
import com.arkay.gkinhindi.clickListener.DocClickListener;
import com.arkay.gkinhindi.database.DatabaseHelper;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.ui.activities.MainActivity;
import com.arkay.gkinhindi.ui.activities.SelectDocumentActivity;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.Utils;
import com.arkay.gkinhindi.viewmodel.DataSingletonFavorite;

import java.util.ArrayList;
import java.util.List;

public class FragmentFavorite extends Fragment implements DocClickListener {
    private Activity activityContext;
    private RecyclerView favoriteRecyclerView;
    private View cardFavoriteContainer;
    private View favoriteEmptyLayout;
    private FavoriteItemsAdapter favoriteAdapter;

    // Modern filter chips
    private TextView chipFavAll;
    private TextView chipFavPdf;
    private TextView chipFavWord;
    private TextView chipFavExcel;
    private TextView chipFavPpt;
    private TextView chipFavTxt;
    private int selectedFavType = Constants.FILE_TYPE_ALL;
    private String favSearchQuery = "";

    public FragmentFavorite() {
    }

    public FragmentFavorite(Activity mActivity) {
        this.activityContext = mActivity;
    }

    public FragmentFavorite(MainActivity mActivity) {
        this.activityContext = mActivity;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.frag_favorite, container, false);
        initViews(view);

        DataSingletonFavorite.getInstance().getFavoriteDocumentsLiveData().observe(getViewLifecycleOwner(),
                documents -> applyFavoriteFilter());

        return view;
    }

    private void initViews(View view) {
        View favoriteViewAll = view.findViewById(R.id.btn_favorite_view_all);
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

        chipFavAll = view.findViewById(R.id.chip_fav_all);
        chipFavPdf = view.findViewById(R.id.chip_fav_pdf);
        chipFavWord = view.findViewById(R.id.chip_fav_word);
        chipFavExcel = view.findViewById(R.id.chip_fav_excel);
        chipFavPpt = view.findViewById(R.id.chip_fav_ppt);
        chipFavTxt = view.findViewById(R.id.chip_fav_txt);

        if (chipFavAll != null) chipFavAll.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_ALL; applyFavoriteFilter(); });
        if (chipFavPdf != null) chipFavPdf.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_PDF; applyFavoriteFilter(); });
        if (chipFavWord != null) chipFavWord.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_WORD; applyFavoriteFilter(); });
        if (chipFavExcel != null) chipFavExcel.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_EXCEL; applyFavoriteFilter(); });
        if (chipFavPpt != null) chipFavPpt.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_PPT; applyFavoriteFilter(); });
        if (chipFavTxt != null) chipFavTxt.setOnClickListener(v -> { selectedFavType = Constants.FILE_TYPE_TEXT; applyFavoriteFilter(); });

        EditText etSearchFav = view.findViewById(R.id.et_search_fav);
        ImageView ivClearFavSearch = view.findViewById(R.id.iv_clear_fav_search);
        if (etSearchFav != null) {
            etSearchFav.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    favSearchQuery = s != null ? s.toString().trim() : "";
                    if (ivClearFavSearch != null) {
                        ivClearFavSearch.setVisibility(favSearchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                    }
                    applyFavoriteFilter();
                }
                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
        if (ivClearFavSearch != null) {
            ivClearFavSearch.setOnClickListener(v -> {
                if (etSearchFav != null) {
                    etSearchFav.setText("");
                }
            });
        }

        cardFavoriteContainer = view.findViewById(R.id.card_favorite_container);
        favoriteEmptyLayout = view.findViewById(R.id.favorite_empty_layout);

        favoriteRecyclerView = view.findViewById(R.id.recyclerFavorite);
        if (favoriteRecyclerView != null) {
            favoriteRecyclerView.setLayoutManager(new LinearLayoutManager(getActivityContext()));
            favoriteRecyclerView.setHasFixedSize(true);
            favoriteAdapter = new FavoriteItemsAdapter(getActivityContext(), this, true);
            favoriteRecyclerView.setAdapter(favoriteAdapter);
        }

        applyFavoriteFilter();
    }

    private void applyFavoriteFilter() {
        ArrayList<DocumentModel> allFav = DataSingletonFavorite.getInstance().getFavoriteDocumentsLiveData().getValue();
        if (allFav == null) {
            Activity act = getActivityContext();
            if (act != null) {
                allFav = DatabaseHelper.getInstance(act).getStarredDocuments_DatabaseHelper();
            }
        }
        ArrayList<DocumentModel> filtered = filterDocuments(allFav, selectedFavType);
        if (favSearchQuery != null && !favSearchQuery.trim().isEmpty()) {
            String queryLower = favSearchQuery.trim().toLowerCase();
            ArrayList<DocumentModel> searchMatches = new ArrayList<>();
            for (DocumentModel doc : filtered) {
                if (doc != null && doc.getFileName_DocModel() != null && doc.getFileName_DocModel().toLowerCase().contains(queryLower)) {
                    searchMatches.add(doc);
                }
            }
            filtered = searchMatches;
            if (favoriteAdapter != null) {
                favoriteAdapter.setIsLimited(false);
            }
        } else {
            if (favoriteAdapter != null) {
                favoriteAdapter.setIsLimited(true);
            }
        }
        if (favoriteAdapter != null) {
            favoriteAdapter.setDocumentList(filtered);
        }
        if (cardFavoriteContainer != null && favoriteEmptyLayout != null) {
            if (filtered == null || filtered.isEmpty()) {
                cardFavoriteContainer.setVisibility(View.GONE);
                favoriteEmptyLayout.setVisibility(View.VISIBLE);
            } else {
                cardFavoriteContainer.setVisibility(View.VISIBLE);
                favoriteEmptyLayout.setVisibility(View.GONE);
            }
        }
        updateFavoriteChipSelection();
    }

    private void updateFavoriteChipSelection() {
        if (chipFavAll != null) chipFavAll.setSelected(selectedFavType == Constants.FILE_TYPE_ALL);
        if (chipFavPdf != null) chipFavPdf.setSelected(selectedFavType == Constants.FILE_TYPE_PDF);
        if (chipFavWord != null) chipFavWord.setSelected(selectedFavType == Constants.FILE_TYPE_WORD);
        if (chipFavExcel != null) chipFavExcel.setSelected(selectedFavType == Constants.FILE_TYPE_EXCEL);
        if (chipFavPpt != null) chipFavPpt.setSelected(selectedFavType == Constants.FILE_TYPE_PPT);
        if (chipFavTxt != null) chipFavTxt.setSelected(selectedFavType == Constants.FILE_TYPE_TEXT);
    }

    private ArrayList<DocumentModel> filterDocuments(List<DocumentModel> list, int type) {
        if (list == null) return new ArrayList<>();
        if (type == Constants.FILE_TYPE_ALL) {
            return new ArrayList<>(list);
        }
        ArrayList<DocumentModel> filtered = new ArrayList<>();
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

    private Activity getActivityContext() {
        if (activityContext != null && !activityContext.isFinishing()) {
            return activityContext;
        }
        return getActivity();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Activity) {
            this.activityContext = (Activity) context;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        applyFavoriteFilter();
    }

    @Override
    public void onDocClick(DocumentModel document) {
        Activity act = getActivityContext();
        if (act != null) {
            Utils.openFile(act, document);
        }
    }
}
