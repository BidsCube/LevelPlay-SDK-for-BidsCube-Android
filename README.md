# Bidscube SDK for Android

Android SDK for image, video, and native ads with GDPR/CCPA consent. This repository contains:

- **`:sdk`** — core Bidscube Android SDK (AAR)
- **`:levelplay-adapter`** — optional IronSource **LevelPlay** custom-network adapter for **native** Android apps (Kotlin/Java)

## Requirements

- **Android** minSdk 24+
- **Bidscube SDK** 1.0.1+ (`:sdk`)
- **LevelPlay mediation** (optional): add `com.bidscube:levelplay-bidscube-adapter` plus IronSource LevelPlay SDK on the Maven coordinate `com.unity3d.ads-mediation:mediation-sdk` (version in `gradle/libs.versions.toml`, e.g. 9.2.0)
- Permissions: `INTERNET`, `ACCESS_NETWORK_STATE`
- For LevelPlay: configure Bidscube **`placementId`** on the custom-network instance in the IronSource dashboard

---

## Add the SDK

### From Maven

```kotlin
dependencies {
    implementation("com.bidscube:bidscube-sdk:1.0.1")
}
```

Do **not** use `@aar` on Maven coordinates unless you also declare all transitive SDK dependencies manually.

### LevelPlay mediation (native Android)

Publishers normally add only:

```kotlin
dependencies {
    implementation("com.bidscube:levelplay-bidscube-adapter:1.0.1")
}
```

The adapter pulls `com.bidscube:bidscube-sdk` transitively. See **`docs/LEVELPLAY_MEDIATION.md`** and **`RELEASE_STATUS.md`** for dashboard classes, load/show behavior, OpenRTB status, and clean release archives.

The host app may still need IronSource LevelPlay SDK if your integration does not receive it transitively — see the adapter POM / your mediation setup.

### Local AAR (direct SDK only)

Build this repo: `./gradlew :sdk:assembleRelease`, then copy `sdk/build/outputs/aar/sdk-release.aar` into your app `libs/` and add:

```kotlin
repositories { flatDir { dirs("libs") } }
dependencies { implementation(files("libs/sdk-release.aar")) }
```

### As a module

In `settings.gradle.kts`: `include(":app", ":sdk")` (and point `:sdk` to this repo’s `sdk` folder if needed).  
In app `build.gradle.kts`: `implementation(project(":sdk"))`.

---

## Initialize and consent

```java
import com.bidscube.sdk.BidscubeSDK;
import com.bidscube.sdk.config.SDKConfig;

SDKConfig config = new SDKConfig.Builder(this)
        .enableLogging(true)
        .enableDebugMode(false)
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

**Version:** Bidscube Android SDK **1.0.1** · LevelPlay adapter **1.0.1** — see `RELEASE_STATUS.md`.
