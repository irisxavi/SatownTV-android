# SatownTV

Custom Jellyfin media client viết bằng Jetpack Compose, có hai flavor: **`tv`** (điều khiển bằng D-pad) và **`mobile`** (cảm ứng). Glassmorphism dark theme, phát qua ExoPlayer/Media3 và ưu tiên direct-play để phụ đề luôn khớp hình.

## Thiết bị đích

- **Flavor `tv` chạy trên XREAL Beam** (thiết bị companion của kính AR, Android 11, không có leanback), không phải Android TV. Manifest TV đã khai leanback `required="false"`. Cũng đã thử trên FPT Play Box S (Android 10).
- **Flavor `mobile`** thử trên Pixel Fold (Android 17) và các điện thoại thông thường.
- Min SDK 26. App ID: `io.satown.tv` (TV) / `io.satown.mobile` (Mobile). Tên hiển thị trên launcher là "SatownTV" ở cả hai.

## Tính năng

| Tính năng | TV | Mobile |
|---|---|---|
| Đăng nhập Jellyfin (hỗ trợ cả Jellyfin 12, bỏ kiểu xác thực cũ) | có | có |
| Duyệt phim / series, lọc thể loại, tìm kiếm | có | có |
| Thư viện đầy đủ (không gộp vào bộ sưu tập), Box Sets, Xem sau | có | có |
| Hero đa dạng (trộn gợi ý và mẫu ngẫu nhiên toàn thư viện) | có | có |
| Direct-play file gốc, tự lui sang HLS khi lỗi | có | có |
| Phụ đề chính + phụ song song, chỉnh style, offset thời gian riêng từng phim | có | có |
| Chọn audio track, chất lượng video, tốc độ phát (Mobile) | có | có |
| Tab **Phân cảnh** (lưới ảnh chương, bấm để tua tới) | có | có |
| Thông số hình ảnh và âm thanh (4K, HDR, Dolby, DTS…) trong chi tiết phim và danh sách tập | có | có |
| Tab **Diễn viên** trong chi tiết phim, bấm để xem các phim của người đó | có | có |
| **Đánh dấu đã xem** trên tập, nút **Xem tiếp** theo tập đang dở | có | có |
| Bỏ qua Intro/Credits, tự chuyển tập kế tiếp | có | có |
| Resume đa thiết bị, sync tiến trình xem | có | có |
| Giải mã Dolby (AC3/E-AC3), DTS, TrueHD ngay trong app bằng FFmpeg | có | có |
| Chọn cách phát Dolby/DTS: gửi thẳng HDMI, app giải mã, hoặc server chuyển AAC | có | không |
| Mở app bằng deep link `satowntv://open` (cho Home Assistant) | có | không |
| **Tải về** để xem offline (phim và cả series), pause/resume | không | có |
| **MediaSession**: điều khiển màn khoá, notification, nút tai nghe | không | có |
| Picture-in-Picture, gesture vuốt tua/độ sáng/âm lượng | không | có |
| Bottom nav thanh nổi kính mờ (Haze) | không | có |
| Jellyseerr: yêu cầu nội dung chưa có | không | có |
| Hiển thị phiên bản + mã commit trong app | có | có |

## Build và chạy

1. Mở thư mục dự án trong **Android Studio** (Ladybug trở lên) hoặc dùng Gradle wrapper. Chờ Gradle sync.
2. Chọn build variant: `tvDebug` (XREAL Beam / thiết bị TV) hoặc `mobileDebug` (điện thoại, máy tính bảng).
3. Dòng lệnh: `./gradlew assembleTvDebug assembleMobileDebug`.
4. Unit test (JVM, không cần thiết bị): `./gradlew testTvDebugUnitTest`.
5. Bản release ký bằng keystore đặt ngoài repo (đọc từ `keystore.properties` hoặc biến môi trường). Thiếu thông tin ký thì APK ra dạng UNSIGNED, không lặng lẽ dùng debug key.

CI (GitHub Actions) chạy test, build hai flavor và lint.

## Cấu trúc project

