package com.ironsource.adapters.custom.bidscube;

import android.util.Log;

import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Parses LevelPlay custom-network instance / server parameters for Bidscube.
 * OpenRTB-related keys are reserved until native SDK response parsing exists.
 */
final class BidscubeLevelPlayServerParams {

    private static final String TAG = "BidscubeLevelPlay";

    static final String KEY_PLACEMENT = "placementId";
    static final String KEY_REQUEST_AUTHORITY = "request_authority";
    static final String KEY_SSP_HOST = "ssp_host";
    static final String KEY_STATS_AUTHORITY = "stats_authority";
    static final String KEY_OPENRTB_POD_METADATA = "openrtb_pod_metadata_enabled";
    static final String KEY_VIDEO_POD_DURATION_VALIDATION = "video_pod_duration_validation_mode";
    static final String KEY_VIDEO_POD_SKIP_POLICY = "video_pod_skip_policy";
    static final String KEY_VIDEO_POD_CONTINUE_ON_SLOT_ERROR = "video_pod_continue_on_slot_error";
    static final String KEY_VIDEO_POD_SHOW_COUNTER = "video_pod_show_counter";

    @Nullable final String placementId;
    @Nullable final String requestAuthority;
    @Nullable final String sspHost;
    @Nullable final String statsAuthority;
    final boolean hasReservedOpenRtbParams;

    private BidscubeLevelPlayServerParams(
            @Nullable String placementId,
            @Nullable String requestAuthority,
            @Nullable String sspHost,
            @Nullable String statsAuthority,
            boolean hasReservedOpenRtbParams
    ) {
        this.placementId = placementId;
        this.requestAuthority = requestAuthority;
        this.sspHost = sspHost;
        this.statsAuthority = statsAuthority;
        this.hasReservedOpenRtbParams = hasReservedOpenRtbParams;
    }

    @NotNull
    static BidscubeLevelPlayServerParams from(@NotNull AdData adData) {
        String placementId = firstNonEmpty(
                adData.getString(KEY_PLACEMENT),
                adData.getString("placement_id")
        );
        String requestAuthority = adData.getString(KEY_REQUEST_AUTHORITY);
        String sspHost = adData.getString(KEY_SSP_HOST);
        String statsAuthority = adData.getString(KEY_STATS_AUTHORITY);

        boolean openRtb = hasAny(
                adData.getString(KEY_OPENRTB_POD_METADATA),
                adData.getString(KEY_VIDEO_POD_DURATION_VALIDATION),
                adData.getString(KEY_VIDEO_POD_SKIP_POLICY),
                adData.getString(KEY_VIDEO_POD_CONTINUE_ON_SLOT_ERROR),
                adData.getString(KEY_VIDEO_POD_SHOW_COUNTER)
        );

        if (openRtb) {
            Log.w(TAG, "OpenRTB server parameters are reserved; native OpenRTB 2.6 response parsing is not implemented yet.");
        }
        if (!isEmpty(requestAuthority) || !isEmpty(sspHost) || !isEmpty(statsAuthority)) {
            Log.w(TAG, "request_authority / ssp_host / stats_authority are parsed but not applied yet; SDK uses built-in SSP endpoints.");
        }

        return new BidscubeLevelPlayServerParams(
                placementId,
                requestAuthority,
                sspHost,
                statsAuthority,
                openRtb
        );
    }

    @Nullable
    private static String firstNonEmpty(@Nullable String a, @Nullable String b) {
        if (!isEmpty(a)) return a;
        if (!isEmpty(b)) return b;
        return null;
    }

    private static boolean hasAny(@Nullable String... values) {
        for (String value : values) {
            if (!isEmpty(value)) return true;
        }
        return false;
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
