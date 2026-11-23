package com.ironsource.adapters.custom.bidscube;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebView;

final class BidscubeLevelPlayState {

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private BidscubeLevelPlayState() {
    }

    static void runOnMain(Runnable runnable) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runnable.run();
        } else {
            MAIN_HANDLER.post(runnable);
        }
    }

    static void releaseAdView(View view) {
        if (view == null) {
            return;
        }
        runOnMain(() -> {
            ViewParent parent = view.getParent();
            if (parent instanceof ViewGroup) {
                ((ViewGroup) parent).removeView(view);
            }
            destroyWebViews(view);
        });
    }

    private static void destroyWebViews(View view) {
        if (view instanceof WebView) {
            WebView webView = (WebView) view;
            webView.stopLoading();
            webView.loadUrl("about:blank");
            webView.setWebViewClient(null);
            webView.destroy();
            return;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                destroyWebViews(group.getChildAt(i));
            }
            group.removeAllViews();
        }
    }
}
