package io.satown.tv.data.jellyfin

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JellyfinService {

    @POST("Users/AuthenticateByName")
    suspend fun authenticate(
        @Body body: AuthRequest,
    ): AuthResponse

    /** Huỷ token đang dùng ở phía server. */
    @POST("Sessions/Logout")
    suspend fun logout(@Header("X-Emby-Token") token: String): retrofit2.Response<Unit>

    @GET("Users/{userId}/Items/Resume")
    suspend fun getContinueWatching(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("Limit") limit: Int = 12,
        @Query("Fields") fields: String = "Overview",
        @Query("IncludeItemTypes") types: String = "Movie,Episode",
    ): ItemsResponse

    @GET("Users/{userId}/Items/Latest")
    suspend fun getLatestItems(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("Limit") limit: Int = 16,
        @Query("Fields") fields: String = "Overview",
        @Query("IncludeItemTypes") types: String = "Movie,Episode",
    ): List<BaseItemDto>

    @GET("Users/{userId}/Items")
    suspend fun getItems(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("SortBy") sortBy: String = "DateCreated",
        @Query("SortOrder") sortOrder: String = "Descending",
        // Nullable CÓ CHỦ Ý: tra item Person theo `ids` thì PHẢI truyền null — giữ mặc định "Movie"
        // là server lọc mất chính các Person, trả 0 kết quả (đã đo trên server thật).
        @Query("IncludeItemTypes") types: String? = "Movie",
        @Query("Recursive") recursive: Boolean = true,
        @Query("Limit") limit: Int = 500,
        @Query("Fields") fields: String = "Overview,Genres,UserData",
        @Query("PersonIds") personIds: String? = null,
        @Query("Ids") ids: String? = null,
        // Không truyền thì Jellyfin GỘP phim vào bộ sưu tập ở một số query → đếm/liệt kê thiếu phim.
        @Query("CollapseBoxSetItems") collapseBoxSetItems: Boolean? = null,
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun getBoxSets(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("IncludeItemTypes") types: String = "BoxSet",
        @Query("Recursive") recursive: Boolean = true,
        @Query("SortBy") sortBy: String = "SortName",
        @Query("SortOrder") sortOrder: String = "Ascending",
        @Query("Fields") fields: String = "Overview,Genres",
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun getBoxSetItems(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("ParentId") parentId: String,
        @Query("Recursive") recursive: Boolean = true,
        @Query("Fields") fields: String = "Overview,Genres,UserData",
    ): ItemsResponse

    @GET("Users/{userId}/Items")
    suspend fun searchItems(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("SearchTerm") query: String,
        @Query("IncludeItemTypes") types: String = "Movie,Series,Episode",
        @Query("Recursive") recursive: Boolean = true,
        @Query("Limit") limit: Int = 30,
        @Query("Fields") fields: String = "Overview,Genres,UserData",
    ): ItemsResponse

    @GET("Users/{userId}/Suggestions")
    suspend fun getSuggestions(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("IncludeItemTypes") types: String = "Movie",
        @Query("Limit") limit: Int = 6,
        @Query("Fields") fields: String = "Overview,Genres,UserData",
    ): ItemsResponse

    @GET("Items/{itemId}/Similar")
    suspend fun getSimilarItems(
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("Limit") limit: Int = 10,
        @Query("Fields") fields: String = "Overview,Genres,UserData",
    ): ItemsResponse

    @GET("Shows/{seriesId}/Seasons")
    suspend fun getSeasons(
        @Path("seriesId") seriesId: String,
        @Header("X-Emby-Token") token: String,
        @Query("UserId") userId: String,
        @Query("Fields") fields: String = "Overview",
    ): SeasonsResponse

    @GET("Shows/{seriesId}/Episodes")
    suspend fun getEpisodes(
        @Path("seriesId") seriesId: String,
        @Header("X-Emby-Token") token: String,
        @Query("UserId") userId: String,
        @Query("SeasonId") seasonId: String,
        @Query("Fields") fields: String = "Overview,UserData,MediaStreams",
    ): ItemsResponse

    @POST("Sessions/Playing")
    suspend fun reportPlaybackStart(
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackProgressRequest,
    )

    @POST("Sessions/Playing/Progress")
    suspend fun reportPlaybackProgress(
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackProgressRequest,
    )

    @POST("Sessions/Playing/Stopped")
    suspend fun reportPlaybackStopped(
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackProgressRequest,
    )

    @GET("Users/{userId}/Items")
    suspend fun getFavoriteItems(
        @Path("userId") userId: String,
        @Header("X-Emby-Token") token: String,
        @Query("Filters") filters: String = "IsFavorite",
        @Query("IncludeItemTypes") types: String = "Movie,Series",
        @Query("Recursive") recursive: Boolean = true,
        @Query("SortBy") sortBy: String = "DateCreated",
        @Query("SortOrder") sortOrder: String = "Descending",
        @Query("Fields") fields: String = "Overview,Genres,UserData",
    ): ItemsResponse

    @POST("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun markFavorite(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
    )

    @DELETE("Users/{userId}/FavoriteItems/{itemId}")
    suspend fun unmarkFavorite(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
    )

    @POST("Users/{userId}/PlayedItems/{itemId}")
    suspend fun markPlayed(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
    )

    @DELETE("Users/{userId}/PlayedItems/{itemId}")
    suspend fun unmarkPlayed(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
    )

    @GET("Users/{userId}/Items/{itemId}")
    suspend fun getItem(
        @Path("userId") userId: String,
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("Fields") fields: String = "UserData",
    ): BaseItemDto

    @GET("Items/{itemId}/LocalTrailers")
    suspend fun getLocalTrailers(
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("userId") userId: String,
    ): List<BaseItemDto>

    @GET("Items/{itemId}/SpecialFeatures")
    suspend fun getSpecialFeatures(
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("userId") userId: String,
    ): List<BaseItemDto>

    /** Tập kế tiếp của một phim bộ — dùng để mở đúng mùa đang xem dở. */
    @GET("Shows/NextUp")
    suspend fun getNextUp(
        @Header("X-Emby-Token") token: String,
        @Query("UserId") userId: String,
        @Query("SeriesId") seriesId: String,
        @Query("Limit") limit: Int = 1,
    ): ItemsResponse

    @POST("Items/{itemId}/PlaybackInfo")
    suspend fun getPlaybackInfo(
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("UserId") userId: String,
        @Body body: PlaybackInfoRequest = PlaybackInfoRequest(),
    ): PlaybackInfoResponse

    // MediaSegments (Jellyfin 10.9+ / Intro Skipper) — mốc Intro/Outro để hiện nút "Bỏ qua".
    @GET("MediaSegments/{itemId}")
    suspend fun getMediaSegments(
        @Path("itemId") itemId: String,
        @Header("X-Emby-Token") token: String,
        @Query("includeSegmentTypes") types: String = "Intro,Outro",
    ): MediaSegmentsResponse
}
