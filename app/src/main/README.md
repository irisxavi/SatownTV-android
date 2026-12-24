# SaTown — Android launcher icons

Drop-in icon set for an Android app. Generated from the SaTown gold monogram on the navy brand background.

## How to install

1. Copy the contents of `res/` into your app module's `src/main/res/` folder
   (merge the `mipmap-*` directories — do **not** overwrite your whole `res/`).
2. Make sure your `AndroidManifest.xml` `<application>` tag references the icons:

   ```xml
   <application
       android:icon="@mipmap/ic_launcher"
       android:roundIcon="@mipmap/ic_launcher_round"
       ... >
   ```

3. Rebuild. Android 8.0+ (API 26+) automatically uses the adaptive icon from
   `mipmap-anydpi-v26/`; older devices fall back to the density PNGs.

## What's included

| File | Purpose |
|------|---------|
| `mipmap-{m,h,xh,xxh,xxx}dpi/ic_launcher.png` | Legacy square icon (48→192 px) |
| `mipmap-{m,h,xh,xxh,xxx}dpi/ic_launcher_round.png` | Legacy round icon |
| `mipmap-{m,h,xh,xxh,xxx}dpi/ic_launcher_foreground.png` | Adaptive foreground layer (108→432 px) |
| `mipmap-{m,h,xh,xxh,xxx}dpi/ic_launcher_background.png` | Adaptive background layer |
| `mipmap-anydpi-v26/ic_launcher.xml` | Adaptive icon definition (API 26+) |
| `mipmap-anydpi-v26/ic_launcher_round.xml` | Round adaptive icon definition |
| `play-store-icon-512.png` | 512×512 Play Store listing icon (upload separately) |

## Density reference

| Bucket | Legacy | Adaptive |
|--------|--------|----------|
| mdpi   | 48 px  | 108 px |
| hdpi   | 72 px  | 162 px |
| xhdpi  | 96 px  | 216 px |
| xxhdpi | 144 px | 324 px |
| xxxhdpi| 192 px | 432 px |

The mark sits inside the 66% adaptive safe zone, so circular, squircle, rounded-square
and teardrop launcher masks all crop cleanly without clipping the tower or sun rays.

The `<monochrome>` layer enables Android 13+ themed (tinted) icons.
