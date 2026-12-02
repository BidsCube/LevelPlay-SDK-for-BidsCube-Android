# LevelPlay adapter for BidsCube Android

Unity LevelPlay (IronSource) custom-network adapter. The core SDK is **not** in this repository. Consume `com.bidscube:bidscube-sdk-full-video`.

## Compatibility

| Adapter | Core SDK | LevelPlay SDK | minSdk | compileSdk | Java |
|---------|----------|---------------|--------|------------|------|
| 1.2.13 | `com.bidscube:bidscube-sdk-full-video:1.2.13` | `com.unity3d.ads-mediation:mediation-sdk:9.2.0` | 24 | 36 | 11 |

`1.2.13` is not on Maven Central yet. This project resolves it from `mavenLocal()` first. Publish the core SDK locally before building:

```bash
# in a checkout of BidsCube/bidscube-sdk-android tag v1.2.13
./gradlew :sdk:publishToMavenLocal
```

Do not copy that checkout into this repo.

## Requirements

- **Android** minSdk 24, compileSdk 36, Java 11 (same as `bidscube-sdk-android` 1.2.13)
- **LevelPlay** mediation SDK 9.2.0
- Host apps that depend on the full-video artifact must enable core library desugaring (required by IMA 3.37)
- Permissions come from the core SDK: `INTERNET`, `ACCESS_NETWORK_STATE`
- Dashboard instance parameter: **`placementId`**

---

## Add the adapter

```kotlin
dependencies {
    implementation("com.bidscube:levelplay-bidscube-adapter:1.2.13")
}
```

The adapter POM pulls `com.bidscube:bidscube-sdk-full-video:1.2.13` (Media3 + IMA). Direct SDK only, without LevelPlay:

```kotlin
dependencies {
    implementation("com.bidscube:bidscube-sdk-full-video:1.2.13")
}
```

For video, call `SDKConfig.Builder.videoAdsEnabled(true)`. The adapter sets that when it performs `BidscubeSDK.initialize`. Do **not** use `@aar` unless you also declare every transitive SDK dependency.

See **`docs/LEVELPLAY_MEDIATION.md`**, **`CHANGELOG.md`**, and **`RELEASE_STATUS.md`**.

---

## Initialize and consent

```java
import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;

SDKConfig config = new SDKConfig.Builder(this)
        .enableLogging(true)
        .enableDebugMode(false)
        .videoAdsEnabled(true) // required for VAST; false with lite-no-video
        .userId("YOUR_USER_ID") // optional — sent as user_id for postback
        .build();

BidscubeSDK.initialize(this, config);
BidscubeSDK.setActivity(this);
```

Before loading ads, request consent and show the form if required:

```java
import com.bidscube.sdk.interfaces.ConsentCallback;

BidscubeSDK.requestConsentInfoUpdate(new ConsentCallback() {
    @Override
    public void onConsentInfoUpdated() {
        if (BidscubeSDK.isConsentRequired()) {
            BidscubeSDK.showConsentForm(this);
        } else {
            showAds();
        }
    }
    @Override
    public void onConsentGranted() { showAds(); }
    @Override
    public void onConsentDenied() { showAlternativeContent(); }
});
```

---

## Show ads

```java
import com.bidscube.sdk.interfaces.AdCallback;

AdCallback callback = new AdCallback() {
    @Override public void onAdLoaded(String placementId) {}
    @Override public void onAdFailed(String placementId, int errorCode, String errorMessage) {}
};

// Image
BidscubeSDK.showImageAd("20212", callback);
View imageView = BidscubeSDK.getImageAdView("20212", callback);

// Interstitial video (skip allowed, never rewards). showVideoAd is the same path.
BidscubeSDK.showInterstitialVideoAd("20213", callback);

// Rewarded video. Grant the reward only in onUserRewarded.
BidscubeSDK.showRewardedVideoAd("20213", callback);

// Native
BidscubeSDK.showNativeAd("20214", callback);
View nativeView = BidscubeSDK.getNativeAdView("20214", callback);
```

If the SDK was initialized with an application context, bind the current screen before any UI-bound show flow:

```java
BidscubeSDK.setActivity(activity);
```

Custom native rendering uses `onAdRenderOverride` (below). `loadNativeAd` is not part of SDK 1.2.12.

Display mode (full-screen, header, footer, sidebar) is driven by the server `position`; you can override with `BidscubeSDK.setAdPosition(AdPosition.HEADER)` (etc.).

---

## Override rendering

Implement `onAdRenderOverride(AdRenderContext)` in your `AdCallback` and return `true` to handle rendering yourself (e.g. custom native card or WebView for ADM):

```kotlin
override fun onAdRenderOverride(context: AdRenderContext): Boolean {
    if (context.nativeAd != null) {
        renderMyNative(context.nativeAd)
        return true
    }
    if (!context.adm.isNullOrEmpty()) {
        myWebView.loadData(context.adm, "text/html", "utf-8")
        return true
    }
    return false
}
```

Use `NativeAdBinder.bindToView(...)` / `NativeAdBinder.createBannerView(...)` for native ads; `BannerViewFactory.createBanner(context, adm)` for HTML/ADM banners.

---

## Ad position values

- `0` Unknown · `1` Above the fold · `2` Depends on screen size · `3` Below the fold  
- `4` Header · `5` Footer · `6` Sidebar · `7` Full screen

`BidscubeSDK.getEffectiveAdPosition()`, `getCurrentAdPosition()`, `getResponseAdPosition()`.

---

## Local build

`com.bidscube:bidscube-sdk-full-video:1.2.13` must already be in `mavenLocal()`.

```bash
./gradlew :levelplay-adapter:testDebugUnitTest :levelplay-adapter:lintDebug :r8-consumer:assembleRelease --no-daemon
```

Requires **JDK 17+** and **Android SDK** (`ANDROID_HOME`).

Versions live in **`gradle/libs.versions.toml`**. Repositories are declared once in `settings.gradle.kts` (`mavenLocal()`, `google()`, `mavenCentral()`, JitPack).

---

## Platform

- **minSdk** 24 · **compileSdk** 36 · **Java** 11

**Permissions** in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

---

## License

MIT. See `LICENSE`.

**Version:** adapter **1.2.13** · core `bidscube-sdk-full-video` **1.2.13** · LevelPlay `mediation-sdk` **9.2.0**. See `CHANGELOG.md`.
