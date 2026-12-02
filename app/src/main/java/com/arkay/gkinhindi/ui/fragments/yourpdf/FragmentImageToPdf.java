package com.arkay.gkinhindi.ui.fragments.yourpdf;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.airbnb.lottie.LottieAnimationView;
import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.CompactFileListAdapter;
import com.arkay.gkinhindi.clickListener.OnPdfTapListener;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.docpro.scanner.result.ResultViewerActivity;
import com.arkay.gkinhindi.ui.customviews.EmptyStateRecyclerView;
import com.arkay.gkinhindi.utils.Utils;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;

public class FragmentImageToPdf extends Fragment implements OnPdfTapListener {
    private ResultViewerActivity activityContext;
    private LottieAnimationView loadingAnimationView;
    private EmptyStateRecyclerView pdfRecyclerView;
    private CompactFileListAdapter adapter;
    private ArrayList<PDFReaderModel> arrayList;

    public FragmentImageToPdf() {
    }

    public FragmentImageToPdf(ResultViewerActivity mActivity) {
        this.activityContext = mActivity;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.frag_created_pdf, container, false);
        initViews(view);

        new LoadFile(this).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
        return view;
    }

    private void initViews(View view) {
        loadingAnimationView = view.findViewById(R.id.loadingView);
        pdfRecyclerView = view.findViewById(R.id.recycler);
        pdfRecyclerView.setHasFixedSize(true);
        pdfRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        pdfRecyclerView.setEmptyView(view.findViewById(R.id.empty_layout));
        arrayList = new ArrayList<>();
    }

    @Override
    public void onPdfTap(PDFReaderModel pdfModel) {
        if (activityContext != null) {
            AdsUtils.showInterstitialAdFunction(
                    activityContext,
                    BuildConfig.interstitial_function_2ID,
                    BuildConfig.interstitial_function,
                    Constants.interstitial_function_2ID,
                    Constants.interstitial_function,
                    () -> {
                        File file = new File(pdfModel.getAbsolutePath_PDFModel());
                        Utils.openFile(activityContext, file);
                    }
            );
        } else if (getActivity() != null) {
            AdsUtils.showInterstitialAdFunction(
                    getActivity(),
                    BuildConfig.interstitial_function_2ID,
                    BuildConfig.interstitial_function,
                    Constants.interstitial_function_2ID,
                    Constants.interstitial_function,
                    () -> {
                        File file = new File(pdfModel.getAbsolutePath_PDFModel());
                        Utils.openFile(getActivity(), file);
                    }
            );
        }
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof ResultViewerActivity) {
            this.activityContext = (ResultViewerActivity) context;
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        new LoadFile(this).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private static class LoadFile extends AsyncTask<Void, Void, Void> {
        WeakReference<FragmentImageToPdf> weakReference;

        public LoadFile(FragmentImageToPdf imageToPdfFragment) {
            this.weakReference = new WeakReference<>(imageToPdfFragment);
        }

        @Override
        protected Void doInBackground(Void... voids) {
            this.weakReference.get().arrayList = Utils.getCreatedPdf(Constants.DIRECTORY_IMAGE_TO_PDF_FILE);

            return null;
        }

        @Override
        protected void onPostExecute(Void unused) {
            super.onPostExecute(unused);
            FragmentImageToPdf f = weakReference.get();
            if (f == null || !f.isAdded() || f.activityContext == null)
                return;
            f.adapter = new CompactFileListAdapter(f.activityContext, f.arrayList, f);
            f.pdfRecyclerView.setAdapter(f.adapter);
            f.loadingAnimationView.setVisibility(View.GONE);
        }
    }
}
