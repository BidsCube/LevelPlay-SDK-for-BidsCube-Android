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

    private static final String KEY_PLACEMENT = "placementId";

    public BidscubeCustomRewardedVideo(NetworkSettings networkSettings) {
        super(networkSettings);
    }

    @Override
    public void loadAd(@NotNull AdData adData, @NotNull Context context, @NotNull RewardedVideoAdListener listener) {
        String placementId = adData.getString(KEY_PLACEMENT);
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!BidscubeSDK.isInitialized()) {
            listener.onAdLoadFailed(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK is not initialized");
            return;
        }

        try {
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
        String placementId = adData.getString(KEY_PLACEMENT);
        return placementId != null && BidscubeLevelPlayState.loadedRewardedPlacements.contains(placementId);
    }

    @Override
    public void showAd(@NotNull AdData adData, @NotNull Activity activity, @NotNull RewardedVideoAdListener listener) {
        String placementId = adData.getString(KEY_PLACEMENT);
        if (placementId == null || placementId.isEmpty()) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, "Missing placementId");
            return;
        }
        if (!BidscubeLevelPlayState.loadedRewardedPlacements.contains(placementId)) {
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_AD_EXPIRED, "Rewarded ad is not ready");
            return;
        }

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
                    BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
                    BidscubeLevelPlayState.runOnMain(listener::onAdClosed);
                }

                @Override
                public void onAdFailed(String placementId, int errorCode, String errorMessage) {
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
                    BidscubeLevelPlayState.runOnMain(listener::onAdEnded);
                    BidscubeLevelPlayState.runOnMain(listener::onAdRewarded);
                }
            });
        } catch (Throwable throwable) {
            BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
            listener.onAdShowFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    @Override
    public void destroyAd(@NotNull AdData adData) {
        String placementId = adData.getString(KEY_PLACEMENT);
        if (placementId != null) {
            BidscubeLevelPlayState.loadedRewardedPlacements.remove(placementId);
        }
    }
}
