#!/usr/bin/env bash
# Phát hành bản mới cho cơ chế tự cập nhật: build 2 APK release (đã ký) rồi đăng lên repo CÔNG KHAI
# irisxavi/SatownTV-releases. Cần keystore.properties (ký release) và `gh` đã đăng nhập.
# Tag = v<versionName>-<versionCode>, asset = SatownTV-<flavor>-<versionName>-<versionCode>.apk
# (quy ước này được `parseLatestRelease` trong data/AppUpdate.kt đọc — đổi một bên là hỏng bên kia).
set -euo pipefail
cd "$(dirname "$0")/.."
REPO="irisxavi/SatownTV-releases"

NAME=$(grep -E 'versionName *=' app/build.gradle.kts | head -1 | sed -E 's/.*"([^"]+)".*/\1/')
CODE=$(grep -E 'versionCode *=' app/build.gradle.kts | head -1 | sed -E 's/[^0-9]*([0-9]+).*/\1/')
TAG="v${NAME}-${CODE}"
echo "Phát hành $TAG"

[ -f keystore.properties ] || { echo "Thiếu keystore.properties — APK sẽ UNSIGNED, dừng." >&2; exit 1; }
./gradlew assembleTvRelease assembleMobileRelease -q

OUT=build/release-assets; rm -rf "$OUT"; mkdir -p "$OUT"
for f in tv mobile; do
  src="app/build/outputs/apk/$f/release/app-$f-release.apk"
  [ -f "$src" ] || { echo "Không thấy $src (unsigned?)" >&2; exit 1; }
  cp "$src" "$OUT/SatownTV-$f-$NAME-$CODE.apk"
done

gh release create "$TAG" "$OUT"/*.apk --repo "$REPO" --title "SatownTV $NAME ($CODE)" --notes "Bản $NAME, versionCode $CODE. Mã nguồn (GPL-3.0): https://github.com/irisxavi/SatownTV-android"
