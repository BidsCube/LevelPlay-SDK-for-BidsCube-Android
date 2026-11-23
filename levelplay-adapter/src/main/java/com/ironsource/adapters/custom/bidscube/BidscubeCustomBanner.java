package com.ironsource.adapters.custom.bidscube;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.interfaces.AdCallback;
import com.ironsource.mediationsdk.ISBannerSize;
import com.ironsource.mediationsdk.adunit.adapter.BaseBanner;
import com.ironsource.mediationsdk.adunit.adapter.listener.BannerAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;

public class BidscubeCustomBanner extends BaseBanner<BidscubeCustomAdapter> {

    private View loadedView;

    public BidscubeCustomBanner(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull ISBannerSize bannerSize, @NotNull BannerAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!BidscubeSDK.isInitialized()) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK is not initialized");
            return;
        }

        releaseLoadedView();
        BannerLoadCallback callback = new BannerLoadCallback(listener, activity, bannerSize, this);
        try {
            BidscubeSDK.setActivity(activity);
            View adView = BidscubeSDK.getImageAdView(placementId, callback);
            BidscubeLevelPlayTelevision.prepareBanner(activity, adView);
            callback.attachView(adView);
        } catch (Throwable throwable) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        releaseLoadedView();
    }

    void holdView(View view) {
        loadedView = view;
    }

    private void releaseLoadedView() {
        View view = loadedView;
        loadedView = null;
        BidscubeLevelPlayState.releaseAdView(view);
    }

    private static final class BannerLoadCallback implements AdCallback {
        private final BannerAdListener listener;
        private final Activity activity;
        private final ISBannerSize bannerSize;
        private final BidscubeCustomBanner owner;
        private volatile boolean didLoad;
        private volatile boolean loadFinished;
        private volatile boolean opened;
        private volatile boolean pendingOpened;
        private volatile View adView;

        private BannerLoadCallback(BannerAdListener listener, Activity activity, ISBannerSize bannerSize, BidscubeCustomBanner owner) {
            this.listener = listener;
            this.activity = activity;
            this.bannerSize = bannerSize;
            this.owner = owner;
        }

        void attachView(View view) {
            this.adView = view;
            owner.holdView(view);
            maybeDispatchLoaded();
        }

        private void maybeDispatchLoaded() {
            if (loadFinished || !didLoad || adView == null) {
                return;
            }
            loadFinished = true;
            final View view = adView;
            view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    noteDisplayed();
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                }
            });
            if (view.isAttachedToWindow()) {
                pendingOpened = true;
            }
            final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(resolveWidth(), resolveHeight());
            params.gravity = Gravity.CENTER;
            BidscubeLevelPlayState.runOnMain(() -> {
                listener.onAdLoadSuccess(view, params);
                dispatchOpened();
            });
        }

        private void noteDisplayed() {
            pendingOpened = true;
            dispatchOpened();
        }

        private void dispatchOpened() {
            if (!loadFinished || !pendingOpened) {
                return;
            }
            synchronized (this) {
                if (opened) {
                    return;
                }
                opened = true;
            }
            BidscubeLevelPlayState.runOnMain(listener::onAdOpened);
        }

        private int resolveWidth() {
            String description = bannerSize.getDescription();
            if ("RECTANGLE".equalsIgnoreCase(description)) {
                return dp(300);
            }
            return dp(320);
        }

        private int resolveHeight() {
            String description = bannerSize.getDescription();
            if ("LARGE".equalsIgnoreCase(description)) {
                return dp(90);
            }
            if ("RECTANGLE".equalsIgnoreCase(description)) {
                return dp(250);
            }
            if ("SMART".equalsIgnoreCase(description)) {
                int screenWidth = activity.getResources().getConfiguration().screenWidthDp;
                return dp(screenWidth > 720 ? 90 : 50);
            }
            return dp(50);
        }

        private int dp(int value) {
            float density = activity.getResources().getDisplayMetrics().density;
            return (int) (value * density + 0.5f);
        }

        @Override
        public void onAdLoading(String placementId) {
        }

        @Override
        public void onAdLoaded(String placementId) {
            didLoad = true;
            maybeDispatchLoaded();
        }

        @Override
        public void onAdDisplayed(String placementId) {
            noteDisplayed();
        }

        @Override
        public void onAdClicked(String placementId) {
            if (loadFinished) {
                BidscubeLevelPlayState.runOnMain(listener::onAdClicked);
            }
        }

        @Override
        public void onAdClosed(String placementId) {
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            if (loadFinished) {
                return;
            }
            loadFinished = true;
            BidscubeLevelPlayState.runOnMain(() ->
                    listener.onAdLoadFailed(
                            BidscubeLevelPlayErrors.loadErrorType(errorCode, errorMessage),
                            BidscubeLevelPlayErrors.errorCode(errorCode),
                            errorMessage
                    )
            );
        }
    }
}