```
app/src/
├─ main/java/io/satown/tv/
│  ├─ SatownApp.kt               → Application — cấu hình Coil image cache
│  ├─ data/
│  │  ├─ Models.kt               → Movie, ContentRow, RowKind, ContentType
│  │  ├─ MetadataCache.kt        → Disk cache (satown_metadata_v2.json)
│  │  ├─ jellyfin/
│  │  │  ├─ JellyfinService.kt   → Retrofit API interface
│  │  │  ├─ JellyfinModels.kt    → DTOs (auth, playback, items, streams)
│  │  │  ├─ JellyfinClient.kt    → OkHttpClient factory
│  │  │  ├─ JellyfinRepository.kt→ Data access — content queries, playback, subtitle lookup
│  │  │  └─ JellyfinSession.kt   → Token persistence (SharedPreferences)
│  │  └─ jellyseerr/
│  │     ├─ JellyseerrService.kt → Retrofit API interface
│  │     ├─ JellyseerrModels.kt  → DTOs search / request
│  │     ├─ JellyseerrRepository.kt → Submit request workflow
│  │     └─ JellyseerrSession.kt → Cookie jar (connect.sid)
│  └─ ui/
│     └─ HomeViewModel.kt        → StateFlow state management (shared cả 2 flavor)
│
├─ tv/java/io/satown/tv/
│  ├─ MainActivity.kt
│  └─ ui/
│     ├─ LoginScreen.kt          → Đăng nhập Jellyfin (D-pad + soft keyboard)
│     ├─ HomeScreen.kt           → Navigation chính (pill nav phong cách mobile)
│     ├─ PlayerScreen.kt         → Media3 HLS player + rating overlay + sub/audio
│     ├─ SeriesBrowserScreen.kt  → Season / episode browser
│     ├─ LibraryScreen.kt        → Toàn bộ thư viện
│     ├─ BoxSetScreen.kt         → Bộ sưu tập
│     ├─ WatchlistScreen.kt      → Xem sau
│     ├─ AllMoviesScreen.kt      → View all row
│     ├─ MovieDetailModal.kt     → Chi tiết phim
│     ├─ SearchOverlay.kt        → Tìm kiếm
│     ├─ theme/                  → TV MaterialTheme + bảng màu glassmorphism
│     └─ components/             → TopNav, ContentRow, FeaturedHero, MovieCard, …
│
└─ mobile/java/io/satown/tv/
   ├─ MainActivity.kt
   └─ ui/
      ├─ LoginScreen.kt          → Đăng nhập
      ├─ HomeScreen.kt           → Floating pill nav + blur backdrop
      ├─ PlayerScreen.kt         → ExoPlayer + controls cảm ứng + rating overlay
      ├─ MovieDetailModal.kt     → Chi tiết phim + nút Tải về
      ├─ SeriesBrowserScreen.kt  → Hero cover + info + season tabs + danh sách tập
      ├─ DownloadsScreen.kt      → Danh sách phim đã tải, progress bar, offline play
      ├─ RequestScreen.kt        → Jellyseerr — yêu cầu nội dung chưa có
      ├─ data/DownloadRepository.kt → Engine tải OkHttp + Range, pause/resume
      ├─ theme/                  → Material 3 theme
      └─ components/             → ContentRow, FeaturedHero, MovieCard, SatownLoadingScreen, …
```

## Stack

| Hạng mục | Thư viện |
|---|---|
| UI | Jetpack Compose, TV Material 3, Material 3 |
| State | ViewModel + StateFlow (MVVM) |
| HTTP | Retrofit 2 + OkHttp |
| JSON | kotlinx-serialization |
| Image | Coil 2 (25% RAM + 256 MB disk cache) |
| Video | Media3 ExoPlayer + HLS |
| Download | OkHttp + HTTP Range tự quản (pause/resume) |
| Build | AGP 8.7.3, Kotlin 2.0.21, JVM 17 |

## Luồng dữ liệu

```
MainActivity
  └─ HomeViewModel (shared)
       ├─ JellyfinRepository  ←  JellyfinSession (SharedPrefs)
       │        └─ JellyfinService (Retrofit) → Jellyfin Server
       ├─ MetadataCache  (disk cache)
       ├─ JellyseerrRepository  ←  JellyseerrSession (cookie jar)
       │        └─ JellyseerrService (Retrofit) → Jellyseerr Server
       └─ DownloadRepository  (mobile only)
                └─ OkHttp (Range) → thư mục app-private: video .mp4 + phụ đề .srt
```

**Caching strategy:** load từ disk cache ngay lập tức → luôn fetch ngầm từ server khi mở app để đảm bảo dữ liệu mới nhất. Nếu request lỗi, giữ nguyên dữ liệu cũ.

## Playback workflow

1. `GET /Items/{id}/PlaybackInfo` — lấy danh sách media stream + `playSessionId`.
2. Fetch fresh `playbackPositionTicks` từ server (`GET /Users/{uid}/Items/{id}?Fields=UserData`) để đảm bảo resume đúng trên đa thiết bị.
3. Build HLS URL: `/Videos/{id}/master.m3u8?api_key=…&mediaSourceId=…&videoCodec=h264,hevc,mpeg4,av1&audioCodec=aac,mp3`
4. Extract subtitle streams → `/Videos/{id}/{sourceId}/Subtitles/{index}/0/Stream.{ext}`
5. Resume từ `playbackPositionTicks` (1 tick = 100ns → ÷ 10,000 = ms).
6. Report progress: `POST /Playback/Start` → `/Playback/Progress` (mỗi 10s) → `/Playback/Stopped`.
7. HEVC fallback: nếu lỗi decoder (error 4003), tự retry với `videoCodec=h264,mpeg4&requireAvc=true`.

## Download offline (Mobile)

