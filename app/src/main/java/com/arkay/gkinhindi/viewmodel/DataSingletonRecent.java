package com.arkay.gkinhindi.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.arkay.gkinhindi.model_reader.DocumentModel;

import java.util.ArrayList;

public class DataSingletonRecent {
    private static DataSingletonRecent instance;
    private final MutableLiveData<ArrayList<DocumentModel>> recentDocumentsLiveData = new MutableLiveData<>();
    private final ArrayList<DocumentModel> recentDocuments = new ArrayList<>();

    private DataSingletonRecent() {
    }

    public static DataSingletonRecent getInstance() {
        if (instance == null) {
            instance = new DataSingletonRecent();
        }
        return instance;
    }
    public LiveData<ArrayList<DocumentModel>> getRecentDocumentsLiveData() {
        return recentDocumentsLiveData;
    }

    public void removeFromRecent(DocumentModel document) {
        recentDocuments.remove(document);
        recentDocumentsLiveData.setValue(recentDocuments);
    }

    public void addToRecent(DocumentModel document) {
        recentDocuments.add(document);
        recentDocumentsLiveData.setValue(recentDocuments);
    }

    public void refresh(android.content.Context context) {
        if (context == null) return;
        recentDocuments.clear();
        recentDocuments.addAll(com.arkay.gkinhindi.database.DatabaseHelper.getInstance(context).getRecentDocuments_DatabaseHelper());
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            recentDocumentsLiveData.setValue(recentDocuments);
        } else {
            recentDocumentsLiveData.postValue(recentDocuments);
        }
    }
}
