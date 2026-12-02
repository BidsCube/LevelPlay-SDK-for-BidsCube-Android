# Changelog

## 1.2.13

LevelPlay adapter aligned with `com.bidscube:bidscube-sdk-full-video:1.2.13` and LevelPlay mediation SDK 9.2.0. The core SDK is no longer vendored in this repository.

- Depend on the published full-video artifact (`mavenLocal()` until 1.2.13 is on Maven Central).
- Forward LevelPlay `setConsent`, `setMetaData` (`do_not_sell`, `is_child_directed`), and `setAdapterDebug` into `SDKConfig` before `BidscubeSDK.initialize`.
- Map HTTP 204 / empty demand to `ADAPTER_ERROR_TYPE_NO_FILL`, expired creatives to `ADAPTER_ERROR_TYPE_AD_EXPIRED`, and SDK failures to `ADAPTER_ERROR_TYPE_INTERNAL`.
- `onAdRewarded` only from `onUserRewarded`. Close, skip, and completion do not reward.
- `destroyAd` releases banner WebViews through `BannerViewFactory.destroyBanner` and drops listener references.
- Consumer R8 rules keep only the four public adapter classes and their `NetworkSettings` constructors.
- Android TV still uses SDK `FullscreenPolicy.AUTO`. Banner D-pad focus is applied by the adapter because core 1.2.13 keeps that helper private.

### Local `sdk/` patches that are not in core 1.2.13

These lived only in the vendored tree and were dropped with it:

- `BidscubeSDK.setActivity` / `AdDisplayManager.setHostContext` (core still binds dialogs to the `initialize` context).
- `BannerViewFactory.applyTelevisionFocusIfNeeded` widened to a public `View` method (core 1.2.13 keeps it private and adds `destroyBanner` instead).
- Leanback `uses-feature` entries and `group = com.bidscube` on the vendored Gradle module.

Core 1.2.13 itself also moves ahead of the old vendored snapshot in consent, HTTP, Media3, and video UI classes. Those changes are consumed from the artifact, not re-copied.
