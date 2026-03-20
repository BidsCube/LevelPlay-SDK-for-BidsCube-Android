package com.bidscube.sdk.interfaces;

import com.bidscube.sdk.models.enums.AdPosition;
import com.bidscube.sdk.models.natives.NativeAd;

/**
 * Callback for loading Bidscube native ad payloads without rendering a View.
 * This is useful for mediation layers that need to construct their own native ad objects.
 */
public interface NativeAdLoadCallback {
    void onNativeAdLoaded(String placementId, NativeAd nativeAd, String admJson, AdPosition position);

    void onNativeAdFailed(String placementId, int errorCode, String errorMessage);
}
