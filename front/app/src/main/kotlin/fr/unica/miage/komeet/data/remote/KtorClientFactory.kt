package fr.unica.miage.komeet.data.remote

import fr.unica.miage.komeet.BuildConfig
import fr.unica.miage.komeet.data.local.SessionDataStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.util.AttributeKey
import kotlinx.serialization.json.Json

private val RequiresSession = AttributeKey<Unit>("MeetMeRequiresSession")
private val SentToken = AttributeKey<String>("MeetMeSentToken")

internal fun HttpRequestBuilder.authenticated() {
    attributes.put(RequiresSession, Unit)
}

fun createKtorClient(sessionDataStore: SessionDataStore): HttpClient {
    val sessionPlugin = createClientPlugin("MeetMeSession") {
        onRequest { request, _ ->
            if (request.attributes.contains(RequiresSession)) {
                sessionDataStore.getAccessToken()?.let { token ->
                    request.attributes.put(SentToken, token)
                    request.bearerAuth(token)
                }
            }
        }
        onResponse { response ->
            if (response.status == HttpStatusCode.Unauthorized) {
                response.request.attributes.getOrNull(SentToken)?.let { token ->
                    sessionDataStore.expireIfCurrent(token)
                }
            }
        }
    }

    return HttpClient(OkHttp) {
        followRedirects = false
        defaultRequest {
            url("${BuildConfig.API_BASE_URL}/api/v1/")
            contentType(ContentType.Application.Json)
        }
        install(sessionPlugin)
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 75_000
            socketTimeoutMillis = 75_000
        }
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
            })
        }
    }
}