- Engine OkHttp + HTTP Range tự quản (không dùng DownloadManager): tải dở là file `.part`, hoàn tất mới đổi tên; pause giữ `.part`, resume dùng `Range`; tự retry với backoff; sống sót qua app kill và khoá màn hình.
- Lưu trong thư mục app-private (`getExternalFilesDir`), không phải Downloads công cộng; đổi lại file không hiện trong app Files và mất khi gỡ app.
- Phụ đề tải theo track user chọn; âm thanh phát offline theo ngôn ngữ đã chọn lúc tải.
- Có "Tải series" (đi qua mọi mùa, bỏ qua tập đã tải).
- Phát offline qua `file://`, phụ đề đã tải hiện đúng.

## Rating overlay

Hiện khi video bắt đầu phát thực sự (không hiện trong lúc buffer), 15 giây/lần, xuất hiện lại mỗi 45 phút xem liên tục. Chạy 3 pha kiểu Netflix với animation fade + slide (`AnimatedContent`): 5s đầu **Bạn đang xem "tên phim"** → 5s kế **Phân loại nội dung** (`OfficialRating`; trống thì nhảy pha) → 5s cuối **Satown Studio**. Mobile chạm panel để ẩn sớm.

## Ghi chú kỹ thuật (tham khảo khi tối ưu)

### Player

| Vấn đề | Giải pháp hiện tại | Hướng tối ưu |
|---|---|---|
| Subtitle timing offset | Parse SRT thủ công → lookup `position - offsetMs` | ExoPlayer chưa có API offset built-in; cách này là tốt nhất hiện tại |
| Primary sub style sau offset | Feed cues vào `SubtitleView` bằng `Cue.Builder().setText()` | Cue không có style riêng → font/size theo user default của device |
| Buffer mạng yếu | `setBufferDurationsMs(30s, 5min, 5s, 10s)` + `setPrioritizeTimeOverSizeThresholds` | Tăng thêm nếu cần, hoặc dùng `AdaptiveTrackSelection` custom |
| HEVC 10-bit lỗi | Auto-retry với `videoCodec=h264,mpeg4&requireAvc=true` | Thêm MediaCodec capability check trước khi play |
| Multi-device resume | Fetch fresh `UserData.playbackPositionTicks` mỗi lần play | Có thể cache + invalidate theo session |
| Download subtitle | OkHttp đồng bộ ngay khi enqueue | Nên retry nếu fail, thêm indicator "phụ đề đã tải" |

### Download offline

| Thành phần | Nơi lưu | Ghi chú |
|---|---|---|
| Video | thư mục app-private, `<title>_<id8>.mp4` | OkHttp + Range, pause/resume |
| Subtitle | cùng thư mục, `<id>.srt` | tải theo track user chọn |
| Metadata | `SharedPreferences("satown_downloads")` | JSON qua kotlinx-serialization |

### Subtitle flow

```
User chọn track (index i)
  └─ subtitleUrls[i].url  →  primarySubUrl (state)
       └─ LaunchedEffect fetch SRT → primaryCues: List<SubCue>
            └─ Polling loop: adjPos = position - subtitleTimingOffsetMs
                  └─ primaryCues.firstOrNull { adjPos in startMs..endMs }
                        └─ SubtitleView.setCues([Cue.Builder().setText(text)])

Khi primaryCues rỗng (timing = 0, chưa chọn track):
  └─ ExoPlayer onCues → SubtitleView.setCues(cueGroup.cues) [built-in]
```

### Rating overlay timing
- Hiện khi `isPlaying` lần đầu (poll 200ms)
- Auto-ẩn sau 15s (countdown không hiện)
- Hiện lại mỗi 45 phút **xem thực** (accumulated time khi `player.isPlaying`)
- Có thể dismiss bằng cách tap (mobile) / D-pad (TV)

## Changelog

### v1.14 và sau đó (2026-08 đến 2026-12)
- **Phân cảnh** (tab ảnh chương) và **Diễn viên** (bấm để xem phim của người đó), cả hai flavor.
- **Màn series**: đánh dấu tập đã xem, nút Xem tiếp, tải cả series (Mobile).
- **MediaSession** cho Mobile; **bottom nav thanh nổi kính mờ** (Haze).
- Thư viện hiện đủ phim (tắt gộp phim vào bộ sưu tập); hero trộn mẫu ngẫu nhiên toàn thư viện.
- Tải về chạy nền ổn định khi khoá màn hình; phụ đề offline hiện đúng; offset sub lưu riêng từng phim.
- Lui HLS khi gặp lỗi 2000 (fMP4); tắt Spatial Audio trong player để phim 5.1 không bị câm; tuỳ chọn Dolby chuyển AAC.
- Hỗ trợ Jellyfin 12; deep link `satowntv://open`; banner Android TV; hiển thị phiên bản và mã commit.
- Hạ tầng: Gradle wrapper, CI, 69 unit test JVM, ký release v2+v3, TV không còn bắt buộc leanback.


