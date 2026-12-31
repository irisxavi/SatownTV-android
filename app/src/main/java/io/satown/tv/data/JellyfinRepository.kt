package io.satown.tv.data

import io.satown.tv.data.jellyfin.AuthRequest
import io.satown.tv.data.jellyfin.BaseItemDto
import io.satown.tv.data.jellyfin.JellyfinService
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.data.jellyfin.buildJellyfinService
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

// Codec phụ đề ẢNH (không phải text) — app không render được, Jellyfin không convert sang SRT.
private val IMAGE_SUB_CODECS = setOf(
    "pgssub", "pgs", "hdmv_pgs_subtitle", "dvdsub", "dvd_subtitle", "vobsub", "dvbsub", "dvb_subtitle", "xsub",
)

/** true nếu là phụ đề TEXT (SRT/ASS/VTT…) hiển thị được. Codec null → giữ (chưa rõ). */
fun isTextSubtitle(codec: String?): Boolean = codec?.lowercase()?.let { it !in IMAGE_SUB_CODECS } ?: true

// Mã ngôn ngữ phụ đề — Jellyfin trả không nhất quán (ISO 639-1/639-2/tên đầy đủ).
private val VI_LANGS = setOf("vi", "vie", "viet", "vietnamese")
private val EN_LANGS = setOf("en", "eng", "english")

/**
 * Chọn phụ đề mặc định theo setting user ([preferred] = vi/en/auto/off).
 * Trả về VỊ TRÍ trong [subs] (KHÔNG phải stream index); -1 = không chọn.
 *
 * NGUỒN SỰ THẬT DUY NHẤT — trước đây logic này tồn tại hai bản độc lập (ở đây và
 * `HomeViewModel.defaultSubStream`). Hai bản đang tương đương, nhưng cache key warm sub là
 * `sub_<itemId>_<streamIndex>`: chỉ cần sửa một bên là warm tải sub A còn lúc phát đi tìm sub B
 * → cache miss âm thầm, sub lại trễ đúng như bug cũ. Mọi nơi cần "sub mặc định" phải gọi hàm này.
 *
 * [series] = lựa chọn user từng bấm cho phim bộ này; thắng [preferred], nhưng tập không có track khớp
 * thì vẫn rơi về [preferred].
 */
fun defaultSubtitleIndexFor(subs: List<MediaStream>, preferred: String, series: SeriesTrackChoice? = null): Int {
    if (subs.isEmpty() || series?.subtitleOff == true) return -1
    series?.subtitle?.let { key -> matchTrack(subs, key).takeIf { it >= 0 }?.let { return it } }
    if (preferred == "off") return -1
    fun firstDefault() = subs.indexOfFirst { it.isDefault }.takeIf { it >= 0 } ?: -1
    if (preferred == "auto") return firstDefault()
    val langs = if (preferred == "en") EN_LANGS else VI_LANGS
    return subs.indexOfFirst { it.language?.lowercase() in langs }.takeIf { it >= 0 } ?: firstDefault()
}

// Codec vòm: giải mã bằng FFmpeg đóng gói trong app (xem buildSatownPlayer), không trông vào máy.
private val SURROUND_AUDIO = setOf("ac3", "eac3", "e-ac3", "dts", "dca", "truehd", "mlp")
private val DECODABLE_AUDIO = setOf("aac", "mp3", "flac", "opus", "vorbis") + SURROUND_AUDIO

// Mở rộng hết mức những gì Media3 demux/decode được sẵn. An toàn vì đã có transcodeUrl làm
// đường lui thật khi decoder lỗi.
private val PLAYABLE_VIDEO = setOf("h264", "avc", "hevc", "h265", "av1", "vp8", "vp9", "mpeg4", "mp4v")

// CHỈ container có bảng index thời gian thật (moov/Cues) → seek chính xác tuyệt đối và PTS bắt đầu
// từ 0, khớp SRT 0-based. CỐ Ý loại ts/m2ts/avi: không index, ExoPlayer phải dò nhị phân theo
// PCR/byte → vị trí báo về là ƯỚC LƯỢNG, đúng kiểu sai lệch ta đang diệt. Thà transcode còn hơn
// direct-play mà sub trôi.
private val PLAYABLE_CONTAINER = setOf("mp4", "mov", "m4v", "mkv", "webm")

// Chặn ở 60Mbps chỉ để tránh remux 4K nặng làm nghẽn mạng khi server ở xa — KHÔNG phải giới hạn
// giải mã. Direct-play luôn là đường ưu tiên vì chỉ nó bảo đảm timeline video == timeline SRT.
private const val MAX_DIRECT_PLAY_BITRATE = 60_000_000L

