package com.arkay.gkinhindi.ui.activities;

import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AlphaAnimation;
import android.view.animation.AnimationSet;
import android.view.animation.TranslateAnimation;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.viewpager2.widget.ViewPager2;

import com.arkay.gkinhindi.BuildConfig;
import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.adapter_reader.OnboardingScreenAdapter;
import com.arkay.gkinhindi.utils.AdsUtils;

import java.util.ArrayList;

public class OnBoardActivity extends AppCompatActivity {

    public AnimationSet titleAnimationSet;
    public AnimationSet descriptionAnimationSet;
    ViewPager2 onboardingViewPager;
    public OnboardingScreenAdapter onboardingAdapter;
    public final ArrayList<View> listView = new ArrayList<>();
    public LinearLayout nextButtonLayout;
    public AppCompatTextView nextButtonText;
    public View viewGuide1;
    public View viewGuide2;
    public View viewGuide3;
    public View viewFullAd1;
    public View viewFullAd2;
    public View indicator1;
    public View indicator2;
    public View indicator3;
    public int previousPagePosition;
    public AppCompatTextView titlePageOneText;
    public AppCompatTextView descriptionPageOneText;
    public AppCompatTextView titlePageTwoText;
    public AppCompatTextView descriptionPageTwoText;
    public AppCompatTextView titlePageThreeText;
    public AppCompatTextView descriptionPageThreeText;

    private final android.os.Handler autoScrollHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable autoScrollRunnable;
    private boolean isFullAd1Failed = false;
    private boolean isFullAd2Failed = false;

    public static final class ViewPagerChange extends ViewPager2.OnPageChangeCallback {
        public final OnBoardActivity activity;

        public ViewPagerChange(OnBoardActivity activity) {
            this.activity = activity;
        }

        @Override
        public void onPageSelected(int position) {
            super.onPageSelected(position);
            if (activity.onboardingViewPager == null || activity.listView.isEmpty()) return;

            position = Math.max(0, Math.min(position, activity.listView.size() - 1));
            boolean isMovingForward = position >= activity.previousPagePosition;
            activity.cancelAutoScrollTimer();
            activity.updateIndicatorAnimation(position);
            if (position > activity.previousPagePosition) {
                activity.animatePageText(position);
            }
            activity.previousPagePosition = position;

            if (activity.isAdPageDisabledOrFailed(position)) {
                int target = isMovingForward ? position + 1 : position - 1;
                target = Math.max(0, Math.min(target, activity.listView.size() - 1));
                if (target != position) {
                    activity.onboardingViewPager.setCurrentItem(target, false);
                }
            }
        }
    }

    public void startAutoScrollTimer(final int targetItem) {
        cancelAutoScrollTimer();
        autoScrollRunnable = new Runnable() {
            @Override
            public void run() {
                if (onboardingViewPager != null && !listView.isEmpty()) {
                    int clamped = Math.max(0, Math.min(targetItem, listView.size() - 1));
                    onboardingViewPager.setCurrentItem(clamped);
                }
            }
        };
        autoScrollHandler.postDelayed(autoScrollRunnable, 10000);
    }

    public void cancelAutoScrollTimer() {
        if (autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
            autoScrollRunnable = null;
        }
    }

