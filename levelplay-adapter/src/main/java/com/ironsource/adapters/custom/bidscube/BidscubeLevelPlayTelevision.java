package com.ironsource.adapters.custom.bidscube;

import android.content.Context;
import android.util.Log;
import android.view.View;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.video.VideoUiDefaults;
import com.bidscube.sdk.view.BannerViewFactory;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * LevelPlay entry to the SDK Android TV contract ({@code FullscreenPolicy.AUTO}, D-pad focus).
 * Video skip / reward / Back behavior stays inside the SDK.
 */
final class BidscubeLevelPlayTelevision {

    private static final String TAG = "BidscubeLevelPlay";

    private BidscubeLevelPlayTelevision() {
    }

    /**
     * @param adapterInitializedSdk when this adapter just called {@code initialize} and the dashboard
     *                              did not send a policy, match the SDK default {@code AUTO}
     *                              (TV always fullscreen, phone follows position).
     */
    static void applyPolicy(@NotNull Context context, @Nullable VideoUiDefaults.FullscreenPolicy policy, boolean adapterInitializedSdk) {
        if (policy != null) {
            BidscubeSDK.setVideoFullscreenPolicy(policy);
        } else if (adapterInitializedSdk) {
            BidscubeSDK.setVideoFullscreenPolicy(VideoUiDefaults.FullscreenPolicy.AUTO);
        }
        if (VideoUiDefaults.isTelevision(context)) {
            Log.i(TAG, "Android TV detected; video fullscreen policy=" + BidscubeSDK.getVideoFullscreenPolicy());
        }
    }

    static void prepareBanner(@NotNull Context context, @Nullable View view) {
        BannerViewFactory.applyTelevisionFocusIfNeeded(context, view);
    }
}
