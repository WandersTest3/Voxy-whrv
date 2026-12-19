# Voxy WHRV

Unofficial add-on that makes [Voxy](https://github.com/MCRcortex/voxy) work on Android Minecraft launchers (Fold Craft Launcher, Zalith, PojavLauncher and forks).

> [!IMPORTANT]
> Voxy WHRV is **not** affiliated with or endorsed by MCRcortex. It does **not** include Voxy: install the official Voxy jar yourself.
> Do not report problems you get with Voxy WHRV to the official Voxy issue tracker or Discord. Report them here.

## Requirements

- Minecraft 26.2, Fabric Loader 0.16.0 or newer, Java 25
- [Voxy](https://modrinth.com/mod/voxy) 0.2.19-beta or newer (not included)
- Android: a GL 4.6 renderer plugin. Tested with MobileGlues WHRV (see below) on an Adreno 640.
- Optional: Mod Menu

## What it does

- Loads Android (Bionic) builds of LWJGL zstd, LWJGL LMDB and RocksDB JNI so Voxy storage works on Android.
- Translates Voxy's desktop GLSL to GLSL ES and works around GLES differences (depth sampling, flat varyings, base instance, indirect count draws, buffer mapping).
- Per-fix settings and diagnostics in `config/voxy-whrv.properties` and the Mod Menu screen.

## Repository layout

| Path | Contents | License |
| --- | --- | --- |
| `src/`, `build.gradle` | Voxy WHRV mod | Mod Test3 License V1.0 |
| `natives-build/` | Build scripts for the bundled native libraries and the GLSL translator glue | Mod Test3 License V1.0 (scripts), third-party sources under their own licenses |
| `src/main/resources/natives/` | Prebuilt native libraries | See `THIRD_PARTY_NOTICES.txt` and `licenses/` |
| `MobileGlues-WHRV/` | Modified MobileGlues renderer plugin (separate program, not in the mod jar) | GNU LGPL-2.1 |

### MobileGlues WHRV

This repository also contains **MobileGlues WHRV**, a modified MobileGlues renderer plugin in [`MobileGlues-WHRV/`](MobileGlues-WHRV). It adds GL functions Voxy needs that upstream MobileGlues leaves as stubs. It keeps the MobileGlues license (LGPL-2.1); see [`MobileGlues-WHRV/NOTICE-WHRV.md`](MobileGlues-WHRV/NOTICE-WHRV.md) for its origin and the list of changes.

## Building the mod

Requires JDK 25. Put the Voxy 0.2.19-beta jar in `libs/` and the Minecraft 26.2 client libraries in `mclibs/` (neither is part of this repository), then run `gradle build`.

## Credits

- **MCRcortex** - Voxy (All Rights Reserved, not included)
- **MobileGL-Dev** - MobileGlues (LGPL-2.1)
- **DNAMobileApplications** - MobileGlues plugin towo
- **LWJGL**, **Zstandard**, **xxHash**, **LMDB**, **RocksDB / LevelDB**, **glslang**, **SPIRV-Cross**, **LLVM libc++** - bundled native code, see `THIRD_PARTY_NOTICES.txt`
- **FabricMC** - Fabric Loader and Mixin

## License

Voxy WHRV is licensed under the [Mod Test3 License V1.0](https://github.com/WandersTest3/Mod-Test3-License-V1.0), see `License.txt`. Third-party components keep their own licenses.

Author: Wanders_Test3
