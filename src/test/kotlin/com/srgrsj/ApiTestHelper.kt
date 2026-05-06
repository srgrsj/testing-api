package com.srgrsj

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.http.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

object ApiTestHelper {
    
    val DEFAULT_API_BASE_URL: String = System.getenv("API_BASE_URL") ?: "http://localhost:8080"
    
    fun createHttpClient(): HttpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = false
                ignoreUnknownKeys = true
            })
        }
    }

    val jsonParser: Json = Json { ignoreUnknownKeys = true }

    class SyncHttpResponse(private val raw: io.ktor.client.statement.HttpResponse, val bodyText: String) {
        val status: HttpStatusCode = raw.status

        inline fun <reified T> body(): T = jsonParser.decodeFromString(bodyText)
    }

    class SyncHttpClient(private val client: HttpClient) {
        fun get(url: String, block: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {}): SyncHttpResponse {
            val raw = kotlinx.coroutines.runBlocking { client.get(url, block) }
            val text = kotlinx.coroutines.runBlocking { raw.bodyAsText() }
            return SyncHttpResponse(raw, text)
        }

        fun post(url: String, block: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {}): SyncHttpResponse {
            val raw = kotlinx.coroutines.runBlocking { client.post(url, block) }
            val text = kotlinx.coroutines.runBlocking { raw.bodyAsText() }
            return SyncHttpResponse(raw, text)
        }

        fun put(url: String, block: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {}): SyncHttpResponse {
            val raw = kotlinx.coroutines.runBlocking { client.put(url, block) }
            val text = kotlinx.coroutines.runBlocking { raw.bodyAsText() }
            return SyncHttpResponse(raw, text)
        }

        fun delete(url: String, block: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {}): SyncHttpResponse {
            val raw = kotlinx.coroutines.runBlocking { client.delete(url, block) }
            val text = kotlinx.coroutines.runBlocking { raw.bodyAsText() }
            return SyncHttpResponse(raw, text)
        }

        fun close() = client.close()
    }

    fun createSyncClient(): SyncHttpClient = SyncHttpClient(createHttpClient())
}
