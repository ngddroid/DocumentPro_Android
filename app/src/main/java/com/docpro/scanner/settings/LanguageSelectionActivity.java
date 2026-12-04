package com.docpro.scanner.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.ActivityBase;
import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.LocaleManagerHelper;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.LanguageListAdapter;
import com.arkay.gkinhindi.model_reader.LanguageModel;
import com.arkay.gkinhindi.ui.activities.MainActivity;
import com.arkay.gkinhindi.ui.activities.OnBoardActivity;
import com.hjq.language.MultiLanguages;

import java.util.ArrayList;
import java.util.Locale;

public class LanguageSelectionActivity extends ActivityBase {

    private RecyclerView rcvLocales;
    private LanguageListAdapter localeAdapter;
    private int selectedLocaleIndex = 0;

    private com.arkay.gkinhindi.ui.dialog.AppLoadingDialog loadingDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setContentView(R.layout.layout_lang_picker);

        // Initialize from saved language preference, clamped to the current language list bounds
        PreferenceUtils prefUtils = PreferenceUtils.getInstance(this);
        final ArrayList<LanguageModel> languages = Constants.createArrayLanguage();
        final String savedLangKey = prefUtils.getString(Constants.PREF_LANGUAGE_KEY, "");
        selectedLocaleIndex = Constants.resolveValidLanguageIndex(
                languages, prefUtils.getInt(Constants.PREF_LANGUAGE_NUMBER, 0), savedLangKey);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.lay_locale_picker_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Setup RecyclerView
        rcvLocales = findViewById(R.id.rv_locale_list);
        localeAdapter = new LanguageListAdapter(this, index -> selectedLocaleIndex =
                Constants.resolveValidLanguageIndex(languages, index, savedLangKey));

        rcvLocales.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        rcvLocales.setAdapter(localeAdapter);

        // Load Native Ad if enabled
        android.widget.FrameLayout adContainer = findViewById(R.id.native_ad_container);
        if (adContainer != null) {
            com.arkay.gkinhindi.utils.AdsUtils.showLargeNativeAd(
                    this,
                    adContainer,
                    BuildConfig.native_language_2ID,
                    BuildConfig.native_language,
                    Constants.native_language_2ID,
                    Constants.native_language
            );
        }

        // Apply selected language
        findViewById(R.id.btn_apply_locale).setOnClickListener(v -> {
            ArrayList<LanguageModel> currentLanguages = Constants.createArrayLanguage();
            if (currentLanguages == null || currentLanguages.isEmpty()) {
                return;
            }

            loadingDialog = new com.arkay.gkinhindi.ui.dialog.AppLoadingDialog(LanguageSelectionActivity.this);
            loadingDialog.setMessage(getString(R.string.action_loading));
            loadingDialog.show();
            v.setEnabled(false);

            PreferenceUtils utils = PreferenceUtils.getInstance(LanguageSelectionActivity.this);
            selectedLocaleIndex = Constants.resolveValidLanguageIndex(
                    currentLanguages, selectedLocaleIndex, utils.getString(Constants.PREF_LANGUAGE_KEY, ""));
            LanguageModel selectedLanguage = currentLanguages.get(selectedLocaleIndex);
            String langKey = selectedLanguage.getKeyLanguage_LanModel();
            String langName = selectedLanguage.getNameLanguage_LanModel();

            utils.setBoolean(Constants.PREF_LANGUAGE_SET, true);
            utils.setString(Constants.PREF_LANGUAGE_NAME, langName);
            utils.setString(Constants.PREF_LANGUAGE_KEY, langKey);
            utils.setInt(Constants.PREF_LANGUAGE_NUMBER, selectedLocaleIndex);

            // Apply locale across runtime configurations
            Locale newLocale = new Locale(langKey);
            LocaleManagerHelper.applyLocale(LanguageSelectionActivity.this, langKey);
            LocaleManagerHelper.applyLocale(getApplicationContext(), langKey);
            MultiLanguages.setAppLanguage(context, newLocale);

            Class<?> nextActivity;
            if (utils.getBoolean(Constants.PREF_GUIDE_COMPLETED, false)) {
                nextActivity = MainActivity.class;
            } else {
                nextActivity = OnBoardActivity.class;
            }

            Intent restartIntent = new Intent(LanguageSelectionActivity.this, nextActivity);
            restartIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);

            v.postDelayed(() -> {
                if (loadingDialog != null && loadingDialog.isShowing()) {
                    try {
                        loadingDialog.dismiss();
                    } catch (Exception ignored) {}
                }
                startActivity(restartIntent);
                finish();
            }, 500);
        });
    }

    @Override
    protected void onDestroy() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            try {
                loadingDialog.dismiss();
            } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
