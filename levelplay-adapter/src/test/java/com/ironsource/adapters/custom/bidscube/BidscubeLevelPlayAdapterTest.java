package com.ironsource.adapters.custom.bidscube;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.ironsource.mediationsdk.adunit.adapter.listener.RewardedVideoAdListener;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdData;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrorType;
import com.ironsource.mediationsdk.adunit.adapter.utility.AdapterErrors;
import com.ironsource.mediationsdk.model.NetworkSettings;

import org.junit.After;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class BidscubeLevelPlayAdapterTest {

    @After
    public void tearDown() {
        BidscubeLevelPlayInitHelper.resetForTests();
    }

    @Test
    public void http204AndEmptyDemandAreNoFill() {
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL, BidscubeLevelPlayErrors.loadErrorType(204, "HTTP 204"));
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL, BidscubeLevelPlayErrors.loadErrorType(-1, "Empty video ad markup"));
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_NO_FILL, BidscubeLevelPlayErrors.loadErrorType(0, "no fill"));
    }

    @Test
    public void sdkFailuresAreInternalAndExpiredIsExpired() {
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, BidscubeLevelPlayErrors.loadErrorType(-1, "timed out"));
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, BidscubeLevelPlayErrors.loadErrorType(-2, "Video ads are disabled"));
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, BidscubeLevelPlayErrors.loadErrorType(-1, "Context is not an Activity"));
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_AD_EXPIRED, BidscubeLevelPlayErrors.loadErrorType(-1, "Rewarded ad is not ready"));
        assertEquals(AdapterErrors.ADAPTER_ERROR_INTERNAL, BidscubeLevelPlayErrors.errorCode(0));
    }

    @Test
    public void consentAndMetadataAreStoredBeforeInit() {
        BidscubeCustomAdapter adapter = new BidscubeCustomAdapter(new NetworkSettings("bidscube"));
        adapter.setConsent(false);
        adapter.setMetaData("do_not_sell", Collections.singletonList("true"));
        adapter.setMetaData("is_child_directed", Collections.singletonList("yes"));
        adapter.setAdapterDebug(true);

        assertEquals(Integer.valueOf(1), BidscubeLevelPlayInitHelper.gdprForTests());
        assertEquals("0", BidscubeLevelPlayInitHelper.gdprConsentForTests());
        assertEquals("1YYN", BidscubeLevelPlayInitHelper.usPrivacyForTests());
        assertEquals(Boolean.TRUE, BidscubeLevelPlayInitHelper.coppaForTests());
        assertTrue(BidscubeLevelPlayInitHelper.debugForTests());
    }

    @Test
    public void missingPlacementIsInternalAndDestroyDropsReadyState() {
        BidscubeCustomRewardedVideo rewarded = new BidscubeCustomRewardedVideo(new NetworkSettings("bidscube"));
        AtomicReference<AdapterErrorType> type = new AtomicReference<>();
        rewarded.loadAd(adData(Collections.emptyMap()), null, new RecordingRewarded() {
            @Override
            public void onAdLoadFailed(AdapterErrorType errorType, int errorCode, String errorMessage) {
                type.set(errorType);
                assertEquals(AdapterErrors.ADAPTER_ERROR_MISSING_PARAMS, errorCode);
            }
        });
        assertEquals(AdapterErrorType.ADAPTER_ERROR_TYPE_INTERNAL, type.get());

        Map<String, Object> adUnit = new HashMap<>();
        adUnit.put("placementId", "reward-1");
        rewarded.loadAd(new AdData(null, Collections.emptyMap(), adUnit), null, new RecordingRewarded());
        assertTrue(rewarded.isAdAvailable(new AdData(null, Collections.emptyMap(), adUnit)));
        rewarded.destroyAd(new AdData(null, Collections.emptyMap(), adUnit));
        assertFalse(rewarded.isAdAvailable(new AdData(null, Collections.emptyMap(), adUnit)));
    }

    @Test
    public void rewardFiresOnceFromOnUserRewardedOnly() {
        AtomicInteger rewards = new AtomicInteger();
        AtomicInteger closes = new AtomicInteger();
        AtomicInteger ends = new AtomicInteger();
        RecordingRewarded listener = new RecordingRewarded() {
            @Override
            public void onAdRewarded() {
                rewards.incrementAndGet();
            }

            @Override
            public void onAdClosed() {
                closes.incrementAndGet();
            }

            @Override
            public void onAdEnded() {
                ends.incrementAndGet();
            }
        };
        BidscubeCustomRewardedVideo.ShowCallback callback = new BidscubeCustomRewardedVideo.ShowCallback(listener);
        callback.onAdClosed("placement");
        callback.onVideoAdSkipped("placement");
        callback.onVideoAdCompleted("placement");
        assertEquals(0, rewards.get());
        assertEquals(1, closes.get());
        assertEquals(1, ends.get());

        callback.onUserRewarded("placement");
        callback.onUserRewarded("placement");
        assertEquals(1, rewards.get());

        callback.clear();
        callback.onUserRewarded("placement");
        assertEquals(1, rewards.get());
        assertNull(BidscubeLevelPlayInitHelper.usPrivacyForTests());
    }

    private static AdData adData(Map<String, Object> configuration) {
        return new AdData(null, configuration, Collections.emptyMap());
    }

    private static class RecordingRewarded implements RewardedVideoAdListener {
        @Override
        public void onAdRewarded() {
        }

        @Override
        public void onAdClosed() {
        }

        @Override
        public void onAdVisible() {
        }

        @Override
        public void onAdStarted() {
        }

        @Override
        public void onAdEnded() {
        }

        @Override
        public void onAdLoadSuccess() {
        }

        @Override
        public void onAdLoadFailed(AdapterErrorType errorType, int errorCode, String errorMessage) {
        }

        @Override
        public void onAdShowFailed(int errorCode, String errorMessage) {
        }

        @Override
        public void onAdOpened() {
        }

        @Override
        public void onAdClicked() {
        }
    }
}