/**
 * Có được phát THẲNG file gốc (`stream?static=true`) thay vì transcode HLS không.
 *
 * Direct-play là ĐƯỜNG ƯU TIÊN: timeline video khi đó là giờ tuyệt đối 0-based nên khớp SRT
 * 0-based theo CẤU TẠO. Transcode HLS dời gốc timeline → sub side-load luôn lệch (xem chương
 * "Vì sao sub lệch" trong CLAUDE.md).
 *
 * BẪY QUAN TRỌNG NHẤT — [container]: PlaybackInfo trả khi thì TÊN ĐƠN ("mkv"), khi thì cả DANH
 * SÁCH format của ffprobe ("mov,mp4,m4a,3gp,3g2,mj2" — CHÍNH LÀ MỌI FILE .mp4). So nguyên cụm sẽ
 * trượt → toàn bộ mp4 bị chặn direct-play trong im lặng → luôn transcode → lệch sub. PHẢI tách
 * theo dấu phẩy rồi so từng phần tử.
 *
 * [requestedAudioStreamIndex] null = user không đổi audio track. Nếu có đổi thì
 * [requestedAudioCodec] là codec của track đó (null nghĩa là không tìm thấy track → không cho
 * direct-play).
 */
fun canDirectPlay(
    videoCodec: String?,
    audioCodecs: List<String?>,
    container: String?,
    bitrateBps: Long?,
    requestedAudioStreamIndex: Int? = null,
    requestedAudioCodec: String? = null,
    avoidSurroundAudio: Boolean = false,
): Boolean {
    // avoidSurroundAudio (SurroundMode.AAC): máy yếu giải mã phần mềm không kịp → server transcode sang
    // AAC. Đòi MỌI track đều ổn vì ExoPlayer có thể chọn đúng track vòm mặc định dù file có kèm AAC.
    val decodable = if (avoidSurroundAudio) DECODABLE_AUDIO - SURROUND_AUDIO else DECODABLE_AUDIO
    val containers = container?.lowercase()
        ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet()
        ?: emptySet()
    val requestedAudioOk = requestedAudioStreamIndex == null ||
        requestedAudioCodec?.lowercase() in decodable
    val audioOk = if (avoidSurroundAudio) {
        audioCodecs.isNotEmpty() && audioCodecs.all { it?.lowercase() in decodable }
    } else {
        audioCodecs.any { it?.lowercase() in decodable }
    }
    return requestedAudioOk &&
        videoCodec?.lowercase() in PLAYABLE_VIDEO &&
        audioOk &&
        (bitrateBps ?: 0L) < MAX_DIRECT_PLAY_BITRATE &&
        containers.any { it in PLAYABLE_CONTAINER }
}

/** Xem tiếp thì lùi lại chừng này để bắt lại mạch phim. */
private const val RESUME_REWIND_MS = 5_000L

fun resumePositionMs(positionTicks: Long?): Long =
    ((positionTicks ?: 0L) / 10_000L - RESUME_REWIND_MS).coerceAtLeast(0L)

/**
 * Có `tag` thì server 12 trả `max-age` 1 năm + `immutable` (không phải hỏi lại), và đổi ảnh trên server
 * là URL đổi theo nên app hiện ảnh mới ngay.
 */
private fun imageTagParam(tag: String?): String = if (tag.isNullOrBlank()) "" else "&tag=$tag"

// Số item xin từ mỗi nguồn để dựng kho hero. 24 đủ rộng cho biến thiên mà payload vẫn nhẹ.
private const val HERO_POOL = 24

/** Số phim hiển thị trên FeaturedHero (pager tự chuyển). */
private const val HERO_COUNT = 5

/**
 * Trộn hai nguồn thành danh sách hero.
 *
 * Ưu tiên phim CHƯA XEM — hero là chỗ gợi ý, đưa phim đã xem lên đó là phí chỗ và cũng chính là
 * cảm giác "không có gì mới". Không đủ thì bù bằng phần còn lại (thư viện nhỏ, hoặc đã xem gần hết).
 */
fun pickHeroItems(
    suggestions: List<Movie>,
    randomPool: List<Movie>,
    count: Int = HERO_COUNT,
): List<Movie> {
    val pool = (suggestions + randomPool).distinctBy { it.id }
    val (fresh, seen) = pool.partition { !it.isPlayed }
    return (fresh.shuffled() + seen.shuffled()).take(count)
}

class JellyfinRepository(private val session: JellyfinSession) {

    private var service: JellyfinService = rebuildService()

    private fun rebuildService(): JellyfinService =
        buildJellyfinService(session.serverUrl.ifBlank { "http://localhost" }, session.deviceId)

