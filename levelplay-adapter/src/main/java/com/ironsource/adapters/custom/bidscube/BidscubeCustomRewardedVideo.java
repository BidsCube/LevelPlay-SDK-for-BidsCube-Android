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

public class BidscubeCustomRewardedVideo extends BaseRewardedVideo<BidscubeCustomAdapter> {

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

        try {
            // Availability precheck; render may run again on show (see docs/LEVELPLAY_MEDIATION.md).
            BidscubeSDK.getVideoAdView(placementId, new AdCallback() {
                private boolean finished;

                @Override
                public void onAdLoading(String placementId) {
                }

                @Override
                public void onAdLoaded(String placementId) {
                    if (finished) return;
                    finished = true;
                    BidscubeLevelPlayState.loadedRewardedPlacements.add(placementId);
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
                    BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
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
        return params.placementId != null && BidscubeLevelPlayState.loadedRewardedPlacements.contains(params.placementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull RewardedVideoAdListener listener) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        String placementId = params.placementId;
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!BidscubeLevelPlayState.loadedRewardedPlacements.contains(placementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Rewarded ad is not ready");
            return;
        }

        final BidscubeRewardedRewardGuard rewardGuard = new BidscubeRewardedRewardGuard();

        try {
            BidscubeSDK.setActivity(activity);
            BidscubeSDK.showVideoAd(placementId, new AdCallback() {
                @Override
                public void onAdLoading(String placementId) {
                }

                @Override
                public void onAdLoaded(String placementId) {
                }

                @Override
                public void onAdDisplayed(String placementId) {
                    BidscubeLevelPlayState.runOnMain(listener::onAdOpened);
                    BidscubeLevelPlayState.runOnMain(() -> {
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
                    rewardGuard.onAdClosedBeforeCompletion();
                    BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(listener::onAdClosed);
                }

                @Override
                public void onAdFailed(String placementId, int errorCode, String errorMessage) {
                    rewardGuard.onShowFailed();
                    BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(() ->
                            listener.onAdShowFailed(errorCode != 0 ? errorCode : AdapterErrors.ADAPTER_ERROR_INTERNAL, errorMessage)
                    );
                }

                @Override
                public void onVideoAdStarted(String placementId) {
                    BidscubeLevelPlayState.runOnMain(listener::onAdStarted);
                }

                @Override
                public void onVideoAdCompleted(String placementId) {
                    rewardGuard.onVideoCompleted();
                    BidscubeLevelPlayState.runOnMain(listener::onAdEnded);
                    rewardGuard.maybeReward(listener);
                }

                @Override
                public void onVideoAdSkipped(String placementId) {
                    rewardGuard.onVideoSkipped();
                }
            });
        } catch (Throwable throwable) {
            rewardGuard.onShowFailed();
            BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        if (params.placementId != null) {
            BidscubeLevelPlayState.loadedRewardedPlacements.remove(params.placementId);
        }
    }
}
