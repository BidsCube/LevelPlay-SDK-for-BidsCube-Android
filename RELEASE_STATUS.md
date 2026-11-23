# Release status (LevelPlay — Android)

**LevelPlay Android:** Banner, Interstitial, and Rewarded via `:levelplay-adapter` **1.1.0** on Bidscube SDK **full-video 1.2.12**. Android TV uses the SDK contract: `FullscreenPolicy.AUTO` (fullscreen on Leanback), D-pad focus on banners, rewarded Back confirm, no separate TV player.

- **Banner:** one `getImageAdView` on load. Impression (`onAdOpened`) when the view is attached. `destroyAd` releases the view.
- **Interstitial:** `showInterstitialVideoAd` on show. Optional `interstitial_format=image` keeps a static image interstitial. Load does not request a creative.
- **Rewarded:** `showRewardedVideoAd` on show. `onAdRewarded` only from `onUserRewarded`.

**OpenRTB:** response-side pod metadata is applied through `SDKConfig` when the adapter initializes the SDK. The adapter does not POST OpenRTB 2.6 bid requests. `request_authority` / `ssp_host` / `stats_authority` are not applied.

**Native LevelPlay:** not supported.

**Load/show:** fullscreen load is an init + placement check. The single SSP request runs on show, because SDK 1.2.12 renders inside `get*AdView` and has no creative cache.
