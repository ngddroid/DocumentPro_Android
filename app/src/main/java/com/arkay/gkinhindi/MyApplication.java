package com.arkay.gkinhindi;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.hjq.language.MultiLanguages;
import com.arkay.gkinhindi.model_reader.PDFReaderModel;
import com.arkay.gkinhindi.utils.AdsUtils;

import java.util.ArrayList;

public class MyApplication extends Application
        implements Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {
    private Activity foregroundActivity;
    private static MyApplication mInstance;
    private static ArrayList<PDFReaderModel> arrayListAll;
    private static ArrayList<PDFReaderModel> arrayListMerge;
    private static ArrayList<Integer> arraySplit;
    private static ArrayList<String> arrayPhoto;
    private AdsUtils.AppOpenAdManager appOpenAdManager;

    public static MyApplication getInstance() {
        return mInstance;
    }

    public AdsUtils.AppOpenAdManager getAppOpenAdManager() {
        return appOpenAdManager;
    }

    private static synchronized void setInstance(MyApplication myApplication) {
        synchronized (MyApplication.class) {
            mInstance = myApplication;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();

        if (mInstance == null) {
            setInstance(this);
        }
        Constants.initDirectories(this);
        MultiLanguages.init(this);
        appOpenAdManager = new AdsUtils.AppOpenAdManager();
        com.google.android.gms.ads.MobileAds.initialize(this, initializationStatus -> {
            android.util.Log.d("====AppOpenAdManager", "MobileAds initialized, preloading App Open Ad...");
            appOpenAdManager.loadAd(
                    MyApplication.this,
                    BuildConfig.open_resume,
                    Constants.open_resume
            );
        });

        boolean isDark = com.arkay.gkinhindi.PreferenceUtils.getInstance(this).getBoolean(Constants.PREF_NIGHT_MODE, false);
        if (isDark) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        arrayListAll = new ArrayList<>();
        arrayListMerge = new ArrayList<>();
        arraySplit = new ArrayList<>();
        arrayPhoto = new ArrayList<>();

        this.registerActivityLifecycleCallbacks(this);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(this);

    }

    public void updateAllPdfList(ArrayList<PDFReaderModel> arrayList) {
        arrayListAll = arrayList;
    }

    public ArrayList<PDFReaderModel> getAllPdfList() {
        return arrayListAll;
    }

    public void updateMergedPdfList(ArrayList<PDFReaderModel> arrayList) {
        arrayListMerge = arrayList;
    }

    public ArrayList<PDFReaderModel> getMergedPdfList() {
        return arrayListMerge;
    }

    public void clearArrayListMerge() {
        arrayListMerge.clear();
    }

    public void clearArrayListSplit() {
        arraySplit.clear();
    }

    public void updateSplitIndices(ArrayList<Integer> arrayList) {
        arraySplit = arrayList;
    }

    public ArrayList<Integer> getArrayListSplit() {
        return arraySplit;
    }

    public ArrayList<String> getSplitIndices() {
        return arrayPhoto;
    }

    public void updateSelectedImages(ArrayList<String> array) {
        arrayPhoto = array;
    }

    public void clearSelectedImageList() {
        arrayPhoto.clear();
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        DefaultLifecycleObserver.super.onStart(owner);
        android.util.Log.d("====AppOpenAdManager", "ProcessLifecycleOwner onStart: foregroundActivity=" +
                (foregroundActivity != null ? foregroundActivity.getClass().getSimpleName() : "null"));
        if (appOpenAdManager != null && foregroundActivity != null) {
            appOpenAdManager.showAdIfAvailable(
                    foregroundActivity,
                    BuildConfig.open_resume,
                    Constants.open_resume
            );
        } else {
            android.util.Log.d("====AppOpenAdManager", "ProcessLifecycleOwner onStart SKIPPED: manager=" + appOpenAdManager + " | foregroundActivity=" + foregroundActivity);
        }
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {

    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
        foregroundActivity = activity;
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        foregroundActivity = activity;
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {

    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {

    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {

    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (foregroundActivity == activity) {
            foregroundActivity = null;
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            try {
                com.bumptech.glide.Glide.get(this).trimMemory(level);
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            try {
                com.bumptech.glide.Glide.get(this).clearMemory();
            } catch (Exception ignored) {}
        }
    }

}
