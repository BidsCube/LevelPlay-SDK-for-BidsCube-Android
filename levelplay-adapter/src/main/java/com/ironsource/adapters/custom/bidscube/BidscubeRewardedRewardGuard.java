package com.ironsource.adapters.custom.bidscube;

import com.ironsource.mediationsdk.adunit.adapter.listener.RewardedVideoAdListener;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Ensures {@link RewardedVideoAdListener#onAdRewarded()} fires at most once per show,
 * only after video completion, and not on load/display failure, skip, or early close.
 */
final class BidscubeRewardedRewardGuard {

    private boolean videoCompleted;
    private boolean didReward;
    private boolean invalidated;

    void onVideoCompleted() {
        videoCompleted = true;
    }

    void onVideoSkipped() {
        invalidated = true;
    }

    void onShowFailed() {
        invalidated = true;
    }

    void onAdClosedBeforeCompletion() {
        invalidated = true;
    }

    void maybeReward(@Nullable RewardedVideoAdListener listener) {
        if (listener == null || invalidated || didReward || !videoCompleted) {
            return;
        }
        didReward = true;
        BidscubeLevelPlayState.runOnMain(listener::onAdRewarded);
    }
}