    suspend fun login(serverUrl: String, username: String, password: String): Result<Unit> =
        runCatching {
            session.serverUrl = serverUrl.trimEnd('/')
            service = rebuildService()
            val resp = service.authenticate(AuthRequest(username, password))
            session.token = resp.accessToken
            session.userId = resp.user.id
            session.userName = resp.user.name
        }

    /**
     * Huỷ token trên SERVER: chỉ xoá trong máy thì token đã lộ vẫn dùng được mãi. Trả về hàm chạy sau
     * vì phải chốt service + token TRƯỚC khi `session.clear()`. Mất mạng thì bỏ qua, vẫn đăng xuất được.
     */
    fun prepareTokenRevocation(): suspend () -> Unit {
        val svc = service
        val token = session.token
        return { if (token.isNotBlank()) runCatching { svc.logout(token) } }
    }

    suspend fun getHomeRowsByType(contentType: ContentType): List<ContentRow> = coroutineScope {
        if (!session.isLoggedIn) return@coroutineScope emptyList()
        val svc = service
        val tok = session.token
        val uid = session.userId
        val base = session.serverUrl

        // Ba request độc lập → chạy SONG SONG (trước đây nối đuôi nhau).
        val continueJob = async { runCatching {
            svc.getContinueWatching(uid, tok, types = contentType.apiTypes + if (contentType == ContentType.SERIES) ",Episode" else "")
                .items.map { it.toMovie(base, tok) }.filterPlayable()
        }.getOrDefault(emptyList()) }

        val latestJob = async { runCatching {
            svc.getLatestItems(uid, tok, types = contentType.apiTypes).map { it.toMovie(base, tok) }.filterPlayable()
        }.getOrDefault(emptyList()) }

        val itemsJob = async { runCatching {
            svc.getItems(uid, tok, types = contentType.apiTypes).items.map { it.toMovie(base, tok) }.filterPlayable()
        }.getOrDefault(emptyList()) }

        val continueWatching = continueJob.await()
        val latest = latestJob.await()
        val items = itemsJob.await()
        buildList {
            if (continueWatching.isNotEmpty()) add(ContentRow("Tiếp tục xem", continueWatching, RowKind.CONTINUE_WATCHING))
            if (latest.isNotEmpty()) add(ContentRow("Mới nhất", latest, RowKind.LATEST))
            if (items.isNotEmpty()) add(ContentRow(contentType.label, items, RowKind.MOVIES))
        }
    }

    suspend fun getHeroItems(contentType: ContentType): List<Movie> {
        if (!session.isLoggedIn) return emptyList()
        val expectedType = if (contentType == ContentType.MOVIES) "Movie" else "Series"

        // Suggestions của Jellyfin sinh từ lịch sử xem nên RẤT ít đổi giữa các lần gọi. Trước đây
        // Limit=6 và hàm này return luôn khi có >=5 → kho hero chỉ 6 phim, lần nào cũng đúng ngần
        // ấy phim chỉ khác thứ tự. Nới limit và KHÔNG return sớm nữa.
        val suggestions = runCatching {
            service.getSuggestions(session.userId, session.token, types = contentType.apiTypes, limit = HERO_POOL)
                .items.map { it.toMovie(session.serverUrl, session.token) }
                .filter { it.type == expectedType }
        }.getOrDefault(emptyList())

        // Mẫu NGẪU NHIÊN từ TOÀN thư viện (SortBy=Random, server-side) — đây mới là nguồn "mới".
        // Nhánh cũ dùng sortBy mặc định DateCreated nên chỉ quanh quẩn 100 phim mới nhất, và lại
        // chỉ chạy khi suggestions thiếu.
        val random = runCatching {
            service.getItems(
                session.userId, session.token,
                sortBy = "Random", types = contentType.apiTypes, limit = HERO_POOL,
            ).items.map { it.toMovie(session.serverUrl, session.token) }
                .filter { it.type == expectedType }
        }.getOrDefault(emptyList())

        return pickHeroItems(suggestions, random)
    }

    suspend fun getSimilarItems(itemId: String): List<Movie> =
        runCatching {
            service.getSimilarItems(itemId, session.token).items.map { it.toMovie(session.serverUrl, session.token) }.filterPlayable()
        }.getOrDefault(emptyList())

    /** Item mới nhất từ server + các mục phụ nằm sẵn trong nó; [people] để gọi tiếp [getCast]. */
    data class ItemDetails(val item: Movie, val extras: DetailExtras, val people: List<io.satown.tv.data.jellyfin.PersonDto>)

