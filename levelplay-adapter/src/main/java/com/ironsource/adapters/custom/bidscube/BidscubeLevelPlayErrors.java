package com.ironsource.adapters.custom.bidscube;

import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;

import org.jetbrains.annotations.Nullable;

/**
 * Maps Bidscube failures onto LevelPlay error types.
 * HTTP 204 and empty demand are no-fill. Expired creatives are expired.
 * Missing config and SDK failures stay internal.
 */
final class BidscubeLevelPlayErrors {

    static final int VIDEO_ADS_DISABLED = -2;
    static final int VIDEO_UNSUPPORTED = -3;
    static final int HTTP_NO_CONTENT = 204;

    private BidscubeLevelPlayErrors() {
    }

    static AdapterErrorType loadErrorType(int errorCode, @Nullable String message) {
        if (isNoFill(errorCode, message)) {
            return AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL;
        }
        if (isExpired(message)) {
            return AdapterErrorType.ADAPTER_ERROR_TYPE_AD_EXPIRED;
        }
        return AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL;
    }

    static int errorCode(int errorCode) {
        return errorCode != 0 ? errorCode : AdapterErrors.ADAPTER_ERROR_INTERNAL;
    }

    private static boolean isNoFill(int errorCode, @Nullable String message) {
        if (errorCode == HTTP_NO_CONTENT) {
            return true;
        }
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase();
        if (normalized.contains("no fill")
                || normalized.contains("no ad")
                || normalized.contains("no content")
                || normalized.contains("empty adm")
                || normalized.contains("empty video")) {
            return true;
        }
        return normalized.contains("204")
                && (normalized.contains("http") || normalized.contains("status") || normalized.contains("no content"));
    }

    private static boolean isExpired(@Nullable String message) {
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase();
        return normalized.contains("expired") || normalized.contains("not ready");
    }
}
