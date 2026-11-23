package com.ironsource.adapters.custom.bidscube;

import android.app.Activity;
import android.content.Context;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.interfaces.AdCallback;
import com.ironsource.mediationsdk.adunit.adapter.BaseRewardedVideo;
import com.ironsource.mediationsdk.adunit.adapter.listener.RewardedVideoAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Load does not request a creative. The only SSP request is {@link BidscubeSDK#showRewardedVideoAd}
 * inside {@link #showAd}. Reward is {@code onUserRewarded} only — never completion, skip, or close.
 */
public class BidscubeCustomRewardedVideo extends BaseRewardedVideo<BidscubeCustomAdapter> {

    @Nullable private volatile String readyPlacementId;

    public BidscubeCustomRewardedVideo(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull RewardedVideoAdListener listener) {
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
        BidscubeLevelPlayState.runOnMain(listener::onAdLoadSuccess);
    }

    @Override
    public boolean isAdAvailable(@NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        return params.placementId != null && params.placementId.equals(readyPlacementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull RewardedVideoAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!placementId.equals(readyPlacementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Rewarded ad is not ready");
            return;
        }
        readyPlacementId = null;

        try {
            BidscubeLevelPlayTelevision.applyPolicy(activity, params.videoFullscreenPolicy, false);
            BidscubeSDK.setActivity(activity);
            BidscubeSDK.showRewardedVideoAd(placementId, new ShowCallback(listener));
        } catch (Throwable throwable) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        readyPlacementId = null;
    }

    private static final class ShowCallback implements AdCallback {
        private final RewardedVideoAdListener listener;
        private boolean didReward;

        private ShowCallback(RewardedVideoAdListener listener) {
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
            BidscubeLevelPlayState.runOnMain(() -> {
                listener.onAdOpened();
                try {
                    listener.onAdVisible();
                } catch (Throwable ignored) {
                }
            });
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

        @Override
        public void onVideoAdStarted(String placementId) {
            BidscubeLevelPlayState.runOnMain(listener::onAdStarted);
        }

        @Override
        public void onVideoAdCompleted(String placementId) {
            BidscubeLevelPlayState.runOnMain(listener::onAdEnded);
        }

        @Override
        public void onUserRewarded(String placementId) {
            if (didReward) {
                return;
            }
            didReward = true;
            BidscubeLevelPlayState.runOnMain(listener::onAdRewarded);
        }
    }
}
