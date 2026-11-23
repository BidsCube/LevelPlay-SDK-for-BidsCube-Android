# Bidscube SDK for Android

Android SDK for image, video, and native ads with GDPR/CCPA consent. This repository contains:

- **`:sdk`** — Bidscube Android SDK **1.2.12** (`fullVideo` and `liteNoVideo` flavors)
- **`:levelplay-adapter`** — IronSource **LevelPlay** custom-network adapter **1.1.0** for **native** Android apps (Kotlin/Java). It depends on the `fullVideo` flavor.

## Requirements

- **Android** minSdk 24+
- **Bidscube SDK** 1.2.12 (`com.bidscube:bidscube-sdk-full-video` for video, `com.bidscube:bidscube-sdk-lite-no-video` for image/native only)
- **LevelPlay mediation** (optional): add `com.bidscube:levelplay-bidscube-adapter` plus IronSource LevelPlay SDK on the Maven coordinate `com.unity3d.ads-mediation:mediation-sdk` (version in `gradle/libs.versions.toml`, e.g. 9.2.0)
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE`
- For LevelPlay: configure Bidscube **`placementId`** on the custom-network instance in the IronSource dashboard

---

## Add the SDK

### From Maven

```kotlin
dependencies {
    implementation("com.bidscube:bidscube-sdk-full-video:1.2.12")
    // Image/native only, no Media3/IMA:
    // implementation("com.bidscube:bidscube-sdk-lite-no-video:1.2.12")
}
```

For video, call `SDKConfig.Builder.videoAdsEnabled(true)`. Do **not** use `@aar` on Maven coordinates unless you also declare all transitive SDK dependencies manually.

### LevelPlay mediation (native Android)

Publishers normally add only:

```kotlin
dependencies {
    implementation("com.bidscube:levelplay-bidscube-adapter:1.1.0")
}
```

The adapter pulls `com.bidscube:bidscube-sdk-full-video` transitively. See **`docs/LEVELPLAY_MEDIATION.md`** and **`RELEASE_STATUS.md`** for dashboard classes, load/show behavior, pod settings, and clean release archives.

The host app may still need IronSource LevelPlay SDK if your integration does not receive it transitively — see the adapter POM / your mediation setup.

### Local AAR (direct SDK only)

Build this repo: `./gradlew :sdk:assembleFullVideoRelease`, then copy `sdk/build/outputs/aar/sdk-fullVideo-release.aar` into your app `libs/` and add:

```kotlin
repositories { flatDir { dirs("libs") } }
dependencies { implementation(files("libs/sdk-fullVideo-release.aar")) }
```

### As a module

In `settings.gradle.kts`: `include(":app", ":sdk")` (and point `:sdk` to this repo’s `sdk` folder if needed).  
In app `build.gradle.kts`: `missingDimensionStrategy("videoMode", "fullVideo")` and `implementation(project(":sdk"))`.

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

## Local build (same as CI)

From project root (wrapper is already in repo):

```bash
./gradlew clean :sdk:assembleFullVideoRelease --no-daemon
# AAR: sdk/build/outputs/aar/sdk-fullVideo-release.aar
```

Adapter:

```bash
./gradlew clean :levelplay-adapter:assembleRelease --no-daemon
```

Both modules in one go:

```bash
./gradlew :sdk:assembleFullVideoRelease :levelplay-adapter:assembleRelease --no-daemon
```

Requires **JDK 17+** and **Android SDK** (`ANDROID_HOME`).

### Autonomous Gradle layout (self-contained repo)

- **Single repo** includes `:sdk` and `:levelplay-adapter`; `:levelplay-adapter` depends on `project(":sdk")` flavor `fullVideo` — no extra Git checkouts.
- **Repositories** are declared once in `settings.gradle.kts` via `dependencyResolutionManagement` (`google()`, `mavenCentral()`, JitPack). Subprojects do not add their own Maven repos.
- **Versions** for all external libraries (Bidscube SDK + LevelPlay `mediation-sdk`) live in **`gradle/libs.versions.toml`** — bump there when upgrading.
- **Signing**: `assembleFullVideoRelease` / `assembleRelease` do **not** require GPG. For Maven Central publish, set `BIDSCUBE_REQUIRE_SIGNING=true` in the environment so `Sign` tasks run (and configure GPG as before).

---

## Platform

- **minSdk** 24 · **Target** 35 · **Java** 11+ · **Kotlin** 2.0+

**Permissions** in `AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

---

## License

MIT. See `LICENSE`.

**Version:** Bidscube Android SDK **1.2.12** · LevelPlay adapter **1.1.0** — see `RELEASE_STATUS.md`.
