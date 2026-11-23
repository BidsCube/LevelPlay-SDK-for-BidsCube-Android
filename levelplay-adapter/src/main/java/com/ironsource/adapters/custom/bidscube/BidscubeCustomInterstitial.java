package com.ironsource.adapters.custom.bidscube;

import android.app.Activity;
import android.content.Context;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.interfaces.AdCallback;
import com.ironsource.mediationsdk.adunit.adapter.BaseInterstitial;
import com.ironsource.mediationsdk.adunit.adapter.listener.InterstitialAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Load does not request a creative. SDK 1.2.12 has no preload API
 * ({@code get*AdView} renders immediately), so the only SSP request happens in {@link #showAd}.
 * Default format is interstitial video. Set instance param {@code interstitial_format=image}
 * for a static image interstitial.
 */
public class BidscubeCustomInterstitial extends BaseInterstitial<BidscubeCustomAdapter> {

    @Nullable private volatile String readyPlacementId;
    private volatile boolean imageFormat;

    public BidscubeCustomInterstitial(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull InterstitialAdListener listener) {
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

        readyPlacementId = placementId;
        imageFormat = params.imageInterstitial;
        BidscubeLevelPlayState.runOnMain(listener::onAdLoadSuccess);
    }

    @Override
    public boolean isAdAvailable(@NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        return params.placementId != null && params.placementId.equals(readyPlacementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull InterstitialAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!placementId.equals(readyPlacementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Interstitial ad is not ready");
            return;
        }
        readyPlacementId = null;
        boolean showImage = params.imageInterstitial || imageFormat;

        try {
            BidscubeLevelPlayTelevision.applyPolicy(activity, params.videoFullscreenPolicy, false);
            BidscubeSDK.setActivity(activity);
            AdCallback callback = new ShowCallback(listener);
            if (showImage) {
                BidscubeSDK.showImageAd(placementId, callback);
            } else {
                BidscubeSDK.showInterstitialVideoAd(placementId, callback);
            }
        } catch (Throwable throwable) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        readyPlacementId = null;
    }

    private static final class ShowCallback implements AdCallback {
        private final InterstitialAdListener listener;

        private ShowCallback(InterstitialAdListener listener) {
            this.listener = listener;
        }

        @Override
        public void onAdLoading(String placementId) {
        }

        @Override
        public void onAdLoaded(String placementId) {
        }

        @Override
        public void onAdDisplayed(String placementId) {
            BidscubeLevelPlayState.runOnMain(listener::onAdOpened);
        }

        @Override
        public void onAdClicked(String placementId) {
            BidscubeLevelPlayState.runOnMain(listener::onAdClicked);
        }

        @Override
        public void onAdClosed(String placementId) {
            BidscubeLevelPlayState.runOnMain(listener::onAdClosed);
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            BidscubeLevelPlayState.runOnMain(() ->
                    listener.onAdShowFailed(BidscubeLevelPlayErrors.errorCode(errorCode), errorMessage)
            );
        }
    }
}
