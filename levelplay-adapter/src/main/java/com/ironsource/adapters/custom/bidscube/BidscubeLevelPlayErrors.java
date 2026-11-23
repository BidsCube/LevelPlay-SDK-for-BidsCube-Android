package com.ironsource.adapters.custom.bidscube;

import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;

import org.jetbrains.annotations.Nullable;

/**
 * Maps Bidscube failures onto LevelPlay error types.
 * Empty demand stays {@code NO_FILL}. Timeouts, disabled video, and thrown failures stay {@code INTERNAL}
 * so a broken integration is not reported as a no-fill.
 */
final class BidscubeLevelPlayErrors {

    static final int VIDEO_ADS_DISABLED = -2;
    static final int VIDEO_UNSUPPORTED = -3;

    private BidscubeLevelPlayErrors() {
    }

    static AdapterErrorType loadErrorType(int errorCode, @Nullable String message) {
        return isInternal(errorCode, message)
                ? AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL
                : AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL;
    }

    static int errorCode(int errorCode) {
        return errorCode != 0 ? errorCode : AdapterErrors.ADAPTER_ERROR_INTERNAL;
    }

    private static boolean isInternal(int errorCode, @Nullable String message) {
        if (errorCode == VIDEO_ADS_DISABLED || errorCode == VIDEO_UNSUPPORTED) {
            return true;
        }
        if (message == null) {
            return false;
        }
        String normalized = message.toLowerCase();
        return normalized.contains("timeout")
                || normalized.contains("timed out")
                || normalized.contains("not an activity")
                || normalized.contains("failed to")
                || normalized.contains("disabled")
                || normalized.contains("not supported")
                || normalized.contains("exception");
    }
}
