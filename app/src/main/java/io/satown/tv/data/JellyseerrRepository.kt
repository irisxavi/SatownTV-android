package io.satown.tv.data

import io.satown.tv.data.jellyseerr.InMemoryCookieJar
import io.satown.tv.data.jellyseerr.JellyseerrService
import io.satown.tv.data.jellyseerr.SeerrJellyfinLoginRequest
import io.satown.tv.data.jellyseerr.SeerrRequestBody
import io.satown.tv.data.jellyseerr.SeerrResult
import io.satown.tv.data.jellyseerr.buildJellyseerrService
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class JellyseerrRepository(val session: JellyseerrSession) {

    private val cookieJar = InMemoryCookieJar()
    private var service: JellyseerrService? = null

    init {
        if (session.isLoggedIn) {
            restoreCookie()
            service = buildService()
        }
    }

    private fun restoreCookie() {
        val cookie = session.sessionCookie.ifBlank { return }
        val url = session.serverUrl.toHttpUrlOrNull() ?: return
        cookieJar.saveFromResponse(url, listOf(
            Cookie.Builder()
                .name("connect.sid")
                .value(cookie)
                .domain(url.host)
                .path("/")
                .build()
        ))
    }

    private fun buildService(): JellyseerrService? {
        if (!session.isConfigured) return null
        return buildJellyseerrService(session.serverUrl, cookieJar)
    }

    fun configure(seerrUrl: String) {
        session.serverUrl = seerrUrl.trimEnd('/')
        cookieJar.clear()
        service = buildService()
    }

    /** Login to Seerr using Jellyfin username/password. Seerr uses its own stored Jellyfin server config. */
    suspend fun loginWithJellyfin(username: String, password: String): Result<Unit> {
        val svc = service ?: return Result.failure(Exception("Chưa nhập Seerr URL"))
        return runCatching {
            svc.loginJellyfin(SeerrJellyfinLoginRequest(username = username, password = password))
            val cookie = cookieJar.sessionCookie
                ?: throw Exception("Không nhận được session — kiểm tra lại Seerr URL")
            session.email = username
            session.sessionCookie = cookie
        }
    }

    suspend fun search(query: String): Result<List<SeerrResult>> {
        val svc = service ?: return Result.failure(Exception("Chưa cài đặt Seerr"))
        return runCatching { svc.search(query).results }
    }

    suspend fun request(mediaType: String, mediaId: Int): Result<Unit> {
        val svc = service ?: return Result.failure(Exception("Chưa cài đặt Seerr"))
        return runCatching {
            val tvdbId: Int?
            val seasons: List<Int>?
            if (mediaType == "tv") {
                val details = svc.getTvDetails(mediaId)
                seasons = details.seasons.map { it.seasonNumber }.filter { it > 0 }.ifEmpty { listOf(1) }
                tvdbId = details.externalIds?.tvdbId
            } else {
                seasons = null
                tvdbId = null
            }
            svc.createRequest(SeerrRequestBody(mediaType, mediaId, seasons, tvdbId))
        }
    }

    fun logout() {
        cookieJar.clear()
        session.clear()
        service = null
    }
}
