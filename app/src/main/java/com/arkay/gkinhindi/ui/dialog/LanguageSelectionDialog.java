package com.arkay.gkinhindi.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.hjq.language.MultiLanguages;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.LocaleManagerHelper;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.adapter_reader.LanguagePickerDialogAdapter;
import com.arkay.gkinhindi.model_reader.LanguageModel;
import com.arkay.gkinhindi.ui.activities.MainActivity;

import java.util.ArrayList;
import java.util.Locale;

public class LanguageSelectionDialog extends Dialog {
    RecyclerView languageRecyclerView;
    LanguagePickerDialogAdapter adalanguageAdapterter;
    Context context;
    int selectedLanguageIndex;

    AppLoadingDialog loadingDialog;

    public LanguageSelectionDialog(@NonNull Context context) {
        super(context);
        setContentView(R.layout.dialog_select_language);
        this.context = context;
        PreferenceUtils prefUtils = PreferenceUtils.getInstance(this.context);
        final ArrayList<LanguageModel> arrayList = Constants.createArrayLanguage();
        final String savedLangKey = prefUtils.getString(Constants.PREF_LANGUAGE_KEY, "");
        selectedLanguageIndex = Constants.resolveValidLanguageIndex(
                arrayList, prefUtils.getInt(Constants.PREF_LANGUAGE_NUMBER, 0), savedLangKey);
        languageRecyclerView = findViewById(R.id.rcv_list);
        adalanguageAdapterter = new LanguagePickerDialogAdapter(getContext(), lang -> selectedLanguageIndex =
                Constants.resolveValidLanguageIndex(arrayList, lang, savedLangKey));
        languageRecyclerView.setLayoutManager(new LinearLayoutManager(this.context, LinearLayoutManager.VERTICAL, false));
        languageRecyclerView.setAdapter(adalanguageAdapterter);
        findViewById(R.id.tv_ok).setOnClickListener(view1 -> {
            ArrayList<LanguageModel> currentLanguages = Constants.createArrayLanguage();
            if (currentLanguages == null || currentLanguages.isEmpty()) {
                return;
            }
            loadingDialog = new AppLoadingDialog(this.context);
            loadingDialog.setMessage(this.context.getString(R.string.action_loading));
            loadingDialog.show();
            view1.setEnabled(false);

            selectedLanguageIndex = Constants.resolveValidLanguageIndex(
                    currentLanguages, selectedLanguageIndex, prefUtils.getString(Constants.PREF_LANGUAGE_KEY, ""));
            LanguageModel selectedLanguage = currentLanguages.get(selectedLanguageIndex);
            String langKey = selectedLanguage.getKeyLanguage_LanModel();
            prefUtils.setBoolean(Constants.PREF_LANGUAGE_SET, true);
            prefUtils.setString(Constants.PREF_LANGUAGE_NAME, selectedLanguage.getNameLanguage_LanModel());
            prefUtils.setString(Constants.PREF_LANGUAGE_KEY, langKey);
            prefUtils.setInt(Constants.PREF_LANGUAGE_NUMBER, selectedLanguageIndex);

            LocaleManagerHelper.applyLocale(this.context, langKey);
            LocaleManagerHelper.applyLocale(this.context.getApplicationContext(), langKey);
            MultiLanguages.setAppLanguage(this.context, new Locale(langKey));

            Intent refresh = new Intent(this.context, MainActivity.class);
            refresh.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);

            view1.postDelayed(() -> {
                if (loadingDialog != null && loadingDialog.isShowing()) {
                    try {
                        loadingDialog.dismiss();
                    } catch (Exception ignored) {}
                }
                dismiss();
                this.context.startActivity(refresh);
            }, 500);
        });
    }

    @Override
    public void dismiss() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            try {
                loadingDialog.dismiss();
            } catch (Exception ignored) {}
        }
        super.dismiss();
    }
}
