package com.ironsource.adapters.custom.bidscube;

import android.content.Context;
import android.util.Log;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

final class BidscubeLevelPlayInitHelper {

    private static final String TAG = "BidscubeLevelPlay";

    @Nullable private static volatile String userId;
    @Nullable private static volatile Integer gdpr;
    @Nullable private static volatile String gdprConsent;
    @Nullable private static volatile String usPrivacy;
    @Nullable private static volatile Boolean coppa;

    private BidscubeLevelPlayInitHelper() {
    }

    static void setUserId(@Nullable String value) {
        userId = isBlank(value) ? null : value.trim();
        if (BidscubeSDK.isInitialized()) {
            Log.i(TAG, "setUserId ignored; BidscubeSDK is already initialized.");
        }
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
        if (BidscubeSDK.isInitialized()) {
            Log.i(TAG, "setConsent ignored; BidscubeSDK is already initialized.");
        }
    }

    static void ensureInitialized(@NotNull Context context, @NotNull AdData adData) {
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        if (BidscubeSDK.isInitialized()) {
            Log.i(TAG, "BidscubeSDK already initialized; LevelPlay will not override videoAdsEnabled or pod settings.");
            BidscubeLevelPlayTelevision.applyPolicy(context, params.videoFullscreenPolicy, false);
            return;
        }

        SDKConfig.Builder builder = new SDKConfig.Builder(context.getApplicationContext())
                .enableLogging(false)
                .enableDebugMode(false)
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
        BidscubeSDK.initialize(context.getApplicationContext(), builder.build());
        BidscubeLevelPlayTelevision.applyPolicy(context, params.videoFullscreenPolicy, true);
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
