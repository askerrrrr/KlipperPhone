package com.ackep.klipperphone.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class MoonrakerClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val listener: Listener,
) {
    interface Listener {
        fun onOpen()
        fun onClosed(code: Int, reason: String)
        fun onFailure(error: String)
        fun onResult(id: Int, result: JsonElement)
        fun onNotification(method: String, params: JsonArray)
        fun onRpcError(id: Int, message: String)
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val idCounter = AtomicInteger(1)
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()
    private var socket: WebSocket? = null
    @Volatile
    var isOpen: Boolean = false
        private set

    private val wsUrl: String
        get() {
            val ws = baseUrl.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
            return "${ws.trimEnd('/')}/websocket"
        }

    fun connect() {
        val request = Request.Builder()
            .url(wsUrl)
            .apply { if (apiKey.isNotBlank()) addHeader("X-Api-Key", apiKey) }
            .build()
        socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                isOpen = true
                listener.onOpen()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = json.parseToJsonElement(text) as? JsonObject ?: return
                    val id = (root["id"] as? JsonPrimitive)?.content?.toIntOrNull()
                    val method = root.strOrNull("method")
                    when {
                        method != null -> {
                            val params = root["params"].asArr() ?: JsonArray(emptyList())
                            listener.onNotification(method, params)
                        }
                        id != null && root.containsKey("result") -> {
                            listener.onResult(id, root["result"] ?: JsonNull)
                        }
                        id != null && root.containsKey("error") -> {
                            val err = root["error"] as? JsonObject
                            val msg = err?.obj("error")?.str("message")
                                ?: err?.strOrNull("message")
                                ?: "Unknown Moonraker error"
                            listener.onRpcError(id, msg)
                        }
                    }
                } catch (_: Exception) {
                    // Ignore malformed frames
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                isOpen = false
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                isOpen = false
                listener.onClosed(code, reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isOpen = false
                listener.onFailure(t.message ?: "Websocket failure")
            }
        })
    }

    fun join(timeoutMs: Long = 5000) {
        // Best effort wait for the websocket handshake.
        val start = System.currentTimeMillis()
        while (!isOpen && System.currentTimeMillis() - start < timeoutMs) {
            Thread.sleep(50)
        }
    }

    fun call(method: String, params: JsonObject? = null): Int {
        val id = idCounter.getAndIncrement()
        val payload = buildJsonObject {
            put("jsonrpc", "2.0")
            put("method", method)
            if (params != null) put("params", params) else put("params", JsonObject(emptyMap()))
            put("id", id)
        }
        socket?.send(payload.toString())
        return id
    }

    fun httpGet(path: String, callback: (Result<String>) -> Unit) {
        val url = baseUrl.trimEnd('/') + path
        val request = Request.Builder()
            .url(url)
            .apply { if (apiKey.isNotBlank()) addHeader("X-Api-Key", apiKey) }
            .build()
        http.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                callback(Result.failure(e))
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val body = it.body.string()
                    if (it.isSuccessful) callback(Result.success(body))
                    else callback(Result.failure(IOException("HTTP ${it.code}")))
                }
            }
        })
    }

    fun close() {
        isOpen = false
        socket?.close(1000, "bye")
        socket = null
    }
}
