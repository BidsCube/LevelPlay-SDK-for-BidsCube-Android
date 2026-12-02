package com.ironsource.adapters.custom.bidscube;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebView;

import com.bidscube.sdk.view.BannerViewFactory;

final class BidscubeLevelPlayState {

    private BidscubeLevelPlayState() {
    }

    static void runOnMain(Runnable runnable) {
        Looper main = mainLooperOrNull();
        if (main == null || Looper.myLooper() == main) {
            runnable.run();
            return;
        }
        new Handler(main).post(runnable);
    }

    static void releaseAdView(View view) {
        if (view == null) {
            return;
        }
        runOnMain(() -> {
            destroyTree(view);
            ViewParent parent = view.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(view);
            }
        });
    }

    private static void destroyTree(View view) {
        if (view instanceof WebView) {
            BannerViewFactory.destroyBanner((WebView) view);
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                destroyTree(group.getChildAt(i));
            }
            group.removeAllViews();
        }
    }

    private static Looper mainLooperOrNull() {
        try {
            return Looper.getMainLooper();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