### v1.13 (TV + Mobile, 2026-07)
- **Ổn định buffering** — chuỗi fix player: (1) HLS segment fMP4 (`SegmentContainer=mp4`) thay TS → hết glitch định kỳ với HEVC; (2) `adoptSession()` cập nhật `playSessionId` sau mỗi lần đổi audio/re-resolve → không còn `reportPlaybackStart` giết nhầm session mới (bug "[q] command received" trong ffmpeg log, xem ~20s rồi treo); (3) keep-alive report progress mỗi 10s vô điều kiện; (4) buffer 10s/30s + trần 48MB (hết OOM force-close, không deadlock); (5) GỠ watchdog restart-on-buffering — nó kill+restart trước khi first segment (do server `-probesize 1G` chậm) → vòng lặp reload khiến video không bao giờ phát.
- **Sub timing bám seek** — poll loop chỉ đọc `currentPosition` khi `STATE_READY` (tránh StandaloneMediaClock drift lúc BUFFERING) + `onPositionDiscontinuity` cập nhật sub tức thì sau seek. Seek là client-side trên playlist full-duration nên không restart session.

### v1.12 (TV + Mobile, 2026-07)
- **Fix "xem ~20s rồi spinner mãi"** — progress chỉ được report khi đang phát; buffer đầy/pause lâu → Jellyfin không được ping → kill transcode job → segment kế tiếp treo vô hạn. Giờ keep-alive ticker report **mỗi 10s vô điều kiện** (kể cả pause/buffering, gửi `IsPaused` đúng). Buffer tinh chỉnh: 10s/30s + trần 48MB (khoảng lặng tải tối đa ~20s, không deadlock byte-cap).
- **Menu cài đặt phụ đề** — Mobile: mục "Phụ đề" trong tab Tài khoản (AccountSheet); TV: "Cài đặt phụ đề" trong menu avatar (dialog D-pad, bấm OK xoay vòng giá trị). Tùy chỉnh: **cỡ chữ** (4 mức), **màu chữ** (trắng/vàng/cyan/xanh lá), **nền chữ** bật/tắt, **viền/đổ bóng/không**, **font** (sans/serif/mono), và **ngôn ngữ sub mặc định** (Tiếng Việt/Tiếng Anh/Theo server/Tắt). Lưu trong `SubtitleStylePrefs` + `session.preferredSubtitleLanguage`, áp dụng cho lần phát kế tiếp.
- **Render `<i>/<b>` trong SRT** — parseSrt giữ thẻ nghiêng/đậm (strip tag khác), render qua `HtmlCompat.fromHtml` vào Cue → sub in nghiêng hiển thị đúng thay vì mất định dạng.

### v1.11 (Mobile, 2026-07)
- **Rating overlay 3 pha kiểu Netflix** (TV + Mobile) — 5s "Bạn đang xem + tên phim" → 5s phân loại nội dung → 5s Satown Studio; chuyển pha bằng `AnimatedContent` fade + slide; rating trống tự nhảy pha.
- **Download engine mới — OkHttp + HTTP Range** (thay Android DownloadManager): **Pause/Resume** thật sự (tạm dừng giữ file `.part`, tiếp tục nối đúng byte đang dở qua `Range: bytes=N-`); **rớt mạng tự retry** (5 lần, backoff, resume từ byte dở — hết cảnh mất download giữa chừng); app bị kill giữa chừng → entry chuyển **Tạm dừng**, mở lại bấm ▶ chạy tiếp; lỗi hẳn → nút ↻ thử lại.
- **Download theo lựa chọn trên detail** — nút Tải về giờ dùng đúng **sub** user chọn trên banner (kể cả "Tắt" = không tải sub; không chọn = auto VI→EN) và lưu **audio language** đã chọn để pre-select khi phát offline (file gốc chứa đủ track).
- **UI Downloads**: nút ⏸ khi đang tải, ▶ khi tạm dừng, ↻ khi lỗi; nhãn "Tạm dừng • x%"; progress bar giữ nguyên khi pause.


### v1.10 (2026-07)

**Security hardening (chuẩn bị release):**
- **Tắt HTTP logging ở release** — `HttpLoggingInterceptor` gate `BuildConfig.DEBUG`; trước đó mọi URL chứa `api_key=<token>` bị log ra logcat ở bản release (rò rỉ credential).
- **`allowBackup="false"`** — token Jellyfin + cookie Seerr trong SharedPreferences không còn trích xuất được qua `adb backup` / Google auto-backup.
- **R8 bật cho release** — `isMinifyEnabled` + `shrinkResources` + proguard rules đầy đủ (kotlinx-serialization DTO, Retrofit, OkHttp) + `-assumenosideeffects Log.v/d/i/w` tự loại mọi log còn sót. Đã verify `assembleRelease` cả 2 flavor.
- Đã audit sạch: không hardcoded secret, không TLS bypass, password không persist. Release ký bằng keystore riêng, đặt ngoài repo.