    suspend fun getItemDetails(itemId: String): ItemDetails? =
        runCatching {
            val dto = service.getItem(
                session.userId, itemId, session.token,
                fields = "Overview,Genres,People,Studios,ProductionLocations,RemoteTrailers",
            )
            val item = dto.toMovie(session.serverUrl, session.token)
            // Count = 0 thì khỏi hỏi; null (server không trả) thì vẫn hỏi
            val (local, features) = coroutineScope {
                val t = async {
                    if (dto.localTrailerCount == 0) emptyList()
                    else runCatching { service.getLocalTrailers(itemId, session.token, session.userId) }.getOrDefault(emptyList())
                }
                val f = async {
                    if (dto.specialFeatureCount == 0) emptyList()
                    else runCatching { service.getSpecialFeatures(itemId, session.token, session.userId) }.getOrDefault(emptyList())
                }
                t.await() to f.await()
            }
            ItemDetails(
                item = item,
                extras = DetailExtras(
                    trailers = local.map(::extraVideo) + remoteTrailersOf(dto.remoteTrailers.orEmpty()),
                    features = features.map(::extraVideo),
                    studios = dto.studios.orEmpty().map { it.name }.filter { it.isNotBlank() },
                    countries = dto.productionLocations.orEmpty().filter { it.isNotBlank() },
                ),
                people = dto.people.orEmpty(),
            )
        }.getOrNull()

    private fun extraVideo(dto: BaseItemDto): ExtraVideo {
        val movie = dto.toMovie(session.serverUrl, session.token)
        return ExtraVideo(
            title = dto.name,
            minutes = movie.runtimeMinutes?.coerceAtLeast(1),
            imageUrl = movie.posterUrl.takeIf { dto.imageTags?.containsKey("Primary") == true }?.replace("fillWidth=300", "fillWidth=640"),
            item = movie,
        )
    }

    /** Số mùa của tập nên xem tiếp; null nếu server không có gợi ý. */
    suspend fun getNextUpSeason(seriesId: String): Int? =
        runCatching {
            service.getNextUp(session.token, session.userId, seriesId).items.firstOrNull()?.seasonNumber
        }.getOrNull()

    /**
     * Diễn viên trong [people], CHỈ giữ người có >= 2 phim trong thư viện (xem [castWithOtherFilms]).
     * 1 request ItemCounts của đúng các người đó. Rỗng khi server lỗi / item không có dữ liệu.
     */
    suspend fun getCast(people: List<io.satown.tv.data.jellyfin.PersonDto>): List<CastMember> =
        runCatching {
            val actors = people
                .filter { it.type == "Actor" }
                .distinctBy { it.id }
                // Trần để URL `Ids=` không quá dài: đo thấy phim đông nhất có 90 người, mà người cuối
                // danh sách hầu như là vai phụ không ai tìm.
                .take(MAX_CAST_LOOKUP)
            if (actors.isEmpty()) return@runCatching emptyList()
            val counts = service.getItems(
                session.userId, session.token,
                types = null, // BẮT BUỘC null — xem comment ở JellyfinService.getItems
                ids = actors.joinToString(",") { it.id },
                fields = "ItemCounts",
                limit = actors.size,
            ).items.associate { it.id to (it.movieCount ?: 0) + (it.seriesCount ?: 0) }
            castWithOtherFilms(actors, counts, session.serverUrl, session.token)
        }.getOrDefault(emptyList())

    /** Mọi phim/phim bộ có người này (mọi vai trò — khớp với cách [getCast] đếm), mới nhất trước. */
    suspend fun getFilmsWithPerson(personId: String): List<Movie> =
        runCatching {
            service.getItems(
                session.userId, session.token,
                types = "Movie,Series",
                personIds = personId,
                collapseBoxSetItems = false,
                sortBy = "ProductionYear,SortName",
                sortOrder = "Descending",
                limit = 300,
            ).items.map { it.toMovie(session.serverUrl, session.token) }.filterPlayable()
        }.getOrDefault(emptyList())

    /** Health-check: gọi thẳng service (KHÔNG nuốt lỗi như các hàm khác) → false nếu server down/mất mạng. */
    suspend fun checkConnection(): Boolean {
        if (!session.isLoggedIn) return false
        return runCatching {
            service.getItems(session.userId, session.token, limit = 1)
            true
        }.getOrDefault(false)
    }

    suspend fun getPlaybackInfo(itemId: String) =
        runCatching {
            service.getPlaybackInfo(
                itemId = itemId,
                token = session.token,
                userId = session.userId,
            )
        }.getOrNull()

