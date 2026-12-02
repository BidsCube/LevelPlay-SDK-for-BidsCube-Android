package com.ironsource.adapters.custom.bidscube;

import android.app.Activity;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

final class BidscubeLevelPlayInitHelper {

    private static final String TAG = "BidscubeLevelPlay";
    private static final long INIT_TIMEOUT_MS = 15000L;
    private static final long INIT_POLL_INTERVAL_MS = 100L;

    @Nullable private static volatile String userId;
    @Nullable private static volatile Integer gdpr;
    @Nullable private static volatile String gdprConsent;
    @Nullable private static volatile String usPrivacy;
    @Nullable private static volatile Boolean coppa;
    private static volatile boolean debugEnabled;

    private BidscubeLevelPlayInitHelper() {
    }

    static void resetForTests() {
        userId = null;
        gdpr = null;
        gdprConsent = null;
        usPrivacy = null;
        coppa = null;
        debugEnabled = false;
    }

    static void setUserId(@Nullable String value) {
        userId = isBlank(value) ? null : value.trim();
        warnIfInitialized("setUserId");
    }

    static void setConsent(
            @Nullable Integer gdprValue,
            @Nullable String gdprConsentValue,
            @Nullable String usPrivacyValue,
            @Nullable Boolean coppaValue
    ) {
        gdpr = gdprValue;
        gdprConsent = isBlank(gdprConsentValue) ? null : gdprConsentValue.trim();
        usPrivacy = isBlank(usPrivacyValue) ? null : usPrivacyValue.trim();
        coppa = coppaValue;
        warnIfInitialized("setConsent");
    }

    /** LevelPlay {@code setConsent}. Stored until {@link BidscubeSDK#initialize}. */
    static void setGdprConsentFlag(boolean consent) {
        gdpr = 1;
        gdprConsent = consent ? "1" : "0";
        warnIfInitialized("setConsent");
    }

    static void setDebugEnabled(boolean enabled) {
        debugEnabled = enabled;
        warnIfInitialized("setAdapterDebug");
    }

    static void onMetaData(@Nullable String key, @Nullable List<String> values) {
        if (key == null) {
            return;
        }
        String normalized = key.trim().toLowerCase(Locale.US);
        String value = firstValue(values);
        if ("do_not_sell".equals(normalized)) {
            usPrivacy = truthy(value) ? "1YYN" : "1YNN";
        } else if ("is_child_directed".equals(normalized)
                || "coppa".equals(normalized)
                || "is_coppa".equals(normalized)) {
            coppa = truthy(value);
        }
        warnIfInitialized("setMetaData");
    }

    @Nullable static Integer gdprForTests() {
        return gdpr;
    }

    @Nullable static String gdprConsentForTests() {
        return gdprConsent;
    }

    @Nullable static String usPrivacyForTests() {
        return usPrivacy;
    }

    @Nullable static Boolean coppaForTests() {
        return coppa;
    }

    static boolean debugForTests() {
        return debugEnabled;
    }

    /**
     * Starts SDK init when {@code context} is an {@link Activity}. Application context is deferred:
     * SDK 1.2.13 binds fullscreen dialogs to the context passed to {@code initialize} and has no
     * {@code setActivity}.
     */
    static void ensureInitialized(@NotNull Context context, @NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        BidscubeLevelPlayTelevision.applyPolicy(context, params.videoFullscreenPolicy, false);
        if (BidscubeSDK.isInitialized()) {
            Log.i(TAG, "BidscubeSDK already initialized; LevelPlay will not override videoAdsEnabled, consent, or pod settings.");
            return;
        }
        if (!(context instanceof Activity)) {
            Log.i(TAG, "Deferring BidscubeSDK.initialize until LevelPlay provides an Activity.");
            return;
        }
        initializeNow(context, params);
    }

    static void whenSdkReady(@NotNull Context context, @NotNull AdData adData, @NotNull Runnable ready, @NotNull Runnable failed) {
        ensureInitialized(context, adData);
        if (!BidscubeSDK.isInitialized() && !(context instanceof Activity)) {
            failed.run();
            return;
        }
        long startedAt = System.currentTimeMillis();
        Runnable[] poll = new Runnable[1];
        poll[0] = () -> {
            if (BidscubeSDK.isInitialized()) {
                ready.run();
            } else if (System.currentTimeMillis() - startedAt >= INIT_TIMEOUT_MS) {
                failed.run();
            } else {
                postDelayed(poll[0]);
            }
        };
        BidscubeLevelPlayState.runOnMain(poll[0]);
    }

    private static void initializeNow(@NotNull Context context, @NotNull BidscubeLevelPlayServerParams params) {
        SDKConfig.Builder builder = new SDKConfig.Builder(context)
                .enableLogging(debugEnabled)
                .enableDebugMode(debugEnabled)
                .videoAdsEnabled(true)
                .defaultAdPosition("FULL_SCREEN");
        if (userId != null) {
            builder.userId(userId);
        }
        if (gdpr != null) {
            builder.gdpr(gdpr);
        }
        if (gdprConsent != null) {
            builder.gdprConsent(gdprConsent);
        }
        if (usPrivacy != null) {
            builder.usPrivacy(usPrivacy);
        }
        if (coppa != null) {
            builder.coppa(coppa);
        }
        params.applyTo(builder);
        Log.i(TAG, "Initializing BidscubeSDK from LevelPlay adapter (videoAdsEnabled=true).");
        BidscubeSDK.initialize(context, builder.build());
        BidscubeLevelPlayTelevision.applyPolicy(context, params.videoFullscreenPolicy, params.videoFullscreenPolicy == null);
    }

    private static void postDelayed(Runnable runnable) {
        Looper main;
        try {
            main = Looper.getMainLooper();
        } catch (Throwable ignored) {
            runnable.run();
            return;
        }
        if (main == null) {
            runnable.run();
            return;
        }
        new Handler(main).postDelayed(runnable, INIT_POLL_INTERVAL_MS);
    }

    private static void warnIfInitialized(String source) {
        if (BidscubeSDK.isInitialized()) {
            Log.i(TAG, source + " ignored; BidscubeSDK is already initialized.");
        }
    }

    @Nullable
    private static String firstValue(@Nullable List<String> values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static boolean truthy(@Nullable String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.US);
        return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized);
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