**Player A/V + subtitle sync (TV + Mobile):**
- **Fix "tiếng tua lùi / hình đứng" sau đổi audio** — gỡ `CLOSEST_SYNC` (seek về keyframe cũ làm audio phát lại đoạn trước); dùng seek EXACT + `setAllowedVideoJoiningTimeMs(0)` (mặc định ExoPlayer cho audio chạy trước video tới 5s khi restart — thủ phạm "tiếng chạy hình đứng"). Giờ sau đổi audio: buffer spinner ngắn → hình + tiếng vào cùng lúc, đúng vị trí.
- **Fix sub lệch khi seek liên tục** — poll loop chỉ đọc `currentPosition` khi `STATE_READY`; trong BUFFERING sau seek (HLS transcode buffer nhiều giây) StandaloneMediaClock trôi theo wall-clock → vị trí ảo. Vị trí sau seek do `onPositionDiscontinuity` cập nhật. Gỡ cơ chế `hasPlayedOnce` cũ (thừa).
- **Fix triệt để "tiếng lặp lại, hình đứng chờ" khi đổi audio (ngẫu nhiên)** — race trong trình tự reload: `setMediaItem` → `prepare()` (bắt đầu load từ t=0, request segment 0 → Jellyfin start transcode t=0) → `seekTo()` mới hủy. Đổi sang `setMediaItem(mediaItem, startPositionMs)` + `prepare()` — load thẳng đúng vị trí, không đụng segment 0, không còn cửa sổ race (TV + Mobile).
- **Fix player force-close (OOM) khi đang load** — buffer ExoPlayer nằm trên Java heap; mobile cấu hình 5 phút + `prioritizeTimeOverSizeThresholds(true)` (bỏ trần bytes) ≈ 375MB, TV dùng trần mặc định ~131MB — quá heap limit TV box. Giờ cả 2 flavor: maxBuffer 50s + trần cứng `setTargetBufferBytes(32MB)`.
- **Fix glitch định kỳ ~10-15p/lần với phim HEVC — chuyển HLS sang fMP4** (`SegmentContainer=mp4` + `MinSegments=1` + `BreakOnNonKeyFrames=True`): trước đây HEVC bị copy vào segment TS — tổ hợp Apple HLS spec cấm, jellyfin-web chỉ cho trên Tizen/webOS — gây lỗi timestamp định kỳ trên ExoPlayer Android (tiếng lặp, hình đứng giữa chừng dù không seek).
- **Fix gốc rễ "tiếng lặp lại khi đổi audio" — `AllowAudioStreamCopy=false`** (tham khảo jellyfin-android/jellyfin-androidtv): combo video-transcode + audio-COPY khi ffmpeg `-ss` giữa file khiến audio copy bắt đầu từ keyframe nguồn trước điểm seek → thừa vài giây nội dung cũ. Mọi restart giữa file (đổi audio/quality) giờ ép re-encode audio để cắt chính xác; đồng thời pause + chốt vị trí ngay khi bấm chọn (pattern `getStateAndPause`) thay vì để stream cũ chạy tiếp lúc chờ PlaybackInfo (TV + Mobile).
- **Fix "Tắt phụ đề" TV vẫn hiện sub** — fallback native `onCues` render track ExoPlayer tự chọn khi `primaryCues` rỗng; giờ guard `primarySubUrl != null` + xóa cues treo ngay khi tắt. Mobile vá 2 lỗ tương tự (cue treo khi tắt + fallback render khi chưa chọn track nào).

### v1.9 (2026-07)
- **Player mobile redesign** — bố cục mới giống trình phát tham khảo: top bar (back · tiêu đề · Xoay màn hình), giữa (lùi 10s · play/pause · **tập sau** · tiến 10s), dưới (thời gian + seek + hàng tùy chọn: Phụ đề · Âm thanh · Tốc độ · Tỉ lệ · Chất lượng). Bấm **Phụ đề/Âm thanh** mở đúng tab tương ứng (`TrackBottomSheet` nhận `initialTab`).
- **Player mobile — tính năng mới**: **Playback Speed** (cycle 0.5×–2× qua `setPlaybackSpeed`), **Video scaling** (Vừa khung ↔ Lấp đầy), **Xoay màn hình** (`requestedOrientation`), nút **Tập sau** (mờ khi không có).
- **Dấu tick neon dùng chung** — `components/NeonCheck.kt` (Mobile) + `theme/Neon.kt` (TV): check cyan phát sáng (2 lớp glow + nét). Thay mọi ✓ "đã chọn" trong track sheet của player cả 2 bản.
- **TV — TopNav pill chọn viền gradient + glow** — `ClickableSurfaceDefaults.border` gradient NeonCyan→NeonPurple + `shadow` neon; bỏ clip container để glow không bị cắt. Đồng bộ style với tab mobile.
- **Đồng bộ palette TV** — token `AccentPurple` (tím-xanh) + `FeaturedHero` viền gradient áp sẵn cho TV từ đợt bỏ sắc hồng.

