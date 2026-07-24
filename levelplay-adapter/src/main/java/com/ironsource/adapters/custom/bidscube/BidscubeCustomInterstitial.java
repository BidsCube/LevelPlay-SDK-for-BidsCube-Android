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

public class BidscubeCustomInterstitial extends BaseInterstitial<BidscubeCustomAdapter> {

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

        try {
            // Static/image interstitial (this release). Availability precheck; show may request again.
            BidscubeSDK.getImageAdView(placementId, new AdCallback() {
                private boolean finished;

                @Override
                public void onAdLoading(String placementId) {
                }

                @Override
                public void onAdLoaded(String placementId) {
                    if (finished) return;
                    finished = true;
                    BidscubeLevelPlayState.loadedInterstitialPlacements.add(placementId);
                    BidscubeLevelPlayState.runOnMain(listener::onAdLoadSuccess);
                }

                @Override
                public void onAdDisplayed(String placementId) {
                }

                @Override
                public void onAdClicked(String placementId) {
                }

                @Override
                public void onAdClosed(String placementId) {
                }

                @Override
                public void onAdFailed(String placementId, int errorCode, String errorMessage) {
                    if (finished) return;
                    finished = true;
                    BidscubeLevelPlayState.loadedInterstitialPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(() ->
                            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL, errorCode != 0 ? errorCode : AdapterErrors.ADAPTER_ERROR_INTERNAL, errorMessage)
                    );
                }
            });
        } catch (Throwable throwable) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public boolean isAdAvailable(@NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        return params.placementId != null && BidscubeLevelPlayState.loadedInterstitialPlacements.contains(params.placementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull InterstitialAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!BidscubeLevelPlayState.loadedInterstitialPlacements.contains(placementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Interstitial ad is not ready");
            return;
        }

        try {
            BidscubeSDK.setActivity(activity);
            BidscubeSDK.showImageAd(placementId, new AdCallback() {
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
                    BidscubeLevelPlayState.loadedInterstitialPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(listener::onAdClosed);
                }

                @Override
                public void onAdFailed(String placementId, int errorCode, String errorMessage) {
                    BidscubeLevelPlayState.loadedInterstitialPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(() ->
                            listener.onAdShowFailed(errorCode != 0 ? errorCode : AdapterErrors.ADAPTER_ERROR_INTERNAL, errorMessage)
                    );
                }
            });
        } catch (Throwable throwable) {
            BidscubeLevelPlayState.loadedInterstitialPlacements.remove(placementId);
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        if (params.placementId != null) {
            BidscubeLevelPlayState.loadedInterstitialPlacements.remove(params.placementId);
        }
    }
}
