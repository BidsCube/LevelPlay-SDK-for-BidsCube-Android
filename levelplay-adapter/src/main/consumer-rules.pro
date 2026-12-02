# LevelPlay instantiates these classes by reflection. Keep only the public types and
# the NetworkSettings constructors. Do not add package-wide keep rules.
-keep class com.ironsource.adapters.custom.bidscube.BidscubeCustomAdapter {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidscube.BidscubeCustomBanner {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidscube.BidscubeCustomInterstitial {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
-keep class com.ironsource.adapters.custom.bidscube.BidscubeCustomRewardedVideo {
    public <init>(com.ironsource.mediationsdk.model.NetworkSettings);
}
