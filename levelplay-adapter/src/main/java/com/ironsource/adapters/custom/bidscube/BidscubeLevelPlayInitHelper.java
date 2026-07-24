package com.ironsource.adapters.custom.bidscube;

import android.content.Context;
import android.util.Log;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;

import org.jetbrains.annotations.NotNull;

final class BidscubeLevelPlayInitHelper {

    private static final String TAG = "BidscubeLevelPlay";

    private BidscubeLevelPlayInitHelper() {
    }

    static void ensureInitialized(@NotNull Context context, @NotNull AdData adData) {
        if (BidscubeSDK.isInitialized()) {
            return;
        }
        BidscubeLevelPlayServerParams params = BidscubeLevelPlayServerParams.from(adData);
        SDKConfig config = new SDKConfig.Builder(context.getApplicationContext())
                .enableLogging(false)
                .enableDebugMode(false)
                .defaultAdTimeout(30000)
                .defaultAdPosition("UNKNOWN")
                .build();
        Log.i(TAG, "Initializing BidscubeSDK from LevelPlay adapter (fallback config). Prefer host app init when possible.");
        if (params.hasReservedOpenRtbParams
                || params.requestAuthority != null
                || params.sspHost != null
                || params.statsAuthority != null) {
            Log.d(TAG, "Reserved / future server params present on init AdData; not applied in this SDK version.");
        }
        BidscubeSDK.initialize(context.getApplicationContext(), config);
    }
}
