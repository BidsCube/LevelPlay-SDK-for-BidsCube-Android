package com.ironsource.adapters.custom.bidscube;

import android.util.Log;

import com.bidscube.sdk.config.SDKConfig;
import com.bidscube.sdk.openrtb.PodDurationValidationMode;
import com.bidscube.sdk.video.PodSkipPolicy;
import com.bidscube.sdk.video.VideoUiDefaults;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * LevelPlay custom-network instance parameters.
 * Pod keys are applied to {@link SDKConfig} when this adapter performs init.
 * {@code request_authority}, {@code ssp_host}, and {@code stats_authority} are parsed and ignored:
 * the SDK still calls its built-in SSP endpoints and does not send OpenRTB bid requests.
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
    static final String KEY_INTERSTITIAL_FORMAT = "interstitial_format";
    static final String KEY_VIDEO_FULLSCREEN_POLICY = "video_fullscreen_policy";
    static final String KEY_USER_ID = "userId";
    static final String KEY_GDPR = "gdpr";
    static final String KEY_GDPR_CONSENT = "gdpr_consent";
    static final String KEY_US_PRIVACY = "us_privacy";
    static final String KEY_COPPA = "coppa";

    static final String FORMAT_IMAGE = "image";
    static final String FORMAT_VIDEO = "video";

    @Nullable final String placementId;
    @Nullable final String requestAuthority;
    @Nullable final String sspHost;
    @Nullable final String statsAuthority;
    final boolean hasEndpointOverrides;
    final boolean imageInterstitial;
    @Nullable final VideoUiDefaults.FullscreenPolicy videoFullscreenPolicy;
    @Nullable final Boolean openRtbPodMetadataEnabled;
    @Nullable final PodDurationValidationMode videoPodDurationValidationMode;
    @Nullable final PodSkipPolicy videoPodSkipPolicy;
    @Nullable final Boolean videoPodContinueOnSlotError;
    @Nullable final Boolean videoPodShowCounter;
    @Nullable final String userId;
    @Nullable final Integer gdpr;
    @Nullable final String gdprConsent;
    @Nullable final String usPrivacy;
    @Nullable final Boolean coppa;

    private BidscubeLevelPlayServerParams(
            @Nullable String placementId,
            @Nullable String requestAuthority,
            @Nullable String sspHost,
            @Nullable String statsAuthority,
            boolean imageInterstitial,
            @Nullable VideoUiDefaults.FullscreenPolicy videoFullscreenPolicy,
            @Nullable Boolean openRtbPodMetadataEnabled,
            @Nullable PodDurationValidationMode videoPodDurationValidationMode,
            @Nullable PodSkipPolicy videoPodSkipPolicy,
            @Nullable Boolean videoPodContinueOnSlotError,
            @Nullable Boolean videoPodShowCounter,
            @Nullable String userId,
            @Nullable Integer gdpr,
            @Nullable String gdprConsent,
            @Nullable String usPrivacy,
            @Nullable Boolean coppa
    ) {
        this.placementId = placementId;
        this.requestAuthority = requestAuthority;
        this.sspHost = sspHost;
        this.statsAuthority = statsAuthority;
        this.hasEndpointOverrides = !isEmpty(requestAuthority) || !isEmpty(sspHost) || !isEmpty(statsAuthority);
        this.imageInterstitial = imageInterstitial;
        this.videoFullscreenPolicy = videoFullscreenPolicy;
        this.openRtbPodMetadataEnabled = openRtbPodMetadataEnabled;
        this.videoPodDurationValidationMode = videoPodDurationValidationMode;
        this.videoPodSkipPolicy = videoPodSkipPolicy;
        this.videoPodContinueOnSlotError = videoPodContinueOnSlotError;
        this.videoPodShowCounter = videoPodShowCounter;
        this.userId = userId;
        this.gdpr = gdpr;
        this.gdprConsent = gdprConsent;
        this.usPrivacy = usPrivacy;
        this.coppa = coppa;
    }

    @NotNull
    static BidscubeLevelPlayServerParams from(@NotNull AdData adData) {
        String placementId = firstNonEmpty(
                adData.getString(KEY_PLACEMENT),
                adData.getString("placement_id"),
                mapString(adData.getAdUnitData(), KEY_PLACEMENT),
                mapString(adData.getAdUnitData(), "placement_id")
        );
        String requestAuthority = adData.getString(KEY_REQUEST_AUTHORITY);
        String sspHost = adData.getString(KEY_SSP_HOST);
        String statsAuthority = adData.getString(KEY_STATS_AUTHORITY);
        boolean imageInterstitial = FORMAT_IMAGE.equalsIgnoreCase(trimToNull(adData.getString(KEY_INTERSTITIAL_FORMAT)));

        if (!isEmpty(requestAuthority) || !isEmpty(sspHost) || !isEmpty(statsAuthority)) {
            Log.i(TAG, "request_authority / ssp_host / stats_authority are ignored; the SDK uses its built-in SSP endpoints.");
        }

        return new BidscubeLevelPlayServerParams(
                placementId,
                requestAuthority,
                sspHost,
                statsAuthority,
                imageInterstitial,
                parseFullscreenPolicy(adData.getString(KEY_VIDEO_FULLSCREEN_POLICY)),
                parseBoolean(adData.getString(KEY_OPENRTB_POD_METADATA)),
                parseDurationMode(adData.getString(KEY_VIDEO_POD_DURATION_VALIDATION)),
                parseSkipPolicy(adData.getString(KEY_VIDEO_POD_SKIP_POLICY)),
                parseBoolean(adData.getString(KEY_VIDEO_POD_CONTINUE_ON_SLOT_ERROR)),
                parseBoolean(adData.getString(KEY_VIDEO_POD_SHOW_COUNTER)),
                firstNonEmpty(adData.getString(KEY_USER_ID), adData.getString("user_id")),
                parseInteger(adData.getString(KEY_GDPR)),
                firstNonEmpty(adData.getString(KEY_GDPR_CONSENT), adData.getString("gdprConsent")),
                firstNonEmpty(adData.getString(KEY_US_PRIVACY), adData.getString("usPrivacy")),
                parseBoolean(adData.getString(KEY_COPPA))
        );
    }

    void applyTo(@NotNull SDKConfig.Builder builder) {
        if (openRtbPodMetadataEnabled != null) {
            builder.openRtbPodMetadataEnabled(openRtbPodMetadataEnabled);
        }
        if (videoPodDurationValidationMode != null) {
            builder.videoPodDurationValidationMode(videoPodDurationValidationMode);
        }
        if (videoPodSkipPolicy != null) {
            builder.videoPodSkipPolicy(videoPodSkipPolicy);
        }
        if (videoPodContinueOnSlotError != null) {
            builder.videoPodContinueOnSlotError(videoPodContinueOnSlotError);
        }
        if (videoPodShowCounter != null) {
            builder.videoPodShowCounter(videoPodShowCounter);
        }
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
    }

    @Nullable
    private static VideoUiDefaults.FullscreenPolicy parseFullscreenPolicy(@Nullable String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        if ("auto".equalsIgnoreCase(value)) {
            return VideoUiDefaults.FullscreenPolicy.AUTO;
        }
        if ("fullscreen".equalsIgnoreCase(value)
                || "force_fullscreen".equalsIgnoreCase(value)
                || "FORCE_FULLSCREEN".equalsIgnoreCase(value)) {
            return VideoUiDefaults.FullscreenPolicy.FORCE_FULLSCREEN;
        }
        if ("windowed".equalsIgnoreCase(value)
                || "force_windowed".equalsIgnoreCase(value)
                || "FORCE_WINDOWED".equalsIgnoreCase(value)) {
            return VideoUiDefaults.FullscreenPolicy.FORCE_WINDOWED;
        }
        Log.w(TAG, "Unknown video_fullscreen_policy: " + value);
        return null;
    }

    @Nullable
    private static PodDurationValidationMode parseDurationMode(@Nullable String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        if ("strict".equalsIgnoreCase(value)) {
            return PodDurationValidationMode.STRICT;
        }
        if ("lenient".equalsIgnoreCase(value)) {
            return PodDurationValidationMode.LENIENT;
        }
        Log.w(TAG, "Unknown video_pod_duration_validation_mode: " + value);
        return null;
    }

    @Nullable
    private static PodSkipPolicy parseSkipPolicy(@Nullable String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        if ("skip_entire_pod".equalsIgnoreCase(value) || "SKIP_ENTIRE_POD".equalsIgnoreCase(value)) {
            return PodSkipPolicy.SKIP_ENTIRE_POD;
        }
        if ("skip_current_and_continue".equalsIgnoreCase(value) || "SKIP_CURRENT_AND_CONTINUE".equalsIgnoreCase(value)) {
            return PodSkipPolicy.SKIP_CURRENT_AND_CONTINUE;
        }
        Log.w(TAG, "Unknown video_pod_skip_policy: " + value);
        return null;
    }

    @Nullable
    private static Boolean parseBoolean(@Nullable String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        if ("1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("0".equals(value) || "false".equalsIgnoreCase(value) || "no".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        return null;
    }

    @Nullable
    private static Integer parseInteger(@Nullable String raw) {
        String value = trimToNull(raw);
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Nullable
    private static String firstNonEmpty(@Nullable String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (!isEmpty(value)) {
                return value.trim();
            }
        }
        return null;
    }

    @Nullable
    private static String mapString(@Nullable java.util.Map<String, Object> map, @NotNull String key) {
        if (map == null) {
            return null;
        }
        Object value = map.get(key);
        return value == null ? null : String.valueOf(value);
    }

    @Nullable
    private static String trimToNull(@Nullable String value) {
        if (isEmpty(value)) {
            return null;
        }
        return value.trim();
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.trim().isEmpty();
    }
}
