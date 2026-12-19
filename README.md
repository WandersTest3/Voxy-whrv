# Voxy-whrv

Compatibility mod for Voxy on Android launchers (FCL, Zalith, Pojarush). Fabric, Minecraft 26.2, Voxy 0.2.19-beta.

## Layout

- `/` — Voxy WHRV mod source (Fabric). Version in `gradle.properties`.
- `MobileGlues-WHRV/` — MobileGlues WHRV 2.0.1-whrv.2 renderer plugin (Android app + native core).
  - `MobileGlues-WHRV/WHRV_vs_upstream_2.0.1.patch` — the WHRV changes against upstream MobileGlues 2.0.1.

## MobileGlues WHRV

Based on https://github.com/MobileGL-Dev/MobileGlues (2.0.1) and the plugin app from https://github.com/DNAMobileApplications/MobileGlues-plugin-towo. The signing keystore is not part of the repository; provide your own as `MobileGlues-WHRV/keystore.jks` and set `SIGNING_STORE_PASSWORD` and `SIGNING_KEY_PASSWORD`.

## License

See `License.txt`. MobileGlues keeps its original license (`MobileGlues-WHRV/MobileGlues/LICENSE`).