### v1.8 (Mobile, 2026-07)
- **Chuyển Yêu cầu & Tải về vào AccountSheet** — 2 tab này rời khỏi bottom nav (PillNav giờ còn 4: Phim lẻ / Phim bộ / Thư viện / Sưu tập). Trong mục quản lý user thêm 2 tab cạnh "Xem sau": **Yêu cầu** (`RequestScreen`) và **Tải về** (`DownloadsScreen`, chỉ hiện khi `downloadRepo != null`), nhúng trong Box cao 560dp. Bỏ case 4/5 trong `when(selectedTab)` của HomeScreen.
- **Báo mất kết nối máy chủ** — `repo.checkConnection()` (gọi `getItems(limit=1)` không nuốt lỗi) chạy song song với fetch; nếu không lấy được data nào và ping fail → banner đỏ "Không kết nối được máy chủ — đang xem dữ liệu đã lưu" + nút "Thử lại" dưới app bar; tự ẩn khi kết nối lại. OkHttp `connectTimeout` giảm 10s→5s để báo nhanh (~5s thay vì ~20s).

### v1.7 — Liquid Glass UI (Mobile, 2026-07)
- **Hệ thống style dùng chung** — thêm `theme/LiquidGlass.kt`: token neon (`NeonCyan #3BE1FF`, `NeonPurple #A46BFF`), nền kính **đục** `GlassFill/Soft/Strong`, gradient viền `NeonBorderGradient(Soft)`, và modifier `liquidGlass()` / `liquidGlassActive()` / `neonGlow()`.
- **`neonGlow` dual-tone** — dùng `shadow` với `ambientColor = tím` + `spotColor = cyan` → quầng sáng pha cả tím/xanh (thay vì một màu). Fill kính phải ĐỤC, nếu trong mờ thì bóng glow lọt qua thành mảng tối bên trong (bug "đường đen" ở search field).
- **Component kính** — `components/GlassButton.kt` (`GlassPrimaryButton` gradient, `GlassSecondaryButton` kính mờ, `GlassIconButton` tròn), `components/GlassSwitch.kt` (track gradient + thumb trắng, sẵn dùng khi có settings).
- **Đã áp**: Tabs (`CategoryPills` — pill chọn viền gradient), **bottom nav** (`PillNav` — segmented, tab chọn viền gradient + glow), Search field (`SearchOverlay` — đổi `OutlinedTextField`→`BasicTextField` trong Box kính, hết ô nền đen), Text field + nút Đăng nhập (`LoginScreen`), Select audio/sub + nút hành động Xem sau/Đánh dấu/Tải về (`MovieDetailModal`), Modal confirm (`RequestScreen` — `AlertDialog`→custom Dialog viền gradient + nút Hủy/Gửi kính). (Card Server/Dữ liệu phim trong AccountSheet giữ nền phẳng theo yêu cầu.)
- **Bỏ sắc hồng** — token `AccentPurple` `#C15CD6` (magenta) → `#9D5CFF` (tím-xanh); mọi nút tô tím đặc (Downloads play, Player/Series "Xem ngay", Request/Seerr login) đổi sang `AccentGradient` (tím→cyan). Áp cho cả TV (đồng bộ, ít hồng hơn).
- **Fix popup chi tiết bị nhân đôi** — `MovieDetailModal` bị render 2 lần khi mở từ Thư viện/Bộ sưu tập (`LibraryScreen`/`BoxSetScreen` tự render thêm ngoài bản global của HomeScreen) → 2 bottom sheet chồng nhau. Bỏ bản trong 2 màn con; bản global chỉ render khi không mở AccountSheet (`isDetailOpen && !showAccountSheet`) để AccountSheet tự lo bản của nó. Luôn chỉ 1 sheet.

### v1.6 (2026-07)
- **Mobile — FeaturedHero tràn lên tận đỉnh** — đổi layout home từ `Column` (app bar đẩy content xuống) sang overlay `Box`: content full màn hình, `TopAppBar` vẽ đè lên trên nên nút User luôn chạm được. Hero cao thêm `topInset` = chiều cao app bar (gồm status bar, đo bằng `onSizeChanged` đặt trước `statusBarsPadding`) → ảnh tràn lên sau app bar, tên phim + nút Play giữ nguyên vị trí. App bar trong suốt + scrim tối ở tab hero cho dễ đọc; các tab khác `padding(top)`. Guard: không có featured thì LazyColumn chừa `top` để pills không bị che.
- **TV — banner immersive tràn lên sau TopNav** — đổi layout home từ `Column` (nav đẩy content xuống) sang overlay `Box`: content full màn hình, `TopNav` vẽ đè lên trên. `FeaturedHero` cao thêm `topInset` = chiều cao nav (đo bằng `onSizeChanged`) để ảnh tràn lên sau nav mà phần hiển thị vẫn giữ nguyên. Thêm scrim tối sau nav cho dễ đọc; Library/BoxSet vẫn `padding(top)` để không bị che.
- **TV — fix D-pad focus 2 chiều giữa hero và nav** — hero tràn lên nên focus search theo hình học không tự tìm được nhau. Redirect thủ công: hero `focusProperties { up = navFirstFocus }` (→ pill đầu), nav `focusProperties { down = heroFocus }` gắn cả pill/search/avatar (→ hero). `downFocus` chỉ set khi hero đang hiển thị để tránh crash "FocusRequester not initialized" lúc mở Library/BoxSet.
- **TV — dấu tick audio đang chọn** — thêm state `selectedAudioIndex` (mặc định = track `isDefault`), truyền vào `TrackPanel` → `TrackItem` hiện ✓; reset về track mặc định khi sang tập mới.
- **Mobile — fix banner "mất đầu"** — `AsyncImage` backdrop thêm `alignment = TopCenter` để neo mép trên, không crop cắt đầu nhân vật với ảnh dọc.

