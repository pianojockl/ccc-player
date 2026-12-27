package org.pianojockl.cccplayer.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.URLEncoder

class ApiException(message: String) : IOException(message)

class CccApi(
    private val client: OkHttpClient,
    private val json: Json,
    private val mediaBaseUrl: String = "https://media.ccc.de",
    private val streamingBaseUrl: String = "https://streaming.media.ccc.de",
) {

    suspend fun conferences(): List<ConferenceDto> =
        getJson<ConferencesResponseDto>("$mediaBaseUrl/public/conferences").conferences

    suspend fun conference(acronym: String): ConferenceDetailDto =
        getJson("$mediaBaseUrl/public/conferences/${acronym.urlEncoded()}")

    suspend fun event(slug: String): EventDto =
        getJson("$mediaBaseUrl/public/events/${slug.urlEncoded()}")

    suspend fun search(query: String): List<EventDto> =
        getJson<EventsResponseDto>(
            "$mediaBaseUrl/public/events/search?q=${query.urlEncoded()}&per_page=50",
        ).events

    suspend fun recent(): List<EventDto> =
        getJson<EventsResponseDto>("$mediaBaseUrl/public/events/recent?per_page=40").events

    suspend fun live(): List<LiveConferenceDto> =
        getJson("$streamingBaseUrl/streams/v2.json")

    private suspend inline fun <reified T> getJson(url: String): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "CCCPlayer/0.1.1 (Android)")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw ApiException("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) throw ApiException("Leere Antwort")
                json.decodeFromString<T>(body)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(e.message ?: "Ungültige Antwort")
        }
    }
}

private fun String.urlEncoded(): String = URLEncoder.encode(this, "UTF-8")