    /** Mốc Intro/Outro (Jellyfin 10.9+ MediaSegments / Intro Skipper) — rỗng nếu server không hỗ trợ. */
    suspend fun getMediaSegments(itemId: String): List<io.satown.tv.data.jellyfin.MediaSegmentDto> =
        runCatching { service.getMediaSegments(itemId, session.token).items }.getOrDefault(emptyList())

    /** Phân cảnh của item — rỗng nếu server không có chapters (đo được: ~71% nội dung). */
    suspend fun getChapters(itemId: String): List<Chapter> =
        runCatching {
            val dto = service.getItem(
                userId = session.userId,
                itemId = itemId,
                token = session.token,
                fields = "Chapters",
            )
            chaptersFrom(
                dtos = dto.chapters.orEmpty(),
                itemId = itemId,
                serverUrl = session.serverUrl,
                token = session.token,
            )
        }.getOrDefault(emptyList())

    data class PlayInfo(
        val streamUrl: String,
        val subtitleUrls: List<Triple<Int, String, String>>, // (index, mimeType, url)
        val startPositionMs: Long = 0L,
        val itemId: String = "",
        val mediaSourceId: String = "",
        val playSessionId: String = "",
        // URL transcode HLS — LUÔN có, kể cả khi streamUrl là direct-play. Player dùng làm đường lui
        // khi direct-play lỗi decode. Trước đây fallback được suy ra bằng string-replace trên
        // streamUrl → direct-play (không có param videoCodec) thành ra KHÔNG CÓ fallback, file nào
        // device không giải mã nổi là chết luôn. Đó là lý do phải bóp điều kiện direct-play thật
        // chặt → phần lớn file rơi vào transcode → lệch sub.
        val transcodeUrl: String = "",
        // true = đang phát thẳng file gốc (timeline tuyệt đối, sub side-load khớp theo cấu tạo)
        val isDirectPlay: Boolean = false,
        // Khi direct-play mà user đã chọn audio cụ thể: stream index Jellyfin mà PLAYER phải tự
        // chọn (ExoPlayer đổi track ngay trong file, khỏi nhờ server transcode). null = dùng mặc định.
        val directPlayAudioStreamIndex: Int? = null,
        // Index trong subtitleUrls list (không phải stream index) để tự chọn mặc định
        // -1 = không có sub nào / không tự chọn
        val defaultSubtitleUrlIndex: Int = -1,
        // Raw MediaStream lists cho track panel trong player — tránh gọi PlaybackInfo lần 2
        val audioStreams: List<io.satown.tv.data.jellyfin.MediaStream> = emptyList(),
        // Stream index audio đang phát nếu KHÁC mặc định (user chọn, hoặc nhớ theo phim bộ); null = mặc định
        val audioStreamIndex: Int? = null,
        val subtitleStreams: List<io.satown.tv.data.jellyfin.MediaStream> = emptyList(),
    )

