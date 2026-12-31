package io.satown.tv.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.satown.tv.data.Chapter
import io.satown.tv.data.ContentRow
import io.satown.tv.data.ContentType
import io.satown.tv.data.DetailExtras
import io.satown.tv.data.DownloadRepository
import io.satown.tv.data.JellyfinRepository
import io.satown.tv.data.defaultSubtitleIndexFor
import io.satown.tv.data.trackKey
import io.satown.tv.data.offlineSubtitleFor
import io.satown.tv.data.isTextSubtitle
import io.satown.tv.data.JellyfinSession
import io.satown.tv.data.JellyseerrRepository
import io.satown.tv.data.MetadataCache
import io.satown.tv.data.Movie
import io.satown.tv.data.RowKind
import io.satown.tv.data.jellyfin.MediaStream
import io.satown.tv.data.jellyfin.SeasonDto
import io.satown.tv.data.jellyseerr.SeerrResult
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(val featured: Movie, val rows: List<ContentRow>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

/** App tự chuyển chừng này tập liền mà không ai đụng vào máy thì hỏi trước khi phát tiếp. */
private const val STILL_WATCHING_AFTER = 3

class HomeViewModel(
    private val repo: JellyfinRepository,
    val session: JellyfinSession,
    private val cache: MetadataCache,
    val seerrRepo: JellyseerrRepository? = null,
    val downloadRepo: DownloadRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isLoggedIn = MutableStateFlow(session.isLoggedIn)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _selectedContentType = MutableStateFlow(ContentType.MOVIES)
    val selectedContentType: StateFlow<ContentType> = _selectedContentType.asStateFlow()

    private val _libraryOpen = MutableStateFlow(false)
    val libraryOpen: StateFlow<Boolean> = _libraryOpen.asStateFlow()

    private val _libraryMovies = MutableStateFlow<List<Movie>>(emptyList())
    val libraryMovies: StateFlow<List<Movie>> = _libraryMovies.asStateFlow()

    private val _librarySeries = MutableStateFlow<List<Movie>>(emptyList())
    val librarySeries: StateFlow<List<Movie>> = _librarySeries.asStateFlow()

    private val _libraryLoading = MutableStateFlow(false)
    val libraryLoading: StateFlow<Boolean> = _libraryLoading.asStateFlow()

    // Watchlist screen (Xem sau)
    private val _watchlistOpen = MutableStateFlow(false)
    val watchlistOpen: StateFlow<Boolean> = _watchlistOpen.asStateFlow()

    fun openWatchlist() {
        _watchlistOpen.value = true
        viewModelScope.launch { loadWatchlist() }
    }
    fun closeWatchlist() { _watchlistOpen.value = false }

    // BoxSet (Bộ sưu tập)
    private val _boxsetOpen = MutableStateFlow(false)
    val boxsetOpen: StateFlow<Boolean> = _boxsetOpen.asStateFlow()

    private val _boxsetItems = MutableStateFlow<List<Movie>>(emptyList())
    val boxsetItems: StateFlow<List<Movie>> = _boxsetItems.asStateFlow()

    private val _boxsetLoading = MutableStateFlow(false)
    val boxsetLoading: StateFlow<Boolean> = _boxsetLoading.asStateFlow()

    private val _selectedBoxSet = MutableStateFlow<Movie?>(null)
    val selectedBoxSet: StateFlow<Movie?> = _selectedBoxSet.asStateFlow()

    private val _boxsetChildren = MutableStateFlow<List<Movie>>(emptyList())
    val boxsetChildren: StateFlow<List<Movie>> = _boxsetChildren.asStateFlow()

    private val _boxsetChildrenLoading = MutableStateFlow(false)
    val boxsetChildrenLoading: StateFlow<Boolean> = _boxsetChildrenLoading.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    // Detail modal
    private val _detailMovie = MutableStateFlow<Movie?>(null)
    val detailMovie: StateFlow<Movie?> = _detailMovie.asStateFlow()

    /**
     * Phần nạp thêm của màn chi tiết, theo id. Khoá theo id chứ không giữ "của phim đang mở": kết quả
     * về muộn của phim trước chỉ rơi vào ô của chính nó, và phim lẻ mở đè lên màn phim bộ rồi đóng lại
     * thì màn phim bộ bên dưới vẫn còn nguyên dữ liệu.
     */
    private val _detailExtras = MutableStateFlow<Map<String, DetailExtras>>(emptyMap())
    val detailExtras: StateFlow<Map<String, DetailExtras>> = _detailExtras.asStateFlow()
    private var seriesJob: kotlinx.coroutines.Job? = null
    private var personJob: kotlinx.coroutines.Job? = null

    // Playback
    private val _playUrl = MutableStateFlow<String?>(null)
    val playUrl: StateFlow<String?> = _playUrl.asStateFlow()

    private val _nowPlayingTitle = MutableStateFlow("")
    val nowPlayingTitle: StateFlow<String> = _nowPlayingTitle.asStateFlow()

    // Rating của phim ĐANG PHÁT — không dùng detailMovie vì play() closeDetail() xóa nó về null
    private val _nowPlayingRating = MutableStateFlow<String?>(null)
    val nowPlayingRating: StateFlow<String?> = _nowPlayingRating.asStateFlow()

    private val _nextEpisode = MutableStateFlow<Movie?>(null)
    val nextEpisode: StateFlow<Movie?> = _nextEpisode.asStateFlow()

    // Mốc Intro/Outro của item đang phát (Jellyfin MediaSegments) → nút "Bỏ qua intro/credits".
    private val _mediaSegments = MutableStateFlow<List<io.satown.tv.data.jellyfin.MediaSegmentDto>>(emptyList())
    val mediaSegments: StateFlow<List<io.satown.tv.data.jellyfin.MediaSegmentDto>> = _mediaSegments.asStateFlow()

    // Phân cảnh của item đang phát → tab "Phân cảnh" trong player.
    private val _chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()

    // Popup "Xem tiếp / Xem từ đầu" cho phim đang xem dở — null = không hiện.
    // Đồng thời tạo khoảng thời gian để warm sub trước khi phát (phim mp4 sub nhúng tách chậm).
    private val _resumePrompt = MutableStateFlow<Movie?>(null)
    val resumePrompt: StateFlow<Movie?> = _resumePrompt.asStateFlow()

    private val _subtitleUrls = MutableStateFlow<List<Triple<Int, String, String>>>(emptyList())
    val subtitleUrls: StateFlow<List<Triple<Int, String, String>>> = _subtitleUrls.asStateFlow()

    // Index trong subtitleUrls được chọn mặc định khi bắt đầu phát (-1 = không chọn)
    private val _defaultSubtitleIndex = MutableStateFlow(-1)
    val defaultSubtitleIndex: StateFlow<Int> = _defaultSubtitleIndex.asStateFlow()

    // Nội dung SRT đã fetch sẵn trong play() để PlayerScreen không cần fetch lại
    private val _defaultSubtitleContent = MutableStateFlow<String?>(null)
    val defaultSubtitleContent: StateFlow<String?> = _defaultSubtitleContent.asStateFlow()

    private val _startPositionMs = MutableStateFlow(0L)
    val startPositionMs: StateFlow<Long> = _startPositionMs.asStateFlow()

    // URL transcode HLS của item đang phát — đường lui khi direct-play lỗi decode.
    // Rỗng = không có (VD phát file offline).
    private val _transcodeUrl = MutableStateFlow("")
    val transcodeUrl: StateFlow<String> = _transcodeUrl.asStateFlow()

    // true = playUrl đang là direct-play (timeline tuyệt đối → sub side-load khớp chuẩn).
    private val _isDirectPlay = MutableStateFlow(false)
    val isDirectPlay: StateFlow<Boolean> = _isDirectPlay.asStateFlow()

    // Stream index Jellyfin mà player phải TỰ chọn khi direct-play (user đã đổi audio track).
    // -1 = để ExoPlayer dùng track mặc định của file.
    private val _directPlayAudioIndex = MutableStateFlow(-1)
    val directPlayAudioIndex: StateFlow<Int> = _directPlayAudioIndex.asStateFlow()

    // Phim bộ đang phát (null = phim lẻ / offline) — khoá để nhớ track theo phim bộ.
    private var playSeriesId: String? = null
    // Stream index audio lúc MỞ phim nếu khác mặc định, để player đánh dấu tick đúng.
    private var startAudioStreamIndex: Int? = null

    /** Vị trí (trong danh sách audio) của track đang phát lúc mở phim; -1 nếu không có audio nào. */
    fun startAudioListIndex(): Int {
        val tracks = _audioTracks.value
        if (tracks.isEmpty()) return -1
        return tracks.indexOfFirst { it.index == startAudioStreamIndex }.takeIf { it >= 0 }
            ?: tracks.indexOfFirst { it.isDefault }.takeIf { it >= 0 } ?: 0
    }

    /** Gọi khi USER bấm chọn audio trong player (không gọi khi app tự chọn). */
    fun rememberAudioChoice(stream: MediaStream) =
        session.seriesTracks.update(playSeriesId) { it.copy(audio = stream.trackKey()) }

    /** Gọi khi USER bấm chọn phụ đề chính trong player; [url] null = tắt. */
    fun rememberSubtitleChoice(url: String?) {
        if (playSeriesId == null) return
        val streamIndex = _subtitleUrls.value.firstOrNull { it.third == url }?.first
        val stream = _subtitleTracks.value.firstOrNull { it.index == streamIndex }
        if (url != null && stream == null) return
        session.seriesTracks.update(playSeriesId) { it.copy(subtitle = stream?.trackKey(), subtitleOff = url == null) }
        // Tập sau đã tải sẵn sub theo lựa chọn CŨ → tải lại theo lựa chọn mới.
        _nextEpisode.value?.let { warmedSubItems.remove(it.id); warmNextEpisodeSub(it) }
    }

    // Số tập liên tiếp app TỰ chuyển mà không ai đụng vào máy → hỏi "Bạn còn xem không?"
    private var autoPlayStreak = 0

    fun noteInteraction() { autoPlayStreak = 0 }

    fun shouldAskStillWatching(): Boolean = autoPlayStreak >= STILL_WATCHING_AFTER

    // Playback session info for progress reporting
    var playItemId: String = ""; private set
    var playMediaSourceId: String = ""; private set
    var playSessionId: String = ""; private set

    private val _playLoading = MutableStateFlow(false)
    val playLoading: StateFlow<Boolean> = _playLoading.asStateFlow()

    private val _audioTracks = MutableStateFlow<List<MediaStream>>(emptyList())
    val audioTracks: StateFlow<List<MediaStream>> = _audioTracks.asStateFlow()

    private val _subtitleTracks = MutableStateFlow<List<MediaStream>>(emptyList())
    val subtitleTracks: StateFlow<List<MediaStream>> = _subtitleTracks.asStateFlow()

    // Series browser
    private val _seriesMovie = MutableStateFlow<Movie?>(null)
    val seriesMovie: StateFlow<Movie?> = _seriesMovie.asStateFlow()

    private val _seasons = MutableStateFlow<List<SeasonDto>>(emptyList())
    val seasons: StateFlow<List<SeasonDto>> = _seasons.asStateFlow()

    private val _episodes = MutableStateFlow<List<Movie>>(emptyList())
    val episodes: StateFlow<List<Movie>> = _episodes.asStateFlow()

    private val _selectedSeasonId = MutableStateFlow<String?>(null)
    val selectedSeasonId: StateFlow<String?> = _selectedSeasonId.asStateFlow()

    private val _episodesLoading = MutableStateFlow(false)
    val episodesLoading: StateFlow<Boolean> = _episodesLoading.asStateFlow()

    // Watchlist (Xem sau / Favorites)
    private val _watchlist = MutableStateFlow<List<Movie>>(emptyList())
    val watchlist: StateFlow<List<Movie>> = _watchlist.asStateFlow()

    private val _watchlistLoading = MutableStateFlow(false)
    val watchlistLoading: StateFlow<Boolean> = _watchlistLoading.asStateFlow()

    // Jellyseerr — film request
    private val _seerrResults = MutableStateFlow<List<SeerrResult>>(emptyList())
    val seerrResults: StateFlow<List<SeerrResult>> = _seerrResults.asStateFlow()

    private val _seerrLoading = MutableStateFlow(false)
    val seerrLoading: StateFlow<Boolean> = _seerrLoading.asStateFlow()

    // null = idle, non-null = last toast message (success or error)
    private val _seerrMessage = MutableStateFlow<String?>(null)
    val seerrMessage: StateFlow<String?> = _seerrMessage.asStateFlow()

    fun searchSeerr(query: String) {
        if (query.isBlank()) { _seerrResults.value = emptyList(); return }
        viewModelScope.launch {
            _seerrLoading.value = true
            val repo = seerrRepo ?: run { _seerrLoading.value = false; return@launch }
            repo.search(query)
                .onSuccess { _seerrResults.value = it }
                .onFailure { _seerrResults.value = emptyList() }
            _seerrLoading.value = false
        }
    }

    fun submitSeerrRequest(result: SeerrResult) {
        viewModelScope.launch {
            val repo = seerrRepo ?: return@launch
            repo.request(result.mediaType, result.id)
                .onSuccess { _seerrMessage.value = "✅ Đã gửi yêu cầu: ${result.displayTitle}" }
                .onFailure { _seerrMessage.value = "❌ Lỗi: ${it.message}" }
        }
    }

    fun clearSeerrMessage() { _seerrMessage.value = null }

    // Seerr login error
    private val _seerrLoginError = MutableStateFlow<String?>(null)
    val seerrLoginError: StateFlow<String?> = _seerrLoginError.asStateFlow()

    private val _seerrLoggedIn = MutableStateFlow(seerrRepo?.session?.isLoggedIn == true)
    val seerrLoggedIn: StateFlow<Boolean> = _seerrLoggedIn.asStateFlow()

    fun seerrLogin(seerrUrl: String, username: String, password: String) {
        val repo = seerrRepo ?: return
        viewModelScope.launch {
            repo.configure(seerrUrl)
            repo.loginWithJellyfin(username, password)
                .onSuccess { _seerrLoginError.value = null; _seerrLoggedIn.value = true }
                .onFailure { _seerrLoginError.value = it.message }
        }
    }

    fun seerrLogout() { seerrRepo?.logout(); _seerrLoggedIn.value = false }

    fun loadWatchlist() {
        viewModelScope.launch {
            _watchlistLoading.value = true
            _watchlist.value = repo.getFavorites()
            _watchlistLoading.value = false
        }
    }

    fun toggleWatchlist(movie: Movie) {
        viewModelScope.launch {
            // isFavorite: danh sách Xem sau chưa nạp thì vẫn phải biết là đang lưu để BỎ, không thêm lại
            val inList = movie.isFavorite || _watchlist.value.any { it.id == movie.id }
            if (inList) {
                repo.removeFavorite(movie.id)
                _watchlist.value = _watchlist.value.filter { it.id != movie.id }
            } else {
                repo.addFavorite(movie.id)
                _watchlist.value = listOf(movie.copy(isFavorite = true)) + _watchlist.value
            }
            updateOpenItem(movie.id) { it.copy(isFavorite = !inList) }
        }
    }

    /** Sửa item đang mở chi tiết (phim lẻ, phim bộ hoặc tập trong danh sách) mà không phải nạp lại. */
    private fun updateOpenItem(id: String, change: (Movie) -> Movie) {
        _detailMovie.update { if (it?.id == id) change(it) else it }
        _seriesMovie.update { if (it?.id == id) change(it) else it }
        _episodes.update { list -> list.map { if (it.id == id) change(it) else it } }
    }

    // Job của lần fetch mediaSegments/chapters gần nhất — PHẢI huỷ trước khi launch job mới và
    // khi clearPlayUrl(): mở phim A rồi thoát ngay sang phim B, nếu không huỷ thì request của A
    // có thể trả về SAU khi B đã reset state, khiến _mediaSegments/_chapters mang dữ liệu của A
    // trong lúc đang xem B (sai âm thầm, không có lỗi nào báo ra — vd bấm chapter thì seek nhầm
    // mốc của phim khác).
    private var mediaSegmentsJob: kotlinx.coroutines.Job? = null
    private var chaptersJob: kotlinx.coroutines.Job? = null

    /**
     * QUAN TRỌNG: mọi lần re-resolve session PHẢI cập nhật playSessionId/mediaSourceId.
     * Jellyfin, khi nhận reportPlaybackStart, sẽ KILL mọi transcode job của device có
     * PlaySessionId KHÁC id được report — nếu report còn mang id cũ thì chính app tự
     * giết session mới ("[q] command received" trong log ffmpeg sau ~4s, xem được đúng
     * 3 segment ~18-20s rồi treo, watchdog restart lại bị giết tiếp → lặp vô hạn).
     */
    private fun adoptSession(info: JellyfinRepository.PlayInfo) {
        playMediaSourceId = info.mediaSourceId
        playSessionId = info.playSessionId
        // Phải cập nhật theo — nếu không, sau khi đổi audio thì transcodeUrl/isDirectPlay còn
        // giữ giá trị của phiên trước → fallback nhảy nhầm URL, Thông tin phát hiện sai.
        _transcodeUrl.value = info.transcodeUrl
        _isDirectPlay.value = info.isDirectPlay
        _directPlayAudioIndex.value = info.directPlayAudioStreamIndex ?: -1
    }

    /** Re-resolve playback session với AudioStreamIndex mới, trả về stream URL mới. */
    suspend fun resolveAudioSwitch(audioStreamIndex: Int): String? =
        runCatching {
            // allowAudioStreamCopy=false: stream mới bắt đầu giữa file — audio copy sẽ lệch
            // (thừa nội dung cũ từ keyframe trước) → ép re-encode để cắt chính xác
            val info = repo.resolvePlayInfo(playItemId, requestedAudioIndex = audioStreamIndex, allowAudioStreamCopy = false)
            adoptSession(info)
            info.streamUrl
        }.getOrNull()


    fun togglePlayed(movie: Movie) {
        viewModelScope.launch {
            val nowPlayed = !movie.isPlayed
            if (nowPlayed) repo.markPlayed(movie.id) else repo.unmarkPlayed(movie.id)
            // Đổi dấu đã xem ở cả hai chiều đều xoá vị trí đang dở trên server
            updateOpenItem(movie.id) { it.copy(isPlayed = nowPlayed, progress = null, playbackPositionTicks = null) }
            // Đánh dấu cả phim bộ thì mọi tập đổi theo
            val series = _seriesMovie.value
            val season = _selectedSeasonId.value
            if (series?.id == movie.id && season != null) refreshEpisodes(series.id, season)
            // Loại khỏi row "Mới nhất" nếu mark played
            val current = _uiState.value
            if (nowPlayed && current is HomeUiState.Ready) {
                val updated = current.rows.map { row ->
                    if (row.kind == io.satown.tv.data.RowKind.LATEST)
                        row.copy(items = row.items.filter { it.id != movie.id })
                    else row
                }.filter { it.items.isNotEmpty() }
                _uiState.value = current.copy(rows = updated)
            }
        }
    }

    // View All
    private val _viewAllRow = MutableStateFlow<io.satown.tv.data.ContentRow?>(null)
    val viewAllRow: StateFlow<io.satown.tv.data.ContentRow?> = _viewAllRow.asStateFlow()

    fun openViewAll(row: io.satown.tv.data.ContentRow) { _viewAllRow.value = row }

    /** Bấm diễn viên trong chi tiết phim → đóng chi tiết, mở lưới "Phim có <tên>" (tái dùng màn Xem tất cả). */
    fun openPerson(member: io.satown.tv.data.CastMember) {
        personJob?.cancel() // bấm liên tiếp 2 người → chỉ người sau thắng
        personJob = viewModelScope.launch {
            val films = repo.getFilmsWithPerson(member.id)
            if (films.isEmpty()) return@launch
            closeDetail()
            closeSeries()
            openViewAll(io.satown.tv.data.ContentRow(title = "Phim có ${member.name}", items = films))
        }
    }
    fun closeViewAll() { _viewAllRow.value = null }

    /**
     * Thư viện và Sưu tập nạp LƯỜI — `getAllItems(limit=1000)` ×2 là request nặng nhất của app
     * mà phần lớn phiên không dùng tới, để ở đường khởi động thì nó tranh 5 slot/host của OkHttp
     * với các request dựng màn hình chính. Cờ stale được `fetchFromServer` bật sau mỗi lần fetch
     * thành công, để pull-to-refresh vẫn làm mới được dữ liệu tab ở lần mở kế tiếp.
     */
    private var libraryStale = false
    private var boxsetStale = false

    fun openLibrary() {
        _libraryOpen.value = true
        val needsLoad = libraryStale || (_libraryMovies.value.isEmpty() && _librarySeries.value.isEmpty())
        // _libraryLoading chặn nạp chồng: mobile gọi openLibrary() từ LaunchedEffect của
        // LibraryScreen nên đổi tab qua lại nhanh có thể kích hoạt nhiều lần.
        if (!needsLoad || _libraryLoading.value) return
        _libraryLoading.value = true
        libraryStale = false
        viewModelScope.launch {
            // Hai lời gọi chạy SONG SONG (trước đây tuần tự → tốn gấp đôi thời gian chờ)
            val (movies, series) = coroutineScope {
                val m = async { runCatching { repo.getAllItems(ContentType.MOVIES) }.getOrDefault(emptyList()) }
                val s = async { runCatching { repo.getAllItems(ContentType.SERIES) }.getOrDefault(emptyList()) }
                m.await() to s.await()
            }
            // Chỉ ghi đè khi server thực sự trả dữ liệu — lỗi mạng không được xóa trắng tab
            if (movies.isNotEmpty()) _libraryMovies.value = movies
            if (series.isNotEmpty()) _librarySeries.value = series
            _libraryLoading.value = false
        }
    }

    fun closeLibrary() { _libraryOpen.value = false }

    fun openBoxSet() {
        _boxsetOpen.value = true
        _selectedBoxSet.value = null
        _boxsetChildren.value = emptyList()
        val needsLoad = boxsetStale || _boxsetItems.value.isEmpty()
        if (!needsLoad || _boxsetLoading.value) return
        _boxsetLoading.value = true
        boxsetStale = false
        viewModelScope.launch {
            val items = runCatching { repo.getAllBoxSets() }.getOrDefault(emptyList())
            if (items.isNotEmpty()) _boxsetItems.value = items
            _boxsetLoading.value = false
        }
    }

    fun closeBoxSet() {
        _boxsetOpen.value = false
        _selectedBoxSet.value = null
        _boxsetChildren.value = emptyList()
    }

    fun openBoxSetDetail(movie: Movie) {
        _selectedBoxSet.value = movie
        _boxsetChildrenLoading.value = true
        viewModelScope.launch {
            _boxsetChildren.value = runCatching { repo.getBoxSetItems(movie.id) }.getOrDefault(emptyList())
            _boxsetChildrenLoading.value = false
        }
    }

    fun closeBoxSetDetail() {
        _selectedBoxSet.value = null
        _boxsetChildren.value = emptyList()
    }

    fun openSeries(movie: Movie) {
        closeDetail()
        closeSeries()
        _seriesMovie.value = movie
        _episodesLoading.value = true
        loadExtras(movie)
        seriesJob = viewModelScope.launch {
            // Mở đúng mùa đang xem dở. Server chậm/không hỗ trợ thì lấy mùa đầu.
            val nextUp = async { kotlinx.coroutines.withTimeoutOrNull(3_000) { repo.getNextUpSeason(movie.id) } }
            val seasonList = repo.getSeasons(movie.id)
            _seasons.value = seasonList
            val nextIndex = nextUp.await()
            val season = seasonList.firstOrNull { it.index != null && it.index == nextIndex }
                ?: seasonList.firstOrNull { (it.index ?: 0) > 0 } // mùa 0 = tập đặc biệt
                ?: seasonList.firstOrNull()
            _selectedSeasonId.value = season?.id
            if (season != null) _episodes.value = repo.getEpisodes(movie.id, season.id)
            _episodesLoading.value = false
        }
    }

    fun loadEpisodes(seriesId: String, seasonId: String) {
        seriesJob?.cancel() // đổi mùa liên tiếp → chỉ mùa bấm sau cùng thắng
        _selectedSeasonId.value = seasonId
        _episodes.value = emptyList()
        _episodesLoading.value = true
        seriesJob = viewModelScope.launch {
            _episodes.value = repo.getEpisodes(seriesId, seasonId)
            _episodesLoading.value = false
        }
    }

    /** Nạp lại tập của mùa đang xem KHÔNG bật cờ loading — để cập nhật dấu "đã xem" khi từ player về. */
    fun refreshEpisodes(seriesId: String, seasonId: String) {
        viewModelScope.launch {
            val fresh = repo.getEpisodes(seriesId, seasonId)
            if (fresh.isNotEmpty() && _selectedSeasonId.value == seasonId) _episodes.value = fresh
        }
    }

    /**
     * Tải MỌI mùa của series đang mở. Bỏ qua tập đã tải xong hoặc đang trong hàng đợi vì
     * `DownloadRepository.enqueue` xoá entry cũ trước khi tải — gọi lại sẽ làm mất tiến độ.
     * [onQueued] nhận số tập thật sự được đưa vào hàng đợi.
     */
    fun downloadSeries(onQueued: (Int) -> Unit) {
        val series = _seriesMovie.value ?: return
        viewModelScope.launch {
            var queued = 0
            for (season in repo.getSeasons(series.id)) {
                for (ep in repo.getEpisodes(series.id, season.id)) {
                    val repoDl = downloadRepo ?: continue
                    if (repoDl.isDownloaded(ep.id) || repoDl.isQueued(ep.id)) continue
                    downloadMovie(ep)
                    queued++
                }
            }
            onQueued(queued)
        }
    }

    fun closeSeries() {
        seriesJob?.cancel()
        _seriesMovie.value = null
        _seasons.value = emptyList()
        _selectedSeasonId.value = null
        _episodes.value = emptyList()
        _episodesLoading.value = false
        if (_detailMovie.value == null) _detailExtras.value = emptyMap()
    }

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Movie>>(emptyList())
    val searchResults: StateFlow<List<Movie>> = _searchResults.asStateFlow()

    private val _searchActive = MutableStateFlow(false)
    val searchActive: StateFlow<Boolean> = _searchActive.asStateFlow()

    private val _heroItems = MutableStateFlow<List<Movie>>(emptyList())
    val heroItems: StateFlow<List<Movie>> = _heroItems.asStateFlow()

    private val rowsCache = mutableMapOf<ContentType, List<ContentRow>>()
    private val heroCache = mutableMapOf<ContentType, List<Movie>>()

    // Timestamp of the last successful server fetch (0 = never / only from disk cache)
    private val _cacheLastUpdatedMs = MutableStateFlow(0L)
    val cacheLastUpdatedMs: StateFlow<Long> = _cacheLastUpdatedMs.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Không null khi fetch mới nhất thất bại (server down / mất mạng) dù vẫn còn cache để hiển thị.
    private val _serverError = MutableStateFlow<String?>(null)
    val serverError: StateFlow<String?> = _serverError.asStateFlow()

    init {
        if (session.isLoggedIn) loadWithCache()
    }

    private fun loadWithCache() {
        viewModelScope.launch {
            // 1. Try disk cache first — show immediately if available
            val snapshot = cache.load()
            if (snapshot != null && snapshot.rows.isNotEmpty()) {
                snapshot.rows.forEach { (k, v) -> rowsCache[k] = v }
                snapshot.heroItems.forEach { (k, v) -> heroCache[k] = v }
                _libraryMovies.value = snapshot.libraryMovies
                _librarySeries.value = snapshot.librarySeries
                _boxsetItems.value = snapshot.boxsetItems
                _cacheLastUpdatedMs.value = snapshot.savedAtMs
                displayCurrentTab()
            } else {
                _uiState.value = HomeUiState.Loading
            }
            // 2. Fetch from server (background if cache was shown, foreground if no cache)
            fetchFromServer(showLoading = snapshot == null)
        }
    }

    private suspend fun fetchFromServer(showLoading: Boolean = false) {
        if (showLoading) _uiState.value = HomeUiState.Loading
        _isRefreshing.value = true

        val fetched = coroutineScope {
            // Ping health-check CHẠY SONG SONG với fetch → biết mất kết nối mà không phải chờ thêm 1 vòng timeout
            val reachableJob = async { repo.checkConnection() }
            val rowJobs = ContentType.entries.associateWith { type ->
                async { runCatching { repo.getHomeRowsByType(type) }.getOrDefault(emptyList()) }
            }
            val heroJobs = ContentType.entries.associateWith { type ->
                async { runCatching { repo.getHeroItems(type) }.getOrDefault(emptyList()) }
            }
            // KHÔNG nạp Thư viện / Sưu tập ở đây nữa — xem ghi chú ở libraryStale.
            FetchResult(
                rows = rowJobs.entries.associate { (k, v) -> k to v.await() },
                hero = heroJobs.entries.associate { (k, v) -> k to v.await() },
            ) to reachableJob.await()
        }
        val (rowResults, heroResults) = fetched.first
        val reachable = fetched.second

        // Only overwrite cache if server actually returned data — prevents empty results
        // (e.g. network error) from wiping out existing cached content
        var anyRowsFetched = false
        rowResults.forEach { (type, rows) ->
            if (rows.isNotEmpty()) { rowsCache[type] = rows; anyRowsFetched = true }
        }
        heroResults.forEach { (type, items) ->
            if (items.isNotEmpty()) heroCache[type] = items
        }

        _isRefreshing.value = false

        if (anyRowsFetched) {
            // Server còn sống và dữ liệu home vừa mới → đánh dấu Thư viện/Sưu tập cần nạp lại
            // ở lần mở tab kế tiếp (giữ nguyên hiệu lực của pull-to-refresh mà không phải
            // kéo 2000 item ngay bây giờ).
            libraryStale = true
            boxsetStale = true
            _serverError.value = null // fetch thành công → xóa cảnh báo
            _cacheLastUpdatedMs.value = System.currentTimeMillis()
            displayCurrentTab()
            warmContinueWatchingSubs() // warm sub phim đang xem trước → bấm Play sub có liền
            cache.save(
                rows = rowsCache.toMap(),
                heroItems = heroCache.toMap(),
                libraryMovies = _libraryMovies.value,
                librarySeries = _librarySeries.value,
                boxsetItems = _boxsetItems.value,
            )
        } else {
            // Không có row nào → dùng kết quả ping (đã chạy song song) phân biệt server down vs thư viện trống.
            if (!reachable) {
                _serverError.value = "Không kết nối được máy chủ — đang xem dữ liệu đã lưu."
                if (_uiState.value is HomeUiState.Loading) {
                    _uiState.value = HomeUiState.Error("Không kết nối được máy chủ. Kiểm tra server / kết nối mạng.")
                }
            } else {
                _serverError.value = null // server ok, chỉ là rỗng
            }
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch { fetchFromServer(showLoading = false) }
    }

    private fun loadAllTabs() {
        viewModelScope.launch { fetchFromServer(showLoading = true) }
    }

    private fun displayCurrentTab() {
        val type = _selectedContentType.value
        val genre = _selectedGenre.value
        val rawRows = rowsCache[type] ?: emptyList()
        val rows = if (genre == null) rawRows else {
            rawRows.map { row ->
                row.copy(items = row.items.filter { it.genres.any { g -> g.equals(genre, ignoreCase = true) } })
            }.filter { it.items.isNotEmpty() }
        }
        _heroItems.value = heroCache[type] ?: emptyList()
        val featured = rows.firstOrNull()?.items?.firstOrNull()
        _uiState.value = if (featured != null) HomeUiState.Ready(featured, rows)
        else HomeUiState.Error("Không có nội dung")
    }

    fun selectContentType(type: ContentType) {
        if (_selectedContentType.value == type) return
        _selectedContentType.value = type
        _selectedGenre.value = null
        if (rowsCache.containsKey(type)) {
            displayCurrentTab()
        } else {
            viewModelScope.launch {
                _uiState.value = HomeUiState.Loading
                val rowsDeferred = async { runCatching { repo.getHomeRowsByType(type) }.getOrDefault(emptyList()) }
                val heroDeferred = async { runCatching { repo.getHeroItems(type) }.getOrDefault(emptyList()) }
                rowsCache[type] = rowsDeferred.await()
                heroCache[type] = heroDeferred.await()
                displayCurrentTab()
            }
        }
    }

    fun selectGenre(genre: String?) {
        _selectedGenre.value = if (_selectedGenre.value == genre) null else genre
        displayCurrentTab()
    }

    // --- Detail modal ---

    // Dedup warm — mỗi phim chỉ warm sub 1 lần/session (tránh đè tải server).
    private val warmedSubItems = mutableSetOf<String>()

    private fun subCacheKey(itemId: String, streamIndex: Int) = "sub_${itemId}_$streamIndex"

    /**
     * PHẢI dùng chung logic với `resolvePlayInfo` — cache key warm sub là
     * `sub_<itemId>_<streamIndex>`, hai bên chọn lệch nhau là warm đổ sông đổ biển
     * (cache miss âm thầm → sub lại trễ). Xem [defaultSubtitleIndexFor].
     */
    private fun defaultSubStream(subs: List<MediaStream>, seriesId: String?): MediaStream? =
        subs.getOrNull(defaultSubtitleIndexFor(subs, session.preferredSubtitleLanguage, session.seriesTracks.get(seriesId)))

    /** Warm sub mặc định về FILE LOCAL → lúc phát side-load thẳng, sub sẵn ngay cùng video. */
    private fun warmDefaultSub(itemId: String, seriesId: String?, mediaSourceId: String, subs: List<MediaStream>) {
        val def = defaultSubStream(subs, seriesId) ?: return
        if (!warmedSubItems.add(itemId)) return
        viewModelScope.launch {
            cache.cacheSubtitle(subCacheKey(itemId, def.index), repo.subtitleStreamUrl(itemId, mediaSourceId, def.index))
        }
    }

    /**
     * Warm sub cho các phim "Tiếp tục xem" ngay khi home load — luồng này bấm Play THẲNG (không qua
     * detail) nên cần warm trước để bấm là sub có liền. Dedup + giới hạn để không đè tải server.
     */
    private fun warmContinueWatchingSubs() {
        val cw = rowsCache.values.flatten()
            .filter { it.kind == RowKind.CONTINUE_WATCHING }
            .flatMap { it.items }
            .filter { it.type != "Series" && it.id !in warmedSubItems }
            .take(5)
        cw.forEach { movie ->
            viewModelScope.launch {
                val source = repo.getPlaybackInfo(movie.id)?.mediaSources?.firstOrNull() ?: return@launch
                val subs = source.mediaStreams?.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) } ?: return@launch
                val mediaSourceId = source.id?.replace("-", "") ?: movie.id.replace("-", "")
                warmDefaultSub(movie.id, movie.seriesId, mediaSourceId, subs)
            }
        }
    }

    /** Mở chi tiết. Phim bộ có màn riêng (kèm danh sách tập) nên rẽ sang [openSeries]. */
    fun openDetail(movie: Movie) {
        if (movie.type == "Series") return openSeries(movie)
        _detailMovie.value = movie
        loadExtras(movie)
        // Fetch tracks song song — sẵn sàng cho Audio/Sub picker
        viewModelScope.launch {
            val source = repo.getPlaybackInfo(movie.id)?.mediaSources?.firstOrNull()
            val streams = source?.mediaStreams ?: emptyList()
            val subs = streams.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) }
            updateExtras(movie.id) {
                it.copy(
                    mediaInfo = io.satown.tv.data.mediaInfoOf(source),
                    audioTracks = streams.filter { s -> s.type == "Audio" },
                    subtitleTracks = subs,
                )
            }
            if (_detailMovie.value?.id != movie.id) return@launch
            // Warm sub mặc định NGAY khi mở detail → Jellyfin trích xuất sẵn, bấm Play sub có liền
            // (thay vì chờ ffmpeg tách sub lúc phát — chậm nhất với phim đang xem dở có sub nhúng).
            val mediaSourceId = source?.id?.replace("-", "") ?: movie.id.replace("-", "")
            warmDefaultSub(movie.id, movie.seriesId, mediaSourceId, subs)
        }
    }

    private fun updateExtras(id: String, change: (DetailExtras) -> DetailExtras) {
        _detailExtras.update { it + (id to change(it[id] ?: DetailExtras())) }
    }

    private fun loadExtras(movie: Movie) {
        viewModelScope.launch {
            val similar = repo.getSimilarItems(movie.id)
            updateExtras(movie.id) { it.copy(similar = similar) }
        }
        viewModelScope.launch {
            val details = repo.getItemDetails(movie.id) ?: return@launch
            // Item trong danh sách/cache có thể cũ (thiếu logo, sai tiến độ) → thay bằng bản vừa lấy
            updateOpenItem(movie.id) { details.item }
            updateExtras(movie.id) {
                it.copy(
                    trailers = details.extras.trailers,
                    features = details.extras.features,
                    studios = details.extras.studios,
                    countries = details.extras.countries,
                )
            }
            val cast = repo.getCast(details.people)
            updateExtras(movie.id) { it.copy(cast = cast) }
        }
    }

    fun closeDetail() {
        _detailMovie.value = null
        if (_seriesMovie.value == null) _detailExtras.value = emptyMap()
    }

    // --- Playback ---

    /**
     * Phim đang xem dở → hiện popup "Xem tiếp / Xem từ đầu" thay vì phát ngay. Vừa cho user chọn,
     * vừa tạo thời gian warm sub trước khi phát (fix sub trễ khi resume mp4 sub nhúng).
     * Phim chưa xem / không có tiến trình → phát thẳng.
     */
    fun promptOrPlay(movie: Movie) {
        val hasProgress = (movie.playbackPositionTicks ?: 0L) > 0L
        if (hasProgress) {
            _resumePrompt.value = movie
            // Warm sub ngay khi popup mở → tới lúc user bấm chọn thì Jellyfin đã tách sub xong.
            viewModelScope.launch {
                val source = repo.getPlaybackInfo(movie.id)?.mediaSources?.firstOrNull() ?: return@launch
                val subs = source.mediaStreams?.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) } ?: return@launch
                val mediaSourceId = source.id?.replace("-", "") ?: movie.id.replace("-", "")
                warmDefaultSub(movie.id, movie.seriesId, mediaSourceId, subs)
            }
        } else {
            play(movie)
        }
    }

    fun dismissResumePrompt() { _resumePrompt.value = null }

    fun play(movie: Movie, preSelectedAudioIndex: Int? = null, preSelectedSubIndex: Int? = null, fromStart: Boolean = false, keepDetail: Boolean = false) {
        _resumePrompt.value = null
        if (!keepDetail) closeDetail() // trailer/nội dung thêm: xem xong quay lại đúng màn chi tiết
        _nowPlayingTitle.value = movie.title
        _nowPlayingRating.value = movie.rating
        _localAudioLanguage.value = null // chỉ dùng cho phát offline
        playSeriesId = movie.seriesId
        autoPlayStreak = 0
        _playLoading.value = true
        viewModelScope.launch {
            // fromStart = user chọn "Xem từ đầu" → bỏ qua tiến trình đã lưu, phát từ 0.
            val playInfo = repo.resolvePlayInfo(
                movie.id, movie.playbackPositionTicks,
                requestedAudioIndex = preSelectedAudioIndex, startFromZero = fromStart,
                seriesTracks = session.seriesTracks.get(movie.seriesId),
            )
            // Track list cho player lấy luôn từ playInfo — không gọi PlaybackInfo lần 2
            startAudioStreamIndex = playInfo.audioStreamIndex
            _audioTracks.value = playInfo.audioStreams
            _subtitleTracks.value = playInfo.subtitleStreams
            // preSelectedSubIndex là stream.index từ Jellyfin; map sang vị trí trong subtitleUrls list
            val overrideSubIdx = when {
                preSelectedSubIndex == -1 -> -1  // user muốn tắt sub
                preSelectedSubIndex != null ->
                    playInfo.subtitleUrls.indexOfFirst { it.first == preSelectedSubIndex }.takeIf { it >= 0 }
                else -> null
            }
            val effectiveSubIdx = overrideSubIdx ?: playInfo.defaultSubtitleUrlIndex

            // Sub mặc định: tải về FILE LOCAL rồi side-load thẳng → sub sẵn NGAY cùng video, không
            // phải chờ ExoPlayer tải sub qua mạng. Warm trước (home/detail/popup) nên thường tức
            // thì; chờ tối đa 6s rồi fallback URL remote để video không kẹt nếu tách sub chậm.
            var subs = playInfo.subtitleUrls
            val defaultEntry = subs.getOrNull(effectiveSubIdx)
            if (defaultEntry != null) {
                val localUri = kotlinx.coroutines.withTimeoutOrNull(6000) {
                    cache.cacheSubtitle(subCacheKey(movie.id, defaultEntry.first), defaultEntry.third)
                }
                if (localUri != null) {
                    subs = subs.toMutableList().also { it[effectiveSubIdx] = defaultEntry.copy(third = localUri) }
                }
            }
            _subtitleUrls.value = subs
            _defaultSubtitleIndex.value = effectiveSubIdx
            _startPositionMs.value = playInfo.startPositionMs
            playItemId = playInfo.itemId
            playMediaSourceId = playInfo.mediaSourceId
            playSessionId = playInfo.playSessionId
            _defaultSubtitleContent.value = null
            _transcodeUrl.value = playInfo.transcodeUrl
            _isDirectPlay.value = playInfo.isDirectPlay
            _directPlayAudioIndex.value = playInfo.directPlayAudioStreamIndex ?: -1
            _playUrl.value = playInfo.streamUrl
            _playLoading.value = false
        }
        mediaSegmentsJob?.cancel()
        _mediaSegments.value = emptyList()
        mediaSegmentsJob = viewModelScope.launch { _mediaSegments.value = repo.getMediaSegments(movie.id) }
        chaptersJob?.cancel()
        _chapters.value = emptyList()
        chaptersJob = viewModelScope.launch { _chapters.value = repo.getChapters(movie.id) }
        _nextEpisode.value = null
        // Tìm tập tiếp theo nếu là Episode + prefetch sub tập kế để "Tập tiếp theo" chạy mượt
        if (movie.type == "Episode" && movie.seriesId != null) {
            viewModelScope.launch {
                val next = findNextEpisode(movie)
                _nextEpisode.value = next
                if (next != null) warmNextEpisodeSub(next)
            }
        }
    }

    /**
     * Prefetch sub tập TIẾP THEO về file local trong lúc đang xem tập hiện tại → bấm "Tập tiếp theo"
     * (hoặc auto-play cuối tập) là sub có liền, không delay. Hoãn ~8s để stream hiện tại ổn định
     * trước, tránh tranh tài nguyên server (transcode + trích xuất sub cùng lúc).
     */
    private fun warmNextEpisodeSub(next: Movie) {
        if (next.id in warmedSubItems) return
        viewModelScope.launch {
            delay(8_000)
            val source = repo.getPlaybackInfo(next.id)?.mediaSources?.firstOrNull() ?: return@launch
            val subs = source.mediaStreams?.filter { it.type == "Subtitle" && isTextSubtitle(it.codec) } ?: return@launch
            val mediaSourceId = source.id?.replace("-", "") ?: next.id.replace("-", "")
            warmDefaultSub(next.id, next.seriesId, mediaSourceId, subs)
        }
    }

    private suspend fun findNextEpisode(current: Movie): Movie? {
        val seriesId = current.seriesId ?: return null
        val seasons = runCatching { repo.getSeasons(seriesId) }.getOrNull() ?: return null
        // Tập tiếp theo trong cùng season
        val currentSeasonId = seasons.firstOrNull { it.index == current.seasonNumber }?.id
        if (currentSeasonId != null) {
            val eps = runCatching { repo.getEpisodes(seriesId, currentSeasonId) }.getOrNull() ?: emptyList()
            val idx = eps.indexOfFirst { it.episodeNumber == current.episodeNumber }
            if (idx >= 0 && idx + 1 < eps.size) return eps[idx + 1]
        }
        // Chuyển sang season tiếp theo, tập đầu
        val nextSeason = seasons.filter { it.index != null && it.index > (current.seasonNumber ?: 0) }
            .minByOrNull { it.index!! }
        if (nextSeason != null) {
            val eps = runCatching { repo.getEpisodes(seriesId, nextSeason.id) }.getOrNull() ?: emptyList()
            return eps.firstOrNull()
        }
        return null
    }

    /** [auto] = hết giờ đếm ngược nên app tự chuyển; false = user bấm. */
    fun playNextEpisode(auto: Boolean = false) {
        val next = _nextEpisode.value ?: return
        val streak = if (auto) autoPlayStreak + 1 else 0
        play(next)
        autoPlayStreak = streak // đặt SAU play() vì play() đưa về 0
    }

    fun reportPlaybackStart(positionMs: Long) {
        viewModelScope.launch { repo.reportStart(playItemId, playMediaSourceId, playSessionId, positionMs) }
    }

    fun reportPlaybackProgress(positionMs: Long, isPaused: Boolean) {
        viewModelScope.launch { repo.reportProgress(playItemId, playMediaSourceId, playSessionId, positionMs, isPaused) }
    }

    fun reportPlaybackStopped(positionMs: Long) {
        viewModelScope.launch { repo.reportStopped(playItemId, playMediaSourceId, playSessionId, positionMs) }
    }

    fun clearPlayUrl() {
        _playUrl.value = null
        _playLoading.value = false
        _audioTracks.value = emptyList()
        _subtitleTracks.value = emptyList()
        _subtitleUrls.value = emptyList()
        _defaultSubtitleContent.value = null
        _transcodeUrl.value = ""
        _isDirectPlay.value = false
        _directPlayAudioIndex.value = -1
        _startPositionMs.value = 0L
        _nextEpisode.value = null
        // Huỷ job fetch đang bay của phim vừa thoát — không thì kết quả trả về trễ sẽ ghi đè
        // state của phim MỚI mở sau đó (xem giải thích ở khai báo mediaSegmentsJob/chaptersJob).
        mediaSegmentsJob?.cancel()
        _mediaSegments.value = emptyList()
        chaptersJob?.cancel()
        _chapters.value = emptyList()
    }

    // --- Search ---

    fun openSearch() { _searchActive.value = true }

    fun closeSearch() {
        _searchActive.value = false
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            viewModelScope.launch { _searchResults.value = repo.search(query) }
        } else {
            _searchResults.value = emptyList()
        }
    }

    fun login(serverUrl: String, username: String, password: String) {
        viewModelScope.launch {
            _loginError.value = null
            repo.login(serverUrl, username, password)
                .onSuccess { _isLoggedIn.value = true; loadAllTabs() }
                .onFailure { _loginError.value = it.message ?: "Đăng nhập thất bại" }
        }
    }

    fun logout() {
        val revokeToken = repo.prepareTokenRevocation() // chốt token TRƯỚC khi xoá phiên
        session.clear()
        viewModelScope.launch { revokeToken() }
        _isLoggedIn.value = false
        _uiState.value = HomeUiState.Loading
        rowsCache.clear()
        heroCache.clear()
        _libraryMovies.value = emptyList()
        _librarySeries.value = emptyList()
        _boxsetItems.value = emptyList()
        _cacheLastUpdatedMs.value = 0L
        viewModelScope.launch { cache.clear() }
    }

    private data class FetchResult(
        val rows: Map<ContentType, List<ContentRow>>,
        val hero: Map<ContentType, List<Movie>>,
    )

    /**
     * Download offline. [subStreamIndex]: stream index sub user chọn trên detail
     * (-1 = tắt, không tải sub; null = auto VI→EN). [audioLanguage]: pre-select khi phát offline
     * (file gốc chứa đủ mọi audio track).
     */
    fun downloadMovie(movie: Movie, audioLanguage: String? = null, subStreamIndex: Int? = null) {
        viewModelScope.launch {
            val subtitleUrl = if (subStreamIndex == -1) null else runCatching {
                repo.findSubtitleUrl(movie.id, preferredStreamIndex = subStreamIndex)
            }.getOrNull()
            downloadRepo?.enqueue(movie, session.serverUrl, session.token, subtitleUrl, audioLanguage)
        }
    }

    fun pauseDownload(movieId: String) { downloadRepo?.pause(movieId) }
    fun resumeDownload(movieId: String) { downloadRepo?.resume(movieId, session.serverUrl, session.token) }

    // Ngôn ngữ audio ưu tiên khi phát file offline (user đã chọn lúc download)
    private val _localAudioLanguage = MutableStateFlow<String?>(null)
    val localAudioLanguage: StateFlow<String?> = _localAudioLanguage.asStateFlow()

    fun playLocalFile(downloaded: io.satown.tv.data.DownloadedMovie) {
        _nowPlayingTitle.value = downloaded.title
        _nowPlayingRating.value = null // entry offline không lưu rating
        _localAudioLanguage.value = downloaded.audioLanguage
        playItemId = downloaded.id
        playSeriesId = null
        startAudioStreamIndex = null
        autoPlayStreak = 0
        playMediaSourceId = ""
        playSessionId = "local-${System.currentTimeMillis()}"
        _startPositionMs.value = 0L
        // File offline = phát thẳng file gốc → cũng là direct-play, không có đường lui transcode.
        _transcodeUrl.value = ""
        _isDirectPlay.value = true
        _audioTracks.value = emptyList()
        // Dựng ĐỦ ba thứ (tracks + urls + index mặc định) — thiếu một là sub không hiện dù file có
        // sẵn: xem OfflineSubtitle. Đừng chỉ đặt `_subtitleUrls` như trước.
        val offlineSub = offlineSubtitleFor(
            downloaded.subtitlePath,
            fileUsable = downloaded.subtitlePath?.let { java.io.File(it).let { f -> f.isFile && f.length() > 0 } } == true,
        )
        _subtitleTracks.value = offlineSub.streams
        _subtitleUrls.value = offlineSub.urls
        _defaultSubtitleIndex.value = offlineSub.defaultIndex
        // Nội dung sub preload của phim ONLINE trước đó vẫn nằm đây: ở chế độ offset âm player so
        // `url == subtitleUrls[defaultIndex]` rồi dùng nó → hiện sub của PHIM KHÁC.
        _defaultSubtitleContent.value = null
        _playUrl.value = "file://${downloaded.filePath}"
    }

    fun deleteDownload(movieId: String) {
        downloadRepo?.delete(movieId)
    }

    class Factory(
        private val repo: JellyfinRepository,
        private val session: JellyfinSession,
        private val cache: MetadataCache,
        private val seerrRepo: JellyseerrRepository? = null,
        private val downloadRepo: DownloadRepository? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>) =
            HomeViewModel(repo, session, cache, seerrRepo, downloadRepo) as T
    }
}






