package com.arkay.gkinhindi.ui.fragments.search;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.FileListAdapter;
import com.arkay.gkinhindi.clickListener.DocClickListener;
import com.arkay.gkinhindi.model_reader.DocumentModel;
import com.arkay.gkinhindi.ui.customviews.EmptyStateRecyclerView;
import com.arkay.gkinhindi.utils.Utils;
import com.arkay.gkinhindi.viewmodel.ViewModelSearch;

import java.util.ArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class FragmentAllFile extends Fragment implements DocClickListener {
    private Activity activityContext;
    private EmptyStateRecyclerView documentsRecyclerView;
    private FileListAdapter documentAdapter;
    private ArrayList<DocumentModel> arrayList;
    private ViewModelSearch searchViewModel;
    private ProgressBar loadingProgressBar;
    private final Executor backgroundExecutor = Executors.newSingleThreadExecutor();

    public FragmentAllFile() {
    }

    public FragmentAllFile(Activity mActivity) {
        this.activityContext = mActivity;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.frag_recyclerview, container, false);
        initViews(view);
        loadingProgressBar.setVisibility(View.VISIBLE);
        searchViewModel = new ViewModelProvider(requireActivity()).get(ViewModelSearch.class);
        listFile();
        return view;
    }

    private void listFile() {
        backgroundExecutor.execute(new Runnable() {
            @Override
            public void run() {
                arrayList = Utils.getUserDocuments(activityContext, Constants.FILE_TYPE_ALL);
                if (activityContext != null) {
                    activityContext.runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            documentAdapter = new FileListAdapter(activityContext, arrayList, FragmentAllFile.this);
                            documentsRecyclerView.setAdapter(documentAdapter);
                            documentsRecyclerView.setVisibility(View.VISIBLE);
                            loadingProgressBar.setVisibility(View.GONE);
                        }
                    });
                }
            }
        });
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        searchViewModel.getSearchQueryLiveData().observe(requireActivity(), s -> Utils.searchDocument(s, arrayList, documentAdapter));
    }

    private void initViews(View view) {
        loadingProgressBar = view.findViewById(R.id.loadingView);
        documentsRecyclerView = view.findViewById(R.id.recyclerRecent);
        documentsRecyclerView.setHasFixedSize(true);
        LinearLayoutManager layoutManager = new LinearLayoutManager(activityContext);
        documentsRecyclerView.setLayoutManager(layoutManager);
        documentsRecyclerView.setEmptyView(view.findViewById(R.id.empty_layout));
        arrayList = new ArrayList<>();
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Activity) {
            this.activityContext = (Activity) context;
        }
    }

    @Override
    public void onDocClick(DocumentModel document) {
        Utils.openFile(activityContext, document);
    }
}
