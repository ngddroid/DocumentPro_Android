package com.arkay.gkinhindi.ui.activities;

import android.content.Intent;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager.widget.ViewPager;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.adapter_reader.PagerViewAdapter;

import com.arkay.gkinhindi.ui.fragments.FragmentFavorite;
import com.arkay.gkinhindi.ui.fragments.FragmentFiles;
import com.arkay.gkinhindi.ui.fragments.FragmentSetting;
import com.arkay.gkinhindi.ui.fragments.FragmentTools;
import com.arkay.gkinhindi.utils.AdsUtils;
import com.arkay.gkinhindi.utils.Utils;


import java.io.File;
import java.lang.ref.WeakReference;
import java.util.Objects;

public class MainActivity extends AppCompatActivity implements View.OnClickListener, ViewPager.OnPageChangeListener {

    private Toolbar mainToolbar;
    private TextView toolbarTitleTextView;
    private ViewPager viewPager;
    // Modern bottom bar tab containers
    private LinearLayout btnHomeTab;
    private LinearLayout btnRecentTab;
    private LinearLayout btnFavoriteTab;
    private LinearLayout btnSettingsTab;
    // Modern bottom bar icons, indicators, and labels
    private ImageView imgButton_home;
    private ImageView imgButton_recent;
    private ImageView imgButton_favorite;
    private ImageView imgButton_settings;
    private TextView tvButton_home;
    private TextView tvButton_recent;
    private TextView tvButton_favorite;
    private TextView tvButton_settings;
    private FrameLayout vIndicator_home;
    private FrameLayout vIndicator_recent;
    private FrameLayout vIndicator_favorite;
    private FrameLayout vIndicator_settings;

