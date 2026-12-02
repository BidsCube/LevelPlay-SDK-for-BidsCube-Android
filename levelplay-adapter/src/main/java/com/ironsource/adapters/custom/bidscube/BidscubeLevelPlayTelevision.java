package com.ironsource.adapters.custom.bidscube;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.Log;
import android.view.View;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.video.VideoUiDefaults;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * LevelPlay entry to the SDK Android TV contract ({@code FullscreenPolicy.AUTO}).
 * D-pad focus for the banner root lives here because {@code BannerViewFactory} keeps its
 * focus helper private in core 1.2.13. Skip, reward, and Back stay inside the SDK.
 */
final class BidscubeLevelPlayTelevision {

    private static final String TAG = "BidscubeLevelPlay";

    private BidscubeLevelPlayTelevision() {
    }

    /**
     * @param applyDefaultAuto when this adapter is initializing the SDK and the dashboard
     *                         did not send a policy, match the SDK default {@code AUTO}.
     */
    static void applyPolicy(@NotNull Context context, @Nullable VideoUiDefaults.FullscreenPolicy policy, boolean applyDefaultAuto) {
        if (policy != null) {
            BidscubeSDK.setVideoFullscreenPolicy(policy);
        } else if (applyDefaultAuto) {
            BidscubeSDK.setVideoFullscreenPolicy(VideoUiDefaults.FullscreenPolicy.AUTO);
        }
        if (VideoUiDefaults.isTelevision(context)) {
            Log.i(TAG, "Android TV detected; video fullscreen policy=" + BidscubeSDK.getVideoFullscreenPolicy());
        }
    }

    static void prepareBanner(@NotNull Context context, @Nullable View view) {
        try {
            if (view == null || !VideoUiDefaults.isTelevision(context)) {
                return;
            }
            view.setFocusable(true);
            view.setFocusableInTouchMode(true);
            GradientDrawable focused = new GradientDrawable();
            focused.setColor(Color.TRANSPARENT);
            focused.setStroke(
                    (int) (3 * context.getResources().getDisplayMetrics().density + 0.5f),
                    Color.WHITE);
            GradientDrawable normal = new GradientDrawable();
            normal.setColor(Color.TRANSPARENT);
            StateListDrawable states = new StateListDrawable();
            states.addState(new int[]{android.R.attr.state_focused}, focused);
            states.addState(new int[]{}, normal);
            view.setForeground(states);
        } catch (Throwable ignored) {
        }
    }
}