    /**
     * Resolves the stream URL + subtitle tracks + resume position from PlaybackInfo.
     *
     * [allowAudioStreamCopy] = false khi stream sẽ BẮT ĐẦU GIỮA FILE (đổi audio/quality):
     * combo video-transcode + audio-COPY với `-ss` giữa file là bug Jellyfin kinh điển —
     * video cắt chính xác tại điểm seek nhưng audio copy bắt đầu từ keyframe nguồn TRƯỚC đó
     * → track audio thừa vài giây nội dung cũ → "tiếng lặp lại, hình đứng chờ".
     * Ép re-encode audio (AAC, rất nhẹ) để ffmpeg cắt chính xác.
     */
    suspend fun resolvePlayInfo(
        itemId: String,
        playbackPositionTicks: Long? = null,
        requestedAudioIndex: Int? = null,
        allowAudioStreamCopy: Boolean = true,
        startFromZero: Boolean = false,
        seriesTracks: SeriesTrackChoice? = null,
    ): PlayInfo {
        // Fetch fresh position from server — ignores cache so multi-device resume is accurate.
        // startFromZero (user chọn "Xem từ đầu") → bỏ qua, phát từ 0.
        val freshPositionTicks = if (startFromZero) 0L else runCatching {
            service.getItem(session.userId, itemId, session.token).userData?.playbackPositionTicks
        }.getOrNull() ?: playbackPositionTicks

        val info = runCatching {
            service.getPlaybackInfo(
                itemId = itemId,
                token = session.token,
                userId = session.userId,
            )
        }.getOrNull()

        val source = info?.mediaSources?.firstOrNull()

        // Chỉ một track thì khỏi chỉ định — tránh đổi đường phát vì một lựa chọn không có gì để chọn.
        val audioStreamIndex = requestedAudioIndex ?: seriesTracks?.audio?.let { key ->
            val audios = source?.mediaStreams.orEmpty().filter { it.type == "Audio" }
            if (audios.size > 1) audios.getOrNull(matchTrack(audios, key))?.index else null
        }

        val mediaSourceId = source?.id?.replace("-", "") ?: itemId.replace("-", "")
        val playSessionId = info?.playSessionId ?: "satown-${System.currentTimeMillis()}"

        // ── DIRECT PLAY (như player local) ──────────────────────────────────────────────
        // Quyết định nằm ở hàm thuần `canDirectPlay` bên dưới file này để test được — chính khối
        // logic này từng chứa bug làm 100% file mp4 bị chặn direct-play trong im lặng.
        val requestedAudio = audioStreamIndex?.let { idx ->
            source?.mediaStreams?.firstOrNull { it.type == "Audio" && it.index == idx }
        }
        val canDirectPlay = canDirectPlay(
            videoCodec = source?.mediaStreams?.firstOrNull { it.type == "Video" }?.codec,
            audioCodecs = source?.mediaStreams?.filter { it.type == "Audio" }?.map { it.codec } ?: emptyList(),
            container = source?.container,
            bitrateBps = source?.bitrate,
            requestedAudioStreamIndex = audioStreamIndex,
            requestedAudioCodec = requestedAudio?.codec,
            avoidSurroundAudio = session.playbackPrefs.surroundMode == SurroundMode.AAC,
        )

        val directUrl = "${session.serverUrl}/Videos/$itemId/stream?static=true" +
            "&mediaSourceId=$mediaSourceId&deviceId=${session.deviceId}&ApiKey=${session.token}"

        val transcodeUrl = "${session.serverUrl}/Videos/$itemId/master.m3u8" +
            "?ApiKey=${session.token}" +
            "&deviceId=${session.deviceId}" +
            "&mediaSourceId=$mediaSourceId" +
            "&playSessionId=$playSessionId" +
            "&videoCodec=h264,hevc,mpeg4,av1" +
            "&audioCodec=aac,mp3" +
            "&maxStreamingBitrate=40000000" +
            "&transcodingMaxAudioChannels=6" +
            "&requireAvc=false" +
            "&subtitleMethod=External" +
            // fMP4 thay vì TS: HEVC-trong-TS bị chính Apple HLS spec cấm và jellyfin-web chỉ cho
            // trên Tizen/webOS — trên Android gây glitch timestamp định kỳ (tiếng lặp ~10-15p/lần
            // khi video HEVC được copy). fMP4 mang timestamp chuẩn trong moof, ExoPlayer ổn định.
            "&SegmentContainer=mp4" +
            "&MinSegments=1" +
            (if (audioStreamIndex != null) "&AudioStreamIndex=$audioStreamIndex" else "") +
            (if (!allowAudioStreamCopy) "&AllowAudioStreamCopy=false" else "")

        val streamUrl = if (canDirectPlay) directUrl else transcodeUrl

        // Bỏ phụ đề ẢNH (PGS/VOBSUB/DVB…) — app chỉ render text (SRT). Jellyfin không convert được
        // sang .srt (cần OCR) → chọn vào chỉ trắng sub. Chỉ giữ text-based.
        val subStreams = source?.mediaStreams?.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) }
            ?: emptyList()
        val subtitleUrls = subStreams.map { stream ->
            // Luôn request .srt — Jellyfin tự convert ASS/VTT sang SRT server-side
            // Để parseSrt() luôn work và timing manual mode chính xác
            Triple(stream.index, "application/x-subrip", subtitleStreamUrl(itemId, mediaSourceId, stream.index))
        }

        // Tự chọn sub mặc định theo setting user (vi/en/auto/off) → fallback isDefault → -1
        val defaultSubIdx = defaultSubtitleIndexFor(subStreams, session.preferredSubtitleLanguage, seriesTracks)

        val startPositionMs = resumePositionMs(freshPositionTicks)
        val audioStreams = source?.mediaStreams?.filter { it.type == "Audio" } ?: emptyList()
        return PlayInfo(
            streamUrl = streamUrl,
            subtitleUrls = subtitleUrls,
            startPositionMs = startPositionMs,
            itemId = itemId,
            mediaSourceId = mediaSourceId,
            playSessionId = playSessionId,
            transcodeUrl = transcodeUrl,
            isDirectPlay = canDirectPlay,
            directPlayAudioStreamIndex = if (canDirectPlay) audioStreamIndex else null,
            defaultSubtitleUrlIndex = defaultSubIdx,
            audioStreams = audioStreams,
            audioStreamIndex = audioStreamIndex,
            subtitleStreams = subStreams,
        )
    }

    /**
     * URL subtitle SRT để download offline.
     * [preferredStreamIndex] = stream user chọn trên detail; null → ưu tiên VI → EN → track đầu.
     */
    suspend fun findSubtitleUrl(itemId: String, preferredStreamIndex: Int? = null): String? = runCatching {
        val info = service.getPlaybackInfo(itemId = itemId, token = session.token, userId = session.userId)
        val source = info.mediaSources?.firstOrNull() ?: return@runCatching null
        val mediaSourceId = source.id?.replace("-", "") ?: itemId.replace("-", "")
        val streams = source.mediaStreams ?: return@runCatching null
        val subs = streams.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) }
        // CỐ Ý khác defaultSubtitleIndexFor: đây là tải offline, luôn cố lấy MỘT sub nào đó
        // (rơi về track đầu) chứ không tôn trọng "off" — user đã chọn tắt thì truyền
        // subStreamIndex = -1 và HomeViewModel không gọi hàm này.
        val sub = subs.firstOrNull { preferredStreamIndex != null && it.index == preferredStreamIndex }
            ?: subs.firstOrNull { it.language?.lowercase() in VI_LANGS }
            ?: subs.firstOrNull { it.language?.lowercase() in EN_LANGS }
            ?: subs.firstOrNull()
            ?: return@runCatching null
        subtitleStreamUrl(itemId, mediaSourceId, sub.index)
    }.getOrNull()

    /** Build URL SRT (không gọi network) — dùng để tải sub về cache local trước khi phát. */
    fun subtitleStreamUrl(itemId: String, mediaSourceId: String, streamIndex: Int): String =
        "${session.serverUrl}/Videos/$itemId/$mediaSourceId/Subtitles/$streamIndex/0/Stream.srt?ApiKey=${session.token}"

    suspend fun getAllBoxSets(): List<Movie> =
        runCatching {
            service.getBoxSets(session.userId, session.token)
                .items.map { it.toMovie(session.serverUrl, session.token) }
                .filter { it.type == "BoxSet" }
        }.getOrDefault(emptyList())

    suspend fun getBoxSetItems(boxSetId: String): List<Movie> =
        runCatching {
            service.getBoxSetItems(session.userId, session.token, parentId = boxSetId)
                .items.map { it.toMovie(session.serverUrl, session.token) }.filterPlayable()
        }.getOrDefault(emptyList())

    suspend fun getAllItems(contentType: ContentType): List<Movie> =
        runCatching {
            service.getItems(
                userId = session.userId,
                token = session.token,
                types = contentType.apiTypes,
                limit = 1000,
                sortBy = "SortName",
                sortOrder = "Ascending",
                // BẮT BUỘC: không có cờ này Jellyfin GỘP phim vào bộ sưu tập, trả về item BoxSet thay
                // cho phim con — mà filterPlayable() lại bỏ BoxSet → phim con BIẾN MẤT khỏi Thư viện.
                // Đo 2026-09-19: thiếu cờ = 305 phim (+120 BoxSet bị bỏ), có cờ = 648 phim. Tức hơn
                // nửa thư viện không tìm được từ tab Thư viện. Có cờ còn NHANH hơn (0,85s so với
                // 1,5–2,1s) vì server khỏi tính gộp, dù payload gấp đôi (1,5MB so với 0,8MB).
                collapseBoxSetItems = false,
            ).items.map { it.toMovie(session.serverUrl, session.token) }.filterPlayable()
        }.getOrDefault(emptyList())

    suspend fun reportStart(itemId: String, mediaSourceId: String, playSessionId: String, positionMs: Long) {
        runCatching {
            service.reportPlaybackStart(session.token, buildReport(itemId, mediaSourceId, playSessionId, positionMs, false))
        }
    }

    suspend fun reportProgress(itemId: String, mediaSourceId: String, playSessionId: String, positionMs: Long, isPaused: Boolean) {
        runCatching {
            service.reportPlaybackProgress(session.token, buildReport(itemId, mediaSourceId, playSessionId, positionMs, isPaused))
        }
    }

    suspend fun reportStopped(itemId: String, mediaSourceId: String, playSessionId: String, positionMs: Long) {
        runCatching {
            service.reportPlaybackStopped(session.token, buildReport(itemId, mediaSourceId, playSessionId, positionMs, false))
        }
    }

    private fun buildReport(itemId: String, mediaSourceId: String, playSessionId: String, positionMs: Long, isPaused: Boolean) =
        io.satown.tv.data.jellyfin.PlaybackProgressRequest(
            itemId = itemId,
            mediaSourceId = mediaSourceId,
            playSessionId = playSessionId,
            positionTicks = positionMs * 10_000L,
            isPaused = isPaused,
        )

    suspend fun getSeasons(seriesId: String): List<io.satown.tv.data.jellyfin.SeasonDto> =
        runCatching {
            service.getSeasons(seriesId, session.token, session.userId).items
        }.getOrDefault(emptyList())

    suspend fun getEpisodes(seriesId: String, seasonId: String): List<Movie> =
        runCatching {
            service.getEpisodes(seriesId, session.token, session.userId, seasonId)
                .items.map { it.toMovie(session.serverUrl, session.token) }
        }.getOrDefault(emptyList())

    suspend fun search(query: String): List<Movie> {
        if (!session.isLoggedIn || query.isBlank()) return emptyList()
        return runCatching {
            service.searchItems(session.userId, session.token, query)
                .items.map { it.toMovie(session.serverUrl, session.token) }.filterPlayable()
        }.getOrDefault(emptyList())
    }

    suspend fun getFavorites(): List<Movie> =
        runCatching {
            service.getFavoriteItems(session.userId, session.token)
                .items.map { it.toMovie(session.serverUrl, session.token) }
        }.getOrDefault(emptyList())

    suspend fun addFavorite(itemId: String): Result<Unit> =
        runCatching { service.markFavorite(session.userId, itemId, session.token) }

    suspend fun removeFavorite(itemId: String): Result<Unit> =
        runCatching { service.unmarkFavorite(session.userId, itemId, session.token) }

    suspend fun markPlayed(itemId: String): Result<Unit> =
        runCatching { service.markPlayed(session.userId, itemId, session.token) }

    suspend fun unmarkPlayed(itemId: String): Result<Unit> =
        runCatching { service.unmarkPlayed(session.userId, itemId, session.token) }

}

