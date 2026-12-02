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
    @Nullable private ShowCallback activeCallback;

    public BidscubeCustomRewardedVideo(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull RewardedVideoAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            BidscubeLevelPlayState.runOnMain(() ->
                    listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId"));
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
        ShowCallback callback = new ShowCallback(listener);
        activeCallback = callback;
        BidscubeLevelPlayInitHelper.whenSdkReady(activity, adData, () -> {
            try {
                BidscubeLevelPlayTelevision.applyPolicy(activity, params.videoFullscreenPolicy, false);
                BidscubeSDK.showRewardedVideoAd(placementId, callback);
            } catch (Throwable throwable) {
                BidscubeLevelPlayState.runOnMain(() ->
                        listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage()));
            }
        }, () -> BidscubeLevelPlayState.runOnMain(() ->
                listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK is not initialized")));
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        readyPlacementId = null;
        if (activeCallback != null) {
            activeCallback.clear();
            activeCallback = null;
        }
    }

    static final class ShowCallback implements AdCallback {
        @Nullable private RewardedVideoAdListener listener;
        private boolean didReward;

        ShowCallback(RewardedVideoAdListener listener) {
            this.listener = listener;
        }

        void clear() {
            listener = null;
        }

        @Override
        public void onAdLoading(String placementId) {
        }

        @Override
        public void onAdLoaded(String placementId) {
        }

        @Override
        public void onAdDisplayed(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current == null) {
                return;
            }
            BidscubeLevelPlayState.runOnMain(() -> {
                current.onAdOpened();
                try {
                    current.onAdVisible();
                } catch (Throwable ignored) {
                }
            });
        }

        @Override
        public void onAdClicked(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdClicked);
            }
        }

        @Override
        public void onAdClosed(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdClosed);
            }
        }

        @Override
        public void onAdFailed(String placementId, int errorCode, String errorMessage) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(() ->
                        current.onAdShowFailed(BidscubeLevelPlayErrors.errorCode(errorCode), errorMessage));
            }
        }

        @Override
        public void onVideoAdStarted(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdStarted);
            }
        }

        @Override
        public void onVideoAdCompleted(String placementId) {
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdEnded);
            }
        }

        @Override
        public void onVideoAdSkipped(String placementId) {
            // Skip never grants a reward.
        }

        @Override
        public void onUserRewarded(String placementId) {
            if (didReward) {
                return;
            }
            didReward = true;
            RewardedVideoAdListener current = listener;
            if (current != null) {
                BidscubeLevelPlayState.runOnMain(current::onAdRewarded);
            }
        }
    }
}
