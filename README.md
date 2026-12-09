# Xbox Native

Native Android builds of Xbox 360 games you own, for handhelds like the AYN Odin 2 Max.
Not an emulator: each supported game's PowerPC code is statically recompiled to arm64
(with [ReXGlue](https://github.com/rexglue/rexglue-sdk)) and its graphics run on Vulkan.
You bring your own disc image; this project contains no game code or content.

## Status

**0.1.0:** pick an Xbox 360 ISO on the device; the app finds `default.xex`, identifies
the game (title ID, version, SHA-256 against the supported list) and saves the file.
This is the ISO step of the builder, and how game profiles get started without a PC.

## Plan

1. **ISO reader and game check** (0.1, done).
2. **Builder skeleton:** game library, per-game profiles delivered as small build kits.
3. **Fable II** from [FableDroid](https://github.com/hardsilinder/FableDroid)'s profile:
   proves the on-device Build (translate `default.xex` with ReXGlue codegen, compile with
   an on-device clang, link against the shared Android runtime).
4. **Fable III** profile (Windows research exists in Fable-III-PC; this needs a Vulkan/Android port).

How a game is split:

| Shared by every game | Per game (profile / build kit) |
|---|---|
| ReXGlue runtime and Android patches, Vulkan renderer, ISO installer, controls, launcher, on-device builder | function map (`*_manifest.toml`), switch tables, hooks and patches, GPU fixes, supported `default.xex` hashes |

## Building

CI builds an APK on every push and publishes it as the `build-<branch>` release.
Locally: `./gradlew assembleDebug` (Android SDK required). Desktop tests: `sh tools/test_disc_scanner.sh`.

## License

GPL-3.0-or-later. Third-party code keeps its license: see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