### v1.5 (2026-07)
- **Next episode auto-play** — khi tập kết thúc, hiện overlay "Tập tiếp theo" với đếm ngược 10s; bấm "Xem ngay" hoặc chờ tự động; "Dừng lại" để thoát; chuyển season tự động khi hết season hiện tại (TV + Mobile)
- **Fix double-countdown khi chuyển tập** — `activeStreamUrl` không sync khi `streamUrl` param đổi sang tập mới, khiến `isEnded` giữ `true` từ tập trước → tập kế vừa load đã đếm ngược ngay. Thêm `LaunchedEffect(streamUrl)` sync `activeStreamUrl` + reset `isEnded`/`hasPlayedOnce`/`retryPositionMs` mỗi khi vào tập/phim mới (không kích hoạt khi đổi audio/quality vì các thao tác đó set `activeStreamUrl` trực tiếp) (TV + Mobile)

### v1.5.1 — debug pass (2026-07)
- **Fix đổi audio trên TV** — TV vẫn dùng `TrackSelectionOverride` (không có tác dụng vì Jellyfin HLS chỉ 1 audio rendition/session); chuyển sang `resolveAudioSwitch()` re-resolve session như Mobile. Đồng thời gỡ biến `scope` thừa và bổ sung `import kotlinx.coroutines.launch` còn thiếu.
- **Fix overlay "Tập tiếp theo" trên TV không nhận focus remote** — thêm `FocusRequester` cho nút "Xem ngay", tự focus khi overlay hiện.
- **Bỏ gọi PlaybackInfo lần 2 trong `play()`** — `resolvePlayInfo()` giờ trả về luôn `audioStreams`/`subtitleStreams`; tránh negotiate thừa 1 transcode session mỗi lần phát.
- **Overlay next-episode trên Mobile chặn tap xuyên** — thêm `detectTapGestures` để không chạm nhầm controls phía dưới.
- **Dọn dead code** — gỡ `nowPlayingMovie` StateFlow (khai báo nhưng không nơi nào observe).

### v1.4 (2026-07)
- **Audio/Sub pre-selector trên detail screen** — bấm nút Audio / Sub trên banner phim để chọn track trước khi phát; bấm Play sẽ mở đúng track đó ngay từ đầu; mặc định nếu không chọn (Mobile). TV không cần — đã có track panel trong player.
- **Nút play trắng transparent 20%** — đổi từ gradient tím/xanh sang trắng mờ, hoà với backdrop phim hơn (Mobile)
- **Fetch tracks sớm** — `openDetail()` gọi PlaybackInfo ngay lập tức, không phải chờ bấm Play

### v1.3 (2026-06)
- **Đổi audio track hoạt động** — re-resolve PlaybackInfo session với `AudioStreamIndex` mới thay vì append URL param; Jellyfin transcode đúng audio track được chọn, player resume từ vị trí hiện tại (Mobile ✅, TV chưa test)
- **`hasPlayedOnce` persist qua stream reload** — chuyển sang `remember { mutableStateOf }` ở Composable scope, sub không bị lệch khi đổi audio/quality (TV + Mobile)
- **Jellyseerr TV request fix** — request phim bộ tự fetch danh sách seasons + `tvdbId`, không còn HTTP 500 (TV + Mobile)
- **Nút "Đã xem" / "Đánh dấu"** — gọi `POST /PlayedItems/{id}` để mark trên Jellyfin server; phim tự ẩn khỏi row "Mới nhất" ngay lập tức (TV + Mobile)
- **Play button lên banner** — nút Play dạng circle gradient ở giữa backdrop; hàng dưới chỉ còn Xem sau / Đánh dấu / Tải về, mỗi nút `weight(1f)` chia đều (Mobile)
- **Không ép sub mặc định** — nếu không có track VI và server không đánh `isDefault`, player bắt đầu không có sub; user tự chọn trong menu (TV + Mobile)

