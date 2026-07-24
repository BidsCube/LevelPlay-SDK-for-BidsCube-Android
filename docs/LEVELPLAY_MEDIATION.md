# LevelPlay (IronSource) mediation — native Android

## Mediation flow

```text
LevelPlay / IronSource
    ↓
Bidscube LevelPlay custom adapter (`com.ironsource.adapters.custom.bidscube.*`)
    ↓
Bidscube Android SDK (`:sdk`)
    ↓
Bidscube ad request / rendering
```

## Supported formats (this release)

| Format | Adapter class | Notes |
|--------|---------------|-------|
| Banner | `BidscubeCustomBanner` | Returns `View` from `getImageAdView` |
| Interstitial | `BidscubeCustomInterstitial` | **Static/image interstitial** (`getImageAdView` / `showImageAd`) |
| Rewarded | `BidscubeCustomRewardedVideo` | Video rewarded (`getVideoAdView` / `showVideoAd`) |

**Not supported:** Native LevelPlay custom adapter in this release.

## Maven dependencies

Publishers should normally add only:

```kotlin
implementation("com.bidscube:levelplay-bidscube-adapter:<version>")
```

The adapter POM pulls `com.bidscube:bidscube-sdk` transitively and bundles IronSource LevelPlay mediation SDK as a compile dependency of the adapter artifact.

Do **not** use `@aar` on Maven coordinates unless you manually declare all transitive SDK dependencies.

Direct SDK only (no LevelPlay):

```kotlin
implementation("com.bidscube:bidscube-sdk:<version>")
```

## Dashboard — custom network classes

| Role | Class |
|------|-------|
| Base | `com.ironsource.adapters.custom.bidscube.BidscubeCustomAdapter` |
| Banner | `com.ironsource.adapters.custom.bidscube.BidscubeCustomBanner` |
| Interstitial | `com.ironsource.adapters.custom.bidscube.BidscubeCustomInterstitial` |
| Rewarded | `com.ironsource.adapters.custom.bidscube.BidscubeCustomRewardedVideo` |

**Instance parameter:** `placementId`

**Optional / reserved server parameters** (parsed; OpenRTB keys reserved until native SDK support):

- `request_authority`, `ssp_host`, `stats_authority`
- `openrtb_pod_metadata_enabled`, `video_pod_duration_validation_mode`, `video_pod_skip_policy`, `video_pod_continue_on_slot_error`, `video_pod_show_counter`

## Load / show behavior (temporary bridge)

The LevelPlay adapter **load** step performs an **availability precheck** via `getImageAdView` / `getVideoAdView`. The Bidscube render request may run again during **show**. This is a temporary bridge until cached creative presentation APIs exist in `:sdk`.

## OpenRTB 2.6

OpenRTB 2.6-style **response** parsing is **not implemented** in `:sdk` yet. The LevelPlay adapter does **not** build or POST OpenRTB bid requests.

## Clean release archive

```bash
git archive --format=zip --output ../LevelPlay-SDK-Android-release.zip HEAD
unzip -l ../LevelPlay-SDK-Android-release.zip | grep -E '(^|/)(\.git|\.gradle|build/|local\.properties|keys/|__MACOSX|\.DS_Store|/\._)' && exit 1 || true
```
