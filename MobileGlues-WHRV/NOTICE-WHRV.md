# MobileGlues WHRV (2.0.1-whrv.2)

This folder is a **modified copy of MobileGlues**, kept in this repository next to Voxy WHRV. It is a separate program from the Voxy WHRV mod and is **not** part of the mod jar.

## Origin

- MobileGlues core: https://github.com/MobileGL-Dev/MobileGlues (version 2.0.1), by MobileGL-Dev.
- Plugin app: https://github.com/DNAMobileApplications/MobileGlues-plugin-towo (2.0.21), based on https://github.com/MobileGL-Dev/MobileGlues-plugin.
- `SimpleFPEWrapper/` comes from the towo plugin repository unchanged and is not used by the build.

## License

GNU LGPL-2.1, see [LICENSE](LICENSE). The Mod Test3 License of Voxy WHRV does **not** apply to this folder.
The plugin app also uses Miuix (Apache License 2.0), see [README.md](README.md).

## Changes by Wanders_Test3

The full diff against upstream MobileGlues 2.0.1 is [WHRV_vs_upstream_2.0.1.patch](WHRV_vs_upstream_2.0.1.patch).

- `glGetBufferSubData` / `glGetBufferSubDataARB` implemented (upstream stubs).
- `glClearBufferData` / `glClearBufferSubData` implemented (upstream stubs).
- Advertises `GL_ARB_clear_buffer_object` and `GL_WHRV_mobileglues`.
- Depth textures forced to a valid filter on GLES.
- `glBlitFramebuffer` error logging and a native crash log attempt (`whrv_crash.log`).
- App renamed to "MobileGlues WHRV" (`me.wanderstest3.mobilegluewhrv`), arm64-v8a only, version 2.0.1-whrv.2.
- The upstream signing keystore and certificates were removed. Builds must be signed with your own key.

This is an unofficial build. Do not report its problems to MobileGL-Dev or to the towo plugin author.
