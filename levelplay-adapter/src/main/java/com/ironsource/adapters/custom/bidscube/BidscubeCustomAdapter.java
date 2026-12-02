package com.ironsource.adapters.custom.bidscube;

import android.content.Context;

import com.bidscube.sdk.BidscubeSDK;
import com.ironsource.mediationsdk.adunit.adapter.BaseAdapter;
import com.ironsource.mediationsdk.adunit.adapter.internal.AdapterMetaDataInterface;
import com.ironsource.mediationsdk.adunit.adapter.listener.NetworkInitializationListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class BidscubeCustomAdapter extends BaseAdapter implements AdapterMetaDataInterface {

    private static final String ADAPTER_VERSION = "1.2.13";
    private static final String SDK_VERSION = "1.2.13";

    public BidscubeCustomAdapter(NetworkSettings networkSettings) {
        super();
    }

    /**
     * Publisher user id sent as {@code user_id} when this adapter initializes the SDK.
     * Ignored if the host already called {@link BidscubeSDK#initialize}.
     */
    public static void setUserId(@Nullable String userId) {
        BidscubeLevelPlayInitHelper.setUserId(userId);
    }

    /**
     * GDPR / US Privacy / COPPA values applied only when this adapter initializes the SDK.
     */
    public static void setConsent(
            @Nullable Integer gdpr,
            @Nullable String gdprConsent,
            @Nullable String usPrivacy,
            @Nullable Boolean coppa
    ) {
        BidscubeLevelPlayInitHelper.setConsent(gdpr, gdprConsent, usPrivacy, coppa);
    }

    @Override
    public void setConsent(boolean consent) {
        BidscubeLevelPlayInitHelper.setGdprConsentFlag(consent);
    }

    @Override
    public void setMetaData(@NotNull String key, @NotNull List<String> values) {
        BidscubeLevelPlayInitHelper.onMetaData(key, values);
    }

    @Override
    public void setAdapterDebug(boolean enabled) {
        BidscubeLevelPlayInitHelper.setDebugEnabled(enabled);
    }

    @Override
    public void init(@NotNull AdData adData, @NotNull Context context, @Nullable NetworkInitializationListener listener) {
        if (listener == null) {
            return;
        }
        try {
            BidscubeLevelPlayInitHelper.ensureInitialized(context, adData);
            if (context instanceof android.app.Activity) {
                BidscubeLevelPlayInitHelper.whenSdkReady(
                        context,
                        adData,
                        () -> BidscubeLevelPlayState.runOnMain(listener::onInitSuccess),
                        () -> BidscubeLevelPlayState.runOnMain(() ->
                                listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK initialization timed out"))
                );
            } else {
                BidscubeLevelPlayState.runOnMain(listener::onInitSuccess);
            }
        } catch (Throwable throwable) {
            BidscubeLevelPlayState.runOnMain(() ->
                    listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage()));
        }
    }

    @Nullable
    @Override
    public String getNetworkSDKVersion() {
        return SDK_VERSION;
    }

    @NotNull
    @Override
    public String getAdapterVersion() {
        return ADAPTER_VERSION;
    }
}