    @Override
    protected void onDestroy() {
        cancelAutoScrollTimer();
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(
                this,
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        );
        setContentView(R.layout.activity_onboarding_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initView();
        initViewPager();
    }

    @Override
    protected void onResume() {
        super.onResume();
        com.arkay.gkinhindi.utils.AnalyticsHelper.logScreen(this, "Onboarding Screen");
    }

    private void initViewPager() {
        if (onboardingViewPager != null) {
            onboardingAdapter = new OnboardingScreenAdapter();
            onboardingAdapter.list_OnboardingScreen = this.listView;
            onboardingViewPager.setAdapter(onboardingAdapter);
            onboardingViewPager.setOffscreenPageLimit(Math.max(1, this.listView.size()));
            onboardingViewPager.setCurrentItem(0, false);
            onboardingViewPager.registerOnPageChangeCallback(new ViewPagerChange(this));
        }
    }

    private void initView() {
        onboardingViewPager = findViewById(R.id.guide_vp);
        this.nextButtonLayout = findViewById(R.id.next_layout);
        this.nextButtonText = findViewById(R.id.next_start_tv);
        LayoutInflater from = LayoutInflater.from(this);

        this.viewGuide1 = from.inflate(R.layout.layout_on_boarding1, onboardingViewPager, false);
        this.viewGuide2 = from.inflate(R.layout.layout_on_boarding2, onboardingViewPager, false);
        this.viewGuide3 = from.inflate(R.layout.layout_on_boarding3, onboardingViewPager, false);

        this.indicator1 = findViewById(R.id.v_indicator1);
        this.indicator2 = findViewById(R.id.v_indicator2);
        this.indicator3 = findViewById(R.id.v_indicator3);

        boolean fullScreenAdsEnabled = Constants.enable_all_ads && (Constants.native_onboarding_full_screen || Constants.native_onboarding_full_screen_2ID);

        // Index 0: Page 1
        if (this.viewGuide1 != null) {
            this.listView.add(this.viewGuide1);
            this.titlePageOneText = this.viewGuide1.findViewById(R.id.title_tv);
            this.descriptionPageOneText = this.viewGuide1.findViewById(R.id.subtitle_tv);
            applyTitleHighlight(this.titlePageOneText, "All-in-One", true);
        }

        // Full Screen Native Ad 1 (after Page 1) - only include when enabled
        if (fullScreenAdsEnabled) {
            this.viewFullAd1 = from.inflate(R.layout.layout_on_boarding_full_ad, onboardingViewPager, false);
            this.listView.add(this.viewFullAd1);
            android.widget.FrameLayout fullAdFrame1 = this.viewFullAd1.findViewById(R.id.full_native_ad_frame);
            View shimmer1 = this.viewFullAd1.findViewById(R.id.shimmer_full_ad);
            AdsUtils.showFullScreenNativeAd(
                    this,
                    fullAdFrame1,
                    shimmer1,
                    BuildConfig.native_onboarding_full_screen_2ID,
                    BuildConfig.native_onboarding_full_screen,
                    Constants.native_onboarding_full_screen_2ID,
                    Constants.native_onboarding_full_screen,
                    v -> navigateNext(),
                    new AdsUtils.OnNativeAdStateListener() {
                        @Override
                        public void onAdLoaded() {
                            isFullAd1Failed = false;
                        }

                        @Override
                        public void onAdFailed() {
                            isFullAd1Failed = true;
                            runOnUiThread(() -> removeAdPage(viewFullAd1));
                        }
                    }
            );
        }

        // Page 2
        if (this.viewGuide2 != null) {
            this.listView.add(this.viewGuide2);
            this.titlePageTwoText = this.viewGuide2.findViewById(R.id.title_tv2);
            this.descriptionPageTwoText = this.viewGuide2.findViewById(R.id.subtitle_tv2);
            applyTitleHighlight(this.titlePageTwoText, "Editing Tools", false);
        }

        // Full Screen Native Ad 2 (after Page 2) - only include when enabled
        if (fullScreenAdsEnabled) {
            this.viewFullAd2 = from.inflate(R.layout.layout_on_boarding_full_ad, onboardingViewPager, false);
            this.listView.add(this.viewFullAd2);
            android.widget.FrameLayout fullAdFrame2 = this.viewFullAd2.findViewById(R.id.full_native_ad_frame);
            View shimmer2 = this.viewFullAd2.findViewById(R.id.shimmer_full_ad);
            AdsUtils.showFullScreenNativeAd(
                    this,
                    fullAdFrame2,
                    shimmer2,
                    BuildConfig.native_onboarding_full_screen_2ID,
                    BuildConfig.native_onboarding_full_screen,
                    Constants.native_onboarding_full_screen_2ID,
                    Constants.native_onboarding_full_screen,
                    v -> navigateNext(),
                    new AdsUtils.OnNativeAdStateListener() {
                        @Override
                        public void onAdLoaded() {
                            isFullAd2Failed = false;
                        }

                        @Override
                        public void onAdFailed() {
                            isFullAd2Failed = true;
                            runOnUiThread(() -> removeAdPage(viewFullAd2));
                        }
                    }
            );
        }

        // Page 3
        if (this.viewGuide3 != null) {
            this.listView.add(this.viewGuide3);
            this.titlePageThreeText = this.viewGuide3.findViewById(R.id.title_tv3);
            this.descriptionPageThreeText = this.viewGuide3.findViewById(R.id.subtitle_tv3);
            applyTitleHighlight(this.titlePageThreeText, "PDF", false);
        }

        if (nextButtonLayout != null) {
            nextButtonLayout.setOnClickListener(v -> navigateNext());
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (onboardingViewPager != null && onboardingViewPager.getCurrentItem() > 0) {
                    navigatePrevious();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        android.widget.FrameLayout adContainer = findViewById(R.id.native_ad_container);
        if (adContainer != null) {
            AdsUtils.showLargeNativeAd(
                    this,
                    adContainer,
                    BuildConfig.native_onboarding_2ID,
                    BuildConfig.native_onboarding,
                    Constants.native_onboarding_2ID,
                    Constants.native_onboarding
            );
        }
    }

    private void removeAdPage(View adView) {
        if (adView == null || !listView.contains(adView)) return;
        int removeIndex = listView.indexOf(adView);
        int currentItem = onboardingViewPager != null ? onboardingViewPager.getCurrentItem() : 0;

        listView.remove(adView);
        if (onboardingAdapter != null) {
            onboardingAdapter.notifyDataSetChanged();
        }

        if (onboardingViewPager != null) {
            onboardingViewPager.setOffscreenPageLimit(Math.max(1, listView.size()));
            if (currentItem == removeIndex) {
                int newTarget = Math.max(0, Math.min(removeIndex, listView.size() - 1));
                onboardingViewPager.setCurrentItem(newTarget, false);
            } else if (currentItem > removeIndex) {
                onboardingViewPager.setCurrentItem(currentItem - 1, false);
            }
            updateIndicatorAnimation(onboardingViewPager.getCurrentItem());
        }
    }

    public boolean isAdPageDisabledOrFailed(int position) {
        if (position < 0 || position >= listView.size()) return false;
        View v = listView.get(position);
        if (v == viewFullAd1) {
            return isFullAd1Failed || !Constants.enable_all_ads || (!Constants.native_onboarding_full_screen && !Constants.native_onboarding_full_screen_2ID);
        }
        if (v == viewFullAd2) {
            return isFullAd2Failed || !Constants.enable_all_ads || (!Constants.native_onboarding_full_screen && !Constants.native_onboarding_full_screen_2ID);
        }
        return false;
    }

    public void navigateNext() {
        if (onboardingViewPager == null || listView.isEmpty()) return;
        int currentPos = onboardingViewPager.getCurrentItem();
        int lastIndex = listView.size() - 1;

        if (currentPos >= lastIndex) {
            finishOnboarding();
            return;
        }

        int nextPos = currentPos + 1;
        while (nextPos < listView.size() && isAdPageDisabledOrFailed(nextPos)) {
            nextPos++;
        }

        if (nextPos >= listView.size()) {
            finishOnboarding();
            return;
        }

        nextPos = Math.max(0, Math.min(nextPos, lastIndex));
        onboardingViewPager.setCurrentItem(nextPos, true);
    }

    public void navigatePrevious() {
        if (onboardingViewPager == null || listView.isEmpty()) return;
        int currentPos = onboardingViewPager.getCurrentItem();
        if (currentPos <= 0) return;

        int prevPos = currentPos - 1;
        while (prevPos >= 0 && isAdPageDisabledOrFailed(prevPos)) {
            prevPos--;
        }

        if (prevPos < 0) {
            prevPos = 0;
        }

        prevPos = Math.max(0, Math.min(prevPos, listView.size() - 1));
        onboardingViewPager.setCurrentItem(prevPos, true);
    }

    private void finishOnboarding() {
        PreferenceUtils.getInstance(OnBoardActivity.this)
                .setBoolean(Constants.PREF_GUIDE_COMPLETED, true);
        startActivity(new Intent(OnBoardActivity.this, MainActivity.class));
        finish();
    }

    public final void animatePageText(int position) {
        if (position < 0 || position >= listView.size()) return;
        View currentView = listView.get(position);
        if (currentView == viewGuide1) {
            animateTitleText(this.titlePageOneText);
            animateDescriptionText(this.descriptionPageOneText);
        } else if (currentView == viewGuide2) {
            animateTitleText(this.titlePageTwoText);
            animateDescriptionText(this.descriptionPageTwoText);
        } else if (currentView == viewGuide3) {
            animateTitleText(this.titlePageThreeText);
            animateDescriptionText(this.descriptionPageThreeText);
        }
    }

    public final void updateIndicatorAnimation(int position) {
        View bottomContainer = findViewById(R.id.bottom_container);
        View adContainer = findViewById(R.id.native_ad_container);

        if (position < 0 || position >= listView.size()) return;
        View currentView = listView.get(position);

        if (currentView == viewFullAd1 || currentView == viewFullAd2) {
            if (bottomContainer != null) bottomContainer.setVisibility(View.VISIBLE);
            if (adContainer != null) adContainer.setVisibility(View.GONE);
            if (nextButtonText != null) nextButtonText.setText(R.string.action_next);
            return;
        }

        if (bottomContainer != null) bottomContainer.setVisibility(View.VISIBLE);

        if (currentView == viewGuide2) {
            if (adContainer != null) adContainer.setVisibility(View.GONE);
        } else if (adContainer != null && Constants.enable_all_ads && (Constants.native_onboarding || Constants.native_onboarding_2ID)) {
            adContainer.setVisibility(View.VISIBLE);
        }

        if (currentView == viewGuide1) {
            updateIndicator(this.indicator1, true);
            updateIndicator(this.indicator2, false);
            updateIndicator(this.indicator3, false);
            if (nextButtonText != null) nextButtonText.setText(R.string.action_next);
        } else if (currentView == viewGuide2) {
            updateIndicator(this.indicator1, false);
            updateIndicator(this.indicator2, true);
            updateIndicator(this.indicator3, false);
            if (nextButtonText != null) nextButtonText.setText(R.string.action_next);
        } else if (currentView == viewGuide3) {
            updateIndicator(this.indicator1, false);
            updateIndicator(this.indicator2, false);
            updateIndicator(this.indicator3, true);
            if (nextButtonText != null) nextButtonText.setText(R.string.action_get_start);
        }
    }

    public final void animateDescriptionText(AppCompatTextView tvDes) {
        if (this.descriptionAnimationSet == null) {
            float dimensionPixelSize = (float) getResources().getDimensionPixelSize(R.dimen.dp_75);
            // if (this.H) {
            // dimensionPixelSize = -dimensionPixelSize;
            // }
            AlphaAnimation alphaAnimation = new AlphaAnimation(0.5f, 1.0f);
            TranslateAnimation translateAnimation = new TranslateAnimation(dimensionPixelSize, 0.0f, 0.0f, 0.0f);
            AnimationSet animationSet = new AnimationSet(true);
            this.descriptionAnimationSet = animationSet;
            animationSet.setDuration(350);
            AnimationSet animationSet2 = this.descriptionAnimationSet;
            if (animationSet2 != null) {
                animationSet2.addAnimation(alphaAnimation);
            }
            AnimationSet animationSet3 = this.descriptionAnimationSet;
            if (animationSet3 != null) {
                animationSet3.addAnimation(translateAnimation);
            }
            AnimationSet animationSet4 = this.descriptionAnimationSet;
            if (animationSet4 != null) {
                animationSet4.setStartOffset(50);
            }
        }
        if (tvDes != null) {
            tvDes.startAnimation(this.descriptionAnimationSet);
        }
    }

    /**
     * Highlights the target phrase (or fallback leading/trailing segment for localized strings)
     * in brand blue to match the two-tone onboarding title style.
     */
    private void applyTitleHighlight(AppCompatTextView textView, String targetPhrase, boolean highlightLeadingFallback) {
        if (textView == null || textView.getText() == null) return;
        String text = textView.getText().toString();
        if (text.isEmpty()) return;

        int start = -1;
        int end = -1;
        if (targetPhrase != null && !targetPhrase.isEmpty()) {
            int idx = text.toLowerCase(java.util.Locale.ROOT).indexOf(targetPhrase.toLowerCase(java.util.Locale.ROOT));
            if (idx >= 0) {
                start = idx;
                end = idx + targetPhrase.length();
            }
        }

        if (start < 0) {
            if (highlightLeadingFallback) {
                int firstSpace = text.indexOf(' ');
                if (firstSpace > 0) {
                    start = 0;
                    end = firstSpace;
                }
            } else {
                int firstSpace = text.indexOf(' ');
                if (firstSpace > 0 && firstSpace + 1 < text.length()) {
                    start = firstSpace + 1;
                    end = text.length();
                }
            }
        }

        if (start >= 0 && end > start && end <= text.length()) {
            SpannableString spannable = new SpannableString(text);
            int blueColor = ContextCompat.getColor(this, R.color.app_blue);
            spannable.setSpan(new ForegroundColorSpan(blueColor), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            textView.setText(spannable);
        }
    }

    public final void updateIndicator(View view, boolean selected) {
        int idResource;
        int width;
        if (view != null) {
            Resources resources = getResources();
            if (selected) {
                idResource = R.drawable.shape_blue_indicator;
                width = (int) (20 * resources.getDisplayMetrics().density);
            } else {
                idResource = R.drawable.shape_gray_indicator;
                width = (int) (6 * resources.getDisplayMetrics().density);
            }
            view.setBackground(ResourcesCompat.getDrawable(resources, idResource, null));
            ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
            if (layoutParams != null) {
                layoutParams.width = width;
            }
            view.setLayoutParams(layoutParams);
        }
    }

    public final void animateTitleText(AppCompatTextView tvTitle) {
        if (titleAnimationSet == null) {
            float dimensionPixelSize = (float) getResources().getDimensionPixelSize(R.dimen.dp_60);
            AlphaAnimation alphaAnimation = new AlphaAnimation(0.5f, 1.0f);
            TranslateAnimation translateAnimation = new TranslateAnimation(dimensionPixelSize, 0.0f, 0.0f, 0.0f);
            AnimationSet animationSet = new AnimationSet(true);
            titleAnimationSet = animationSet;
            animationSet.setDuration(350);
            AnimationSet animationSet2 = this.titleAnimationSet;
            if (animationSet2 != null) {
                animationSet2.addAnimation(alphaAnimation);
            }
            AnimationSet animationSet3 = this.titleAnimationSet;
            if (animationSet3 != null) {
                animationSet3.addAnimation(translateAnimation);
            }
        }
        if (tvTitle != null) {
            tvTitle.startAnimation(this.titleAnimationSet);
        }
    }
}