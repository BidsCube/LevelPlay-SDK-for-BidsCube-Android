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
    private BannerLoadCallback activeCallback;

    public BidscubeCustomBanner(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull ISBannerSize bannerSize, @NotNull BannerAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            BidscubeLevelPlayState.runOnMain(() ->
                    listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId"));
            return;
        }

        releaseLoadedView();
        BannerLoadCallback callback = new BannerLoadCallback(listener, activity, bannerSize, this);
        activeCallback = callback;
        BidscubeLevelPlayInitHelper.whenSdkReady(activity, adData, () -> {
            try {
                View adView = BidscubeSDK.getImageAdView(placementId, callback);
                BidscubeLevelPlayTelevision.prepareBanner(activity, adView);
                callback.attachView(adView);
            } catch (Throwable throwable) {
                BidscubeLevelPlayState.runOnMain(() ->
                        listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage()));
            }
        }, () -> BidscubeLevelPlayState.runOnMain(() ->
                listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK is not initialized")));
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        if (activeCallback != null) {
            activeCallback.clear();
            activeCallback = null;
        }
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
        private BannerAdListener listener;
        private Activity activity;
        private final ISBannerSize bannerSize;
        private final BidscubeCustomBanner owner;
        private volatile boolean released;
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

        void clear() {
            released = true;
            listener = null;
            activity = null;
            adView = null;
        }

        void attachView(View view) {
            this.adView = view;
            owner.holdView(view);
            maybeDispatchLoaded();
        }

        private void maybeDispatchLoaded() {
            if (released || loadFinished || !didLoad || adView == null || listener == null || activity == null) {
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
            BannerAdListener current = listener;
            if (current == null) {
                return;
            }
            BidscubeLevelPlayState.runOnMain(() -> {
                current.onAdLoadSuccess(view, params);
                dispatchOpened();
            });
        }

        private void noteDisplayed() {
            pendingOpened = true;
            dispatchOpened();
        }

        private void dispatchOpened() {
            if (released || !loadFinished || !pendingOpened) {
                return;
            }
            BannerAdListener current = listener;
            synchronized (this) {
                if (opened || current == null) {
                    return;
                }
                opened = true;
            }
            BidscubeLevelPlayState.runOnMain(current::onAdOpened);
        }

        private int resolveWidth() {
            if (activity == null) {
                return 0;
            }
            String description = bannerSize.getDescription();
            if ("RECTANGLE".equalsIgnoreCase(description)) {
                return dp(300);
            }
            return dp(320);
        }

        private int resolveHeight() {
            if (activity == null) {
                return 0;
            }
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
            if (activity == null) {
                return value;
            }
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
            BannerAdListener current = listener;
            if (!released && loadFinished && current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdClicked);
            }
        }

        @Override
        public void onAdClosed(String placementId) {
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            if (released || loadFinished) {
                return;
            }
            loadFinished = true;
            BannerAdListener current = listener;
            if (current == null) {
                return;
            }
            BidscubeLevelPlayState.runOnMain(() ->
                    current.onAdLoadFailed(
                            BidscubeLevelPlayErrors.loadErrorType(errorCode, errorMessage),
                            BidscubeLevelPlayErrors.errorCode(errorCode),
                            errorMessage
                    )
            );
        }
    }
}