    // Legacy bottom bar views (kept for safe fallback)
    private LinearLayout btnFilesTab;
    private LinearLayout btnToolsTab;
    private ImageView imgButton_files;
    private ImageView imgButton_tools;
    private FrameLayout fl_circle_bg_tools;
    private TextView tvButton_files;
    private TextView tvButton_tools;
    Menu mainMenu;
    private AppCompatImageView ivSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.act_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // Apply BOTH top (status bar) and bottom (nav bar) padding to main container.
            // This shifts the entire ConstraintLayout up above the system nav bar so
            // rltBottomBar's constraintBottom_toBottomOf="parent" lands correctly.
            v.setPadding(0, systemBars.top, 0, systemBars.bottom);
            return insets;
        });

        setupToolbar();
        initializeViews();
        initializeData();
        setupViewPager();
        initializeListeners();

        // Select the first tab by default
        updateTabSelection(0);


        // Navigate to requested tab if launched with EXTRA_START_TAB
        int startTab = getIntent().getIntExtra("EXTRA_START_TAB", 0);
        if (startTab > 0) {
            viewPager.post(() -> {
                viewPager.setCurrentItem(startTab, false);
                updateTabSelection(startTab);
            });
        }

        // Schedule daily reminder notification
        com.arkay.gkinhindi.utils.NotificationHelper.scheduleDailyNotification(this);

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        com.arkay.gkinhindi.utils.AnalyticsHelper.logScreen(this, "Main Screen");
        if (Utils.checkPermission(this)) {
            Utils.dismissPermissionDialog();
        }
        initializeData();
        AdsUtils.preloadSplashInterstitialAd(
                this,
                BuildConfig.interstitial_function_2ID,
                BuildConfig.interstitial_function,
                Constants.interstitial_function_2ID,
                Constants.interstitial_function
        );
    }

    private void initializeData() {
        com.arkay.gkinhindi.viewmodel.DataSingletonRecent.getInstance().refresh(this);
        com.arkay.gkinhindi.viewmodel.DataSingletonFavorite.getInstance().refresh(this);
    }

    private void initializeListeners() {
        // Modern tabs
        if (btnHomeTab != null) {
            btnHomeTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(0, true);
                updateTabSelection(0);
            });
        }
        if (btnRecentTab != null) {
            btnRecentTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(1, true);
                updateTabSelection(1);
            });
        }
        if (btnFavoriteTab != null) {
            btnFavoriteTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(2, true);
                updateTabSelection(2);
            });
        }
        if (btnSettingsTab != null) {
            btnSettingsTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(3, true);
                updateTabSelection(3);
            });
        }

        // Legacy tabs fallback
        if (btnFilesTab != null) {
            btnFilesTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(0, true);
                updateTabSelection(0);
            });
        }
        if (btnToolsTab != null) {
            btnToolsTab.setOnClickListener(v -> {
                viewPager.setCurrentItem(1, true);
                updateTabSelection(1);
            });
        }
    }

    /** Updates the visual selected state of all bottom-bar tabs. */
    private void updateTabSelection(int selectedIndex) {
        int activeColor = androidx.core.content.ContextCompat.getColor(this, R.color.app_blue);
        int inactiveColor = androidx.core.content.ContextCompat.getColor(this, R.color.app_text_gray);

        boolean homeSelected = (selectedIndex == 0);
        boolean recentSelected = (selectedIndex == 1);
        boolean favoriteSelected = (selectedIndex == 2);
        boolean settingsSelected = (selectedIndex == 3);

        // Modern Home tab
        if (btnHomeTab != null) btnHomeTab.setSelected(homeSelected);
        if (vIndicator_home != null) vIndicator_home.setSelected(homeSelected);
        if (imgButton_home != null) {
            imgButton_home.setSelected(homeSelected);
            imgButton_home.setColorFilter(homeSelected ? activeColor : inactiveColor);
        }
        if (tvButton_home != null) {
            tvButton_home.setSelected(homeSelected);
            tvButton_home.setTextColor(homeSelected ? activeColor : inactiveColor);
            tvButton_home.setTypeface(null, homeSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        // Modern Recent tab
        if (btnRecentTab != null) btnRecentTab.setSelected(recentSelected);
        if (vIndicator_recent != null) vIndicator_recent.setSelected(recentSelected);
        if (imgButton_recent != null) {
            imgButton_recent.setSelected(recentSelected);
            imgButton_recent.setColorFilter(recentSelected ? activeColor : inactiveColor);
        }
        if (tvButton_recent != null) {
            tvButton_recent.setSelected(recentSelected);
            tvButton_recent.setTextColor(recentSelected ? activeColor : inactiveColor);
            tvButton_recent.setTypeface(null, recentSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        // Modern Favorite tab
        if (btnFavoriteTab != null) btnFavoriteTab.setSelected(favoriteSelected);
        if (vIndicator_favorite != null) vIndicator_favorite.setSelected(favoriteSelected);
        if (imgButton_favorite != null) {
            imgButton_favorite.setSelected(favoriteSelected);
            imgButton_favorite.setColorFilter(favoriteSelected ? activeColor : inactiveColor);
        }
        if (tvButton_favorite != null) {
            tvButton_favorite.setSelected(favoriteSelected);
            tvButton_favorite.setTextColor(favoriteSelected ? activeColor : inactiveColor);
            tvButton_favorite.setTypeface(null, favoriteSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        // Modern Settings tab
        if (btnSettingsTab != null) btnSettingsTab.setSelected(settingsSelected);
        if (vIndicator_settings != null) vIndicator_settings.setSelected(settingsSelected);
        if (imgButton_settings != null) {
            imgButton_settings.setSelected(settingsSelected);
            imgButton_settings.setColorFilter(settingsSelected ? activeColor : inactiveColor);
        }
        if (tvButton_settings != null) {
            tvButton_settings.setSelected(settingsSelected);
            tvButton_settings.setTextColor(settingsSelected ? activeColor : inactiveColor);
            tvButton_settings.setTypeface(null, settingsSelected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        }

        // Legacy tab views fallback
        if (btnFilesTab != null) btnFilesTab.setSelected(homeSelected);
        if (imgButton_files != null) imgButton_files.setSelected(homeSelected);
        if (tvButton_files != null) tvButton_files.setSelected(homeSelected);
        if (btnToolsTab != null) btnToolsTab.setSelected(recentSelected);
        if (tvButton_tools != null) tvButton_tools.setSelected(recentSelected);

        String[] tabs = {"Home", "Recent", "Favorite", "Settings"};
        if (selectedIndex >= 0 && selectedIndex < tabs.length) {
            android.os.Bundle bundle = new android.os.Bundle();
            bundle.putString("tab_name", tabs[selectedIndex]);
            bundle.putInt("tab_index", selectedIndex);
            com.arkay.gkinhindi.utils.AnalyticsHelper.logEvent("select_tab", bundle);
        }
    }

    private void setupViewPager() {
        PagerViewAdapter viewPagerAdapter = new PagerViewAdapter(getSupportFragmentManager());
        viewPagerAdapter.addFrag(new FragmentFiles(this), "Home");
        viewPagerAdapter.addFrag(new FragmentTools(this), "Recent");
        viewPagerAdapter.addFrag(new FragmentFavorite(this), "Favorite");
        viewPagerAdapter.addFrag(new FragmentSetting(this), "Settings");

        viewPager.setAdapter(viewPagerAdapter);
        viewPager.addOnPageChangeListener(this);
        viewPager.setOffscreenPageLimit(4);
        viewPager.setCurrentItem(0);
    }

    private void setupToolbar() {
        mainToolbar = findViewById(R.id.toolbar_main);
        setSupportActionBar(mainToolbar);
        if (getSupportActionBar() != null) {
            Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);
            getSupportActionBar().setDisplayShowHomeEnabled(false);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        mainToolbar.setVisibility(View.GONE);
    }

    private void initializeViews() {
        viewPager = findViewById(R.id.viewpager_main);
        ivSearch = findViewById(R.id.iv_search);
        ivSearch.setOnClickListener(this);
        toolbarTitleTextView = findViewById(R.id.tv_name);

        // Modern bottom bar views
        btnHomeTab         = findViewById(R.id.btnHomeTab);
        btnRecentTab       = findViewById(R.id.btnRecentTab);
        btnFavoriteTab     = findViewById(R.id.btnFavoriteTab);
        btnSettingsTab     = findViewById(R.id.btnSettingsTab);

        imgButton_home     = findViewById(R.id.imgButton_home);
        imgButton_recent   = findViewById(R.id.imgButton_recent);
        imgButton_favorite = findViewById(R.id.imgButton_favorite);
        imgButton_settings = findViewById(R.id.imgButton_settings);

        tvButton_home      = findViewById(R.id.tvButton_home);
        tvButton_recent    = findViewById(R.id.tvButton_recent);
        tvButton_favorite  = findViewById(R.id.tvButton_favorite);
        tvButton_settings  = findViewById(R.id.tvButton_settings);

        vIndicator_home     = findViewById(R.id.vIndicator_home);
        vIndicator_recent   = findViewById(R.id.vIndicator_recent);
        vIndicator_favorite = findViewById(R.id.vIndicator_favorite);
        vIndicator_settings = findViewById(R.id.vIndicator_settings);

        // Legacy bottom bar views (null-safe fallback)
        btnFilesTab        = findViewById(R.id.btnFilesTab);
        btnToolsTab        = findViewById(R.id.btnToolsTab);
        imgButton_files    = findViewById(R.id.imgButton_files);
        imgButton_tools    = findViewById(R.id.imgButton_tools);
        fl_circle_bg_tools = findViewById(R.id.fl_circle_bg_tools);
        tvButton_files     = findViewById(R.id.tvButton_files);
        tvButton_tools     = findViewById(R.id.tvButton_tools);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu_act_main, menu);
        mainMenu = menu;
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.item_search) {
            if (Utils.checkPermission(this)) {
                Intent intentSearch = new Intent(this, SearchDocumentActivity.class);
                startActivity(intentSearch);
            } else {
                Toast.makeText(this, "Need Permission!", Toast.LENGTH_SHORT).show();
            }
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onClick(View v) {
        int idView = v.getId();
        if (idView == R.id.iv_search) {
            if (Utils.checkPermission(this)) {
                Intent intentSearch = new Intent(this, SearchDocumentActivity.class);
                startActivity(intentSearch);
            } else {
                Toast.makeText(this, "Need Permission!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    public void onPageScrolled(int position, float positionOffset, int positionOffsetPixels) {

    }

    @Override
    public void onPageSelected(int position) {
        updateTabSelection(position);
        mainToolbar.setVisibility(View.GONE);
        toolbarTitleTextView.setVisibility(View.GONE);
        ivSearch.setVisibility(View.GONE);
        if (getSupportActionBar() != null) {
            Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(false);
        }
    }

    @Override
    public void onPageScrollStateChanged(int state) {

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == Constants.REQUEST_CODE_FILE_PICKER) {
            if (resultCode == RESULT_OK && data != null) {
                Uri selectedUri = data.getData();
                new ImportFileTask(this, selectedUri).executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
            }
        }
    }

    public static class ImportFileTask extends AsyncTask<Void, Void, Void> {
        WeakReference<MainActivity> weakReference;
        Intent intent;
        Uri intentData;

        public ImportFileTask(MainActivity activity, Uri uri) {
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