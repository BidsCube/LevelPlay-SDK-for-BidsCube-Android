package com.ironsource.adapters.custom.bidscube;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;
import com.ironsource.mediationsdk.adunit.adapter.BaseAdapter;
import com.ironsource.mediationsdk.adunit.adapter.listener.NetworkInitializationListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class BidscubeCustomAdapter extends BaseAdapter {

    private static final String ADAPTER_VERSION = "1.0.0";
    private static final String SDK_VERSION = "1.0.0";
    private static final long INIT_TIMEOUT_MS = 5000L;
    private static final long INIT_POLL_INTERVAL_MS = 100L;

    public BidscubeCustomAdapter(NetworkSettings networkSettings) {
        super();
    }

    @Override
    public void init(@NotNull AdData adData, @NotNull Context context, @Nullable NetworkInitializationListener listener) {
        if (listener == null) return;

        try {
            if (!BidscubeSDK.isInitialized()) {
                SDKConfig config = new SDKConfig.Builder(context.getApplicationContext())
                        .enableLogging(false)
                        .enableDebugMode(false)
                        .defaultAdTimeout(30000)
                        .defaultAdPosition("UNKNOWN")
                        .build();
                BidscubeSDK.initialize(context.getApplicationContext(), config);
            }
            notifyWhenInitialized(listener);
        } catch (Throwable throwable) {
            listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, throwable.getMessage());
        }
    }

    private void notifyWhenInitialized(@NotNull NetworkInitializationListener listener) {
        Handler handler = new Handler(Looper.getMainLooper());
        long startedAt = System.currentTimeMillis();
        Runnable[] poll = new Runnable[1];
        poll[0] = () -> {
            if (BidscubeSDK.isInitialized()) {
                listener.onInitSuccess();
            } else if (System.currentTimeMillis() - startedAt >= INIT_TIMEOUT_MS) {
                listener.onInitFailed(AdapterErrors.ADAPTER_ERROR_INTERNAL, "BidscubeSDK initialization timed out");
            } else {
                handler.postDelayed(poll[0], INIT_POLL_INTERVAL_MS);
            }
        };
        handler.post(poll[0]);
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
