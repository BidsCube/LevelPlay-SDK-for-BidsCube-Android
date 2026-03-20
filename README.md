# Bidscube SDK for Android

Android SDK for image, video, and native ads with GDPR/CCPA consent. This repository contains:

- **`:sdk`** — core Bidscube Android SDK (AAR)
- **`:levelplay-adapter`** — optional IronSource **LevelPlay** custom-network adapter for **native** Android apps (Kotlin/Java)

## Requirements

- **Android** minSdk 24+
- **Bidscube SDK** 1.0.0+ (`:sdk`)
- **LevelPlay mediation** (optional): add `com.bidscube:levelplay-bidscube-adapter` plus IronSource LevelPlay SDK on the Maven coordinate `com.unity3d.ads-mediation:mediation-sdk` (version in `gradle/libs.versions.toml`, e.g. 9.2.0)
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE`
- For LevelPlay: configure Bidscube **`placementId`** on the custom-network instance in the IronSource dashboard

---

## Add the SDK

### From Maven

Assuming your project already uses `google()` and `mavenCentral()`, add:

```kotlin
// build.gradle.kts
dependencies {
    implementation("com.bidscube:bidscube-sdk:1.0.0@aar")
}
```

```groovy
// build.gradle
dependencies {
    implementation 'com.bidscube:bidscube-sdk:1.0.0@aar'
}
```

### Local AAR

Build this repo: `./gradlew :sdk:assembleRelease`, then copy `sdk/build/outputs/aar/sdk-release.aar` into your app `libs/` and add:

```kotlin
repositories { flatDir { dirs("libs") } }
dependencies { implementation(files("libs/sdk-release.aar")) }
```

### As a module

In `settings.gradle.kts`: `include(":app", ":sdk")` (and point `:sdk` to this repo’s `sdk` folder if needed).  
In app `build.gradle.kts`: `implementation(project(":sdk"))`.

---

## LevelPlay (IronSource) mediation — native Android

Use this when you integrate Bidscube as a **custom network** in **LevelPlay on a native Android app** (not a game engine export path).

### 1. Add dependencies

```kotlin
dependencies {
    implementation("com.unity3d.ads-mediation:mediation-sdk:9.2.0") // IronSource LevelPlay; align with gradle/libs.versions.toml
    implementation("com.bidscube:levelplay-bidscube-adapter:1.0.0")
}
```

The adapter depends on `:sdk` transitively.

**Versions:** published artifacts default to **1.0.0** (`com.bidscube:bidscube-sdk`, `com.bidscube:levelplay-bidscube-adapter`). Override for local builds / CI with `BidscubeVersion` and `BidscubeLevelPlayAdapterVersion`. The LevelPlay **`mediation-sdk`** version is in **`gradle/libs.versions.toml`** (key `unity-mediation-sdk`). The adapter reports to LevelPlay via `BidscubeCustomAdapter#getAdapterVersion()` (**1.0.0**).

### 2. IronSource / LevelPlay dashboard

- Package: `com.ironsource.adapters.custom.bidscube`
- Base adapter class: `com.ironsource.adapters.custom.bidscube.BidscubeCustomAdapter`
- Banner adapter class: `com.ironsource.adapters.custom.bidscube.BidscubeCustomBanner`
- Interstitial adapter class: `com.ironsource.adapters.custom.bidscube.BidscubeCustomInterstitial`
- Rewarded adapter class: `com.ironsource.adapters.custom.bidscube.BidscubeCustomRewardedVideo`
- Instance parameter: `placementId`

### 3. LevelPlay format behavior

- Banner: adapter calls `BidscubeSDK.getImageAdView(...)` and passes the returned `View` to LevelPlay.
- Interstitial: adapter validates availability during `loadAd` and shows via `BidscubeSDK.showImageAd(...)`.
- Rewarded: adapter validates availability during `loadAd` and shows via `BidscubeSDK.showVideoAd(...)`.
- Native: LevelPlay public custom adapter APIs do not expose a documented native custom-adapter base class. Use the core SDK together with LevelPlay native integration in the host app if you need native ads. Use `BidscubeSDK.loadNativeAd(...)` when you need the parsed native payload without an SDK-owned `View`.

## Initialize and consent

```java
import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;

SDKConfig config = new SDKConfig.Builder(this)
        .enableLogging(true)
        .enableDebugMode(false)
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

// Video (showSkippableVideoAd is deprecated, use showVideoAd)
BidscubeSDK.showVideoAd("20213", callback);

// Native
BidscubeSDK.showNativeAd("20214", callback);
View nativeView = BidscubeSDK.getNativeAdView("20214", callback);
```

If the SDK was initialized with an application context, bind the current screen before any UI-bound show flow:

```java
BidscubeSDK.setActivity(activity);
```

To render native ads yourself without a ready-made `View`:

```java
import com.bidscube.sdk.interfaces.NativeAdLoadCallback;

BidscubeSDK.loadNativeAd("20214", new NativeAdLoadCallback() {
    @Override
    public void onNativeAdLoaded(String placementId, NativeAd nativeAd, String admJson, AdPosition position) {
        // Build your host-side native presentation here.
    }

    @Override
    public void onNativeAdFailed(String placementId, int errorCode, String errorMessage) {
    }
});
```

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
./gradlew clean :sdk:assembleRelease --no-daemon
# AAR: sdk/build/outputs/aar/sdk-release.aar
```

Adapter:

```bash
./gradlew clean :levelplay-adapter:assembleRelease --no-daemon
```

Both modules in one go:

```bash
./gradlew :sdk:assembleRelease :levelplay-adapter:assembleRelease --no-daemon
```

Requires **JDK 17+** and **Android SDK** (`ANDROID_HOME`).

### Autonomous Gradle layout (self-contained repo)

- **Single repo** includes `:sdk` and `:levelplay-adapter`; `:levelplay-adapter` depends on `project(":sdk")` only — no extra Git checkouts.
- **Repositories** are declared once in `settings.gradle.kts` via `dependencyResolutionManagement` (`google()`, `mavenCentral()`, JitPack). Subprojects do not add their own Maven repos.
- **Versions** for all external libraries (Bidscube SDK + LevelPlay `mediation-sdk`) live in **`gradle/libs.versions.toml`** — bump there when upgrading.
- **Signing**: `assembleRelease` does **not** require GPG. For Maven Central publish, set `BIDSCUBE_REQUIRE_SIGNING=true` in the environment so `Sign` tasks run (and configure GPG as before).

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

**Version:** Bidscube Android SDK **1.0.0** · LevelPlay adapter **1.0.0** (see *LevelPlay (IronSource) mediation* above).
