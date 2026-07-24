# Release status (LevelPlay — Android)

**LevelPlay Android:** supported for **Banner**, **Interstitial** (static/image), and **Rewarded** via native custom adapters in `:levelplay-adapter`.

**OpenRTB 2.6:** not implemented yet (response-side parsing belongs in `:sdk`; adapter does not POST bid requests).

**Native LevelPlay:** not supported in this release.

**Load/show:** availability precheck on load; render may occur again on show until preload/cache APIs ship in `:sdk`.