private val PLAYABLE_TYPES = setOf("Movie", "Series", "Episode", "Video")
private const val MAX_CAST_LOOKUP = 60

private fun List<Movie>.filterPlayable(): List<Movie> {
    val excluded = filter { it.type !in PLAYABLE_TYPES }
    if (excluded.isNotEmpty() && io.satown.tv.BuildConfig.DEBUG) {
        val grouped = excluded.groupBy { it.type }.mapValues { it.value.size }
        android.util.Log.d("LibraryFilter", "Excluded ${excluded.size} items: $grouped")
    }
    return filter { it.type in PLAYABLE_TYPES }
}

private fun BaseItemDto.toMovie(serverUrl: String, token: String = ""): Movie {
    val subtitle = buildString {
        when {
            seriesName != null -> {
                append(seriesName)
                if (seasonNumber != null && episodeNumber != null)
                    append(" · S${seasonNumber}E${episodeNumber.toString().padStart(2, '0')}")
            }
            year != null -> append(year)
        }
        if (rating != null) append(" · $rating")
        if (runTimeTicks != null) {
            val mins = runTimeTicks / 600_000_000
            append(" · ${mins / 60}h ${mins % 60}m")
        }
    }
    val runtimeMins = runTimeTicks?.let { (it / 600_000_000).toInt() }
    val displayTitle = if (type == "Episode" && seriesName != null) {
        val epPart = if (episodeNumber != null) "Tập $episodeNumber" else name
        "$seriesName - $epPart"
    } else name

    return Movie(
        id = id,
        title = displayTitle,
        type = type.ifBlank { "Movie" },
        subtitle = subtitle,
        description = overview ?: "",
        posterUrl = "$serverUrl/Items/$id/Images/Primary?fillWidth=300&quality=90&ApiKey=$token" + imageTagParam(imageTags?.get("Primary")),
        backdropUrl = if (type == "Episode")
            "$serverUrl/Items/$id/Images/Primary?fillWidth=640&quality=85&ApiKey=$token" + imageTagParam(imageTags?.get("Primary"))
        else
            "$serverUrl/Items/$id/Images/Backdrop?fillWidth=1280&quality=85&ApiKey=$token" + imageTagParam(backdropImageTags?.firstOrNull()),
        progress = userData?.playedPercentage?.toFloat()?.div(100f),
        playbackPositionTicks = userData?.playbackPositionTicks,
        seriesId = seriesId,
        mediaInfo = mediaStreams?.let { mediaInfoOf(it) },
        logoUrl = imageTags?.get("Logo")?.let { "$serverUrl/Items/$id/Images/Logo?maxWidth=800&quality=90&ApiKey=$token&tag=$it" },
        episodeName = name.takeIf { type == "Episode" },
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber,
        genres = genres ?: emptyList(),
        year = year,
        rating = rating,
        runtimeMinutes = runtimeMins,
        communityRating = communityRating,
        isFavorite = userData?.isFavorite ?: false,
        isPlayed = userData?.played ?: false,
    )
}
