package io.satown.tv.data.jellyseerr

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class SeerrLoginResponse(
    val id: Int = 0,
    val email: String = "",
    val displayName: String? = null,
    val username: String? = null,
)

interface JellyseerrService {

    @POST("api/v1/auth/jellyfin")
    suspend fun loginJellyfin(@Body body: SeerrJellyfinLoginRequest): SeerrLoginResponse

    @GET("api/v1/search")
    suspend fun search(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("language") language: String = "vi",
    ): SeerrSearchResponse

    @GET("api/v1/tv/{id}")
    suspend fun getTvDetails(@Path("id") id: Int): SeerrTvDetails

    @POST("api/v1/request")
    suspend fun createRequest(@Body body: SeerrRequestBody)
}

/** CookieJar that keeps the connect.sid session cookie in memory. */
class InMemoryCookieJar : CookieJar {
    private val store = mutableListOf<Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        store.removeAll { it.name == "connect.sid" }
        store.addAll(cookies.filter { it.name == "connect.sid" })
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = store.toList()

    fun clear() = store.clear()

    val sessionCookie: String? get() = store.firstOrNull { it.name == "connect.sid" }?.value
}

private val json = Json { ignoreUnknownKeys = true; isLenient = true }

fun buildJellyseerrService(serverUrl: String, cookieJar: InMemoryCookieJar): JellyseerrService {
    val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    val client = io.satown.tv.data.SatownHttp.newBuilder()
        .cookieJar(cookieJar)
        .build()
    return Retrofit.Builder()
        .baseUrl(base)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(JellyseerrService::class.java)
}