### v1.2 (2026-06)
- **Subtitle timing fix** — dùng `hasPlayedOnce` guard: không đọc `currentPosition` trong initial STATE_BUFFERING (ExoPlayer StandaloneMediaClock drift khiến sub sớm hơn thoại); sau lần phát đầu tiên luôn update kể cả mid-seek buffering (TV + Mobile)
- **Subtitle request luôn `.srt`** — Jellyfin convert ASS/VTT server-side; `parseSrt()` luôn parse được, manual timing chính xác (TV + Mobile)
- **Menu sub tick đúng track** — `selectedSubtitleIndex` đồng bộ khi auto-select; `TrackItem` TV nhận `isSelected`; thêm option "Tắt" primary sub TV (TV + Mobile)
- **SRT pre-fetch** — fetch SRT trong `play()` trước khi mở player, giảm độ trễ sub lần đầu (TV + Mobile)
- **`onPositionDiscontinuity` TV** — sub update ngay sau seek D-pad, không chờ poll 100ms (TV)
- **Gesture seek ±10s** — vuốt ngang cố định +10s / -10s, bỏ free-style nhiều phút (Mobile)

### v1.1 (2026-06)
- **FeaturedHero pager** — 5 phim đề xuất, tự động chuyển mỗi 5 giây, dot indicator; ảnh backdrop canh giữa khi crop (TV + Mobile). Mobile: vuốt trái/phải. TV: D-pad ← →
- **"Tiếp tục xem"** — click phim lẻ phát luôn không qua màn chi tiết; series vào trang series; các row khác vào trang detail như bình thường (TV + Mobile)
- **Tìm kiếm → chi tiết** — click phim trong kết quả tìm kiếm mở MovieDetailModal thay vì phát thẳng (TV + Mobile)
- **Sub tiếng Việt tự chọn** — ưu tiên track VI → server default → track đầu tiên; nhất quán trên mọi phim (TV + Mobile)
- **Sub sync sau seek** — cập nhật sub ngay trong gesture seek và nút seek, không chờ polling (Mobile)
- **Gesture player** — vuốt ngang tua ±30 phút, vuốt dọc trái = độ sáng, vuốt dọc phải = âm lượng; lock hướng tránh nhầm (Mobile)
- **Hiện tên phim** khi nhấn màn hình (Mobile) hoặc bấm nút giữa D-pad (TV)
- **Fullscreen thực sự** — ẩn status bar + nav bar khi vào player (Mobile)
- **Thumbnail Pixel Fold** — dùng `api_key` trực tiếp trong URL ảnh, tránh lỗi auth khi Coil load ở màn hình ngoài; explicit `Size` để bypass size=0 trên foldable
- **Cache metadata v3** — bust cache cũ sau khi đổi format URL ảnh
- **PillNav Pixel Fold** — thêm `horizontalScroll` để tránh overflow trên màn hình ngoài hẹp

### v1.0 (2026-06)
- **Download offline** — video + phụ đề tiếng Việt, lưu vào `Downloads/SatownJelly/`, progress bar real-time
- **Series redesign** — hero backdrop, poster, mô tả, genre chips, nút Xem ngay, play icon overlay trên thumbnail tập
- **FeaturedHero** — bỏ nút Play, thêm mô tả ngắn + genre chip + rating + điểm cộng đồng
- **`CommunityRating`** — map đúng từ Jellyfin API (trước đây hardcode `null`)
- **Rating overlay** kiểu Netflix — hiện `OfficialRating` + Satown Studio branding khi bắt đầu phát, cả TV lẫn Mobile
- **Giữ màn hình luôn bật** (`FLAG_KEEP_SCREEN_ON`) trong suốt phiên xem, tự tắt khi thoát player (TV + Mobile)
- **Subtitle timing offset** — điều chỉnh ±0.5s/lần (tối đa ±10s), nút Đặt lại, áp dụng cho cả phụ đề chính lẫn phụ; dùng `SubtitleView` để giữ đúng font size/style (TV + Mobile)
- **ExoPlayer buffer** nâng lên 30s min / 5 phút max cho mạng yếu
- **Floating pill nav** (Mobile) — gradient shadow glow, search tích hợp, tab "Tải về"
- **TopNav TV** — redesign theo pill style, search tích hợp, hiển thị đúng khi Library/BoxSet mở
- **Blur background** khi mở MovieDetailModal (API 31+)
- **Account pill** với avatar initials gradient
- **Subtitle tab** tách Chính / Phụ trong bottom sheet player
- **BottomSheet** — disable swipe-dismiss, thêm nút ✕
- **Multi-device resume** — luôn fetch fresh position từ server trước khi phát
- **Always refresh** — luôn fetch data mới khi mở app (không bỏ qua cache < 24h)
- **Buffering animation** — sliding gradient bar thay emoji ⏳ (TV + Mobile)

## Giấy phép

SatownTV phát hành theo [GNU General Public License v3.0](LICENSE). Giải mã âm thanh dùng [media3-ffmpeg-decoder](https://github.com/jellyfin/jellyfin-androidx-media) của Jellyfin (GPL-3.0), bên trong có [FFmpeg](https://ffmpeg.org). Dự án độc lập, không thuộc và không được Jellyfin bảo trợ.
