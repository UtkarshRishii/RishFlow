package com.ogrishi.hovermusic.supabase

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import timber.log.Timber

sealed interface SupabaseRealtimeEvent {
  data class RoomChatInserted(val message: ListenTogetherChatMessageDto) : SupabaseRealtimeEvent

  data class BroadcastChanged(
    val eventType: String,
    val broadcast: AppBroadcastDto,
  ) : SupabaseRealtimeEvent
}

object SupabaseRealtimeParser {
  private val json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
  }

  fun parseFrame(rawText: String): SupabaseRealtimeEvent? {
    val root = runCatching { json.parseToJsonElement(rawText).jsonObject }.getOrNull() ?: return null
    val event = root["event"]?.jsonPrimitive?.contentOrNull ?: return null
    if (event != "postgres_changes") return null

    val payload = root["payload"] as? JsonObject ?: return null
    val dataObj = (payload["data"] as? JsonObject) ?: payload
    val table = dataObj["table"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val eventType =
      (dataObj["type"] ?: dataObj["eventType"])?.jsonPrimitive?.contentOrNull?.uppercase().orEmpty()
    val recordElement =
      when (eventType) {
        "DELETE" -> dataObj["old_record"] ?: dataObj["record"]
        else -> dataObj["record"] ?: dataObj["old_record"]
      } ?: return null

    if (recordElement !is JsonObject) return null

    return when (table) {
      "listen_together_messages" -> {
        val dto =
          runCatching {
            json.decodeFromJsonElement(ListenTogetherChatMessageDto.serializer(), recordElement)
          }.getOrNull() ?: return null
        if (dto.roomCode.isBlank() || dto.message.isBlank()) return null
        SupabaseRealtimeEvent.RoomChatInserted(dto)
      }
      "app_broadcasts" -> {
        val dto =
          runCatching {
            json.decodeFromJsonElement(AppBroadcastDto.serializer(), recordElement)
          }.getOrNull() ?: return null
        if (dto.id.isBlank()) return null
        SupabaseRealtimeEvent.BroadcastChanged(eventType = eventType.ifBlank { "UPDATE" }, broadcast = dto)
      }
      else -> null
    }
  }

  fun buildJoinFrame(
    topic: String,
    table: String,
    eventFilter: String = "*",
    rowFilter: String? = null,
    anonKey: String,
    ref: String,
  ): String {
    val pgChange = buildJsonObject {
      put("event", JsonPrimitive(eventFilter))
      put("schema", JsonPrimitive("public"))
      put("table", JsonPrimitive(table))
      if (!rowFilter.isNullOrBlank()) {
        put("filter", JsonPrimitive(rowFilter))
      }
    }
    val payload = buildJsonObject {
      put(
        "config",
        buildJsonObject {
          put(
            "broadcast",
            buildJsonObject {
              put("ack", JsonPrimitive(false))
              put("self", JsonPrimitive(false))
            },
          )
          put("presence", buildJsonObject { put("key", JsonPrimitive("")) })
          put("postgres_changes", JsonArray(listOf(pgChange)))
        },
      )
      put("access_token", JsonPrimitive(anonKey))
    }
    val frame = buildJsonObject {
      put("topic", JsonPrimitive(topic))
      put("event", JsonPrimitive("phx_join"))
      put("payload", payload)
      put("ref", JsonPrimitive(ref))
    }
    return frame.toString()
  }

  fun buildLeaveFrame(topic: String, ref: String): String =
    buildJsonObject {
      put("topic", JsonPrimitive(topic))
      put("event", JsonPrimitive("phx_leave"))
      put("payload", buildJsonObject {})
      put("ref", JsonPrimitive(ref))
    }.toString()

  fun buildHeartbeatFrame(ref: String): String =
    buildJsonObject {
      put("topic", JsonPrimitive("phoenix"))
      put("event", JsonPrimitive("heartbeat"))
      put("payload", buildJsonObject {})
      put("ref", JsonPrimitive(ref))
    }.toString()

  private val JsonPrimitive.contentOrNull: String?
    get() = if (isString) content else content.takeUnless { it == "null" }
}

/**
 * Lightweight Phoenix v1 WebSocket client for Supabase Realtime `postgres_changes`.
 * Shares one socket for active subscriptions (`app_broadcasts` + optional Listen Together room chat).
 */
class SupabaseRealtimeSocket(
  private val okHttpClient: OkHttpClient,
  private val scope: CoroutineScope,
  private val onEvent: (SupabaseRealtimeEvent) -> Unit,
) {
  companion object {
    private const val TAG = "SupabaseRealtimeSocket"
    private const val HEARTBEAT_INTERVAL_MS = 25_000L
    private const val TOPIC_BROADCASTS = "realtime:app_broadcasts"
  }

  private val lock = Any()
  private val refCounter = AtomicInteger(1)

  private var config: SupabaseConfig? = null
  private var webSocket: WebSocket? = null
  private var isConnected = false
  private var isConnecting = false
  private var heartbeatJob: Job? = null
  private var reconnectJob: Job? = null
  private var reconnectAttempt = 0

  private var broadcastsSubscribed = false
  private var activeRoomCode: String? = null
  private var onRoomSubscribedCallback: (() -> Unit)? = null

  fun startBroadcastSubscription(cfg: SupabaseConfig) {
    if (!cfg.isConfigured) return
    synchronized(lock) {
      config = cfg
      broadcastsSubscribed = true
      if (isConnected) {
        sendJoinBroadcastsLocked(cfg)
      } else {
        ensureConnectedLocked(cfg)
      }
    }
  }

  fun subscribeRoomChat(
    cfg: SupabaseConfig,
    roomCode: String,
    onReady: (() -> Unit)? = null,
  ) {
    if (!cfg.isConfigured || roomCode.isBlank()) return
    val normalized = roomCode.trim().uppercase()
    synchronized(lock) {
      val prevRoom = activeRoomCode
      if (prevRoom != null && prevRoom != normalized && isConnected) {
        sendLeaveRoomLocked(prevRoom)
      }
      config = cfg
      activeRoomCode = normalized
      onRoomSubscribedCallback = onReady
      if (isConnected) {
        sendJoinRoomLocked(cfg, normalized)
        onReady?.invoke()
      } else {
        ensureConnectedLocked(cfg)
      }
    }
  }

  fun unsubscribeRoomChat() {
    synchronized(lock) {
      val prev = activeRoomCode
      activeRoomCode = null
      onRoomSubscribedCallback = null
      if (prev != null && isConnected) {
        sendLeaveRoomLocked(prev)
      }
    }
  }

  fun close() {
    synchronized(lock) {
      broadcastsSubscribed = false
      activeRoomCode = null
      onRoomSubscribedCallback = null
      heartbeatJob?.cancel()
      heartbeatJob = null
      reconnectJob?.cancel()
      reconnectJob = null
      isConnected = false
      isConnecting = false
      runCatching { webSocket?.close(1000, "Client shutdown") }
      webSocket = null
    }
  }

  private fun ensureConnectedLocked(cfg: SupabaseConfig) {
    if (isConnected || isConnecting) return
    if (!broadcastsSubscribed && activeRoomCode == null) return

    isConnecting = true
    reconnectJob?.cancel()
    val request = Request.Builder().url(cfg.realtimeWebSocketUrl()).build()

    webSocket =
      okHttpClient.newWebSocket(
        request,
        object : WebSocketListener() {
          override fun onOpen(ws: WebSocket, response: Response) {
            synchronized(lock) {
              if (ws !== webSocket) return
              isConnected = true
              isConnecting = false
              reconnectAttempt = 0
              Timber.tag(TAG).d("Supabase Realtime connected")
              if (broadcastsSubscribed) {
                sendJoinBroadcastsLocked(cfg)
              }
              activeRoomCode?.let { code ->
                sendJoinRoomLocked(cfg, code)
                onRoomSubscribedCallback?.invoke()
              }
              startHeartbeatLocked(ws)
            }
          }

          override fun onMessage(ws: WebSocket, text: String) {
            val parsed = SupabaseRealtimeParser.parseFrame(text)
            if (parsed != null) {
              onEvent(parsed)
            }
          }

          override fun onClosed(ws: WebSocket, code: Int, reason: String) {
            handleDisconnect(ws, "closed $code: $reason")
          }

          override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
            handleDisconnect(ws, t.message ?: "failure")
          }
        },
      )
  }

  private fun handleDisconnect(ws: WebSocket, reason: String) {
    synchronized(lock) {
      if (ws !== webSocket) return
      Timber.tag(TAG).d("Supabase Realtime disconnected ($reason)")
      isConnected = false
      isConnecting = false
      heartbeatJob?.cancel()
      heartbeatJob = null
      webSocket = null

      val cfg = config ?: return
      if (!broadcastsSubscribed && activeRoomCode == null) return
      scheduleReconnectLocked(cfg)
    }
  }

  private fun scheduleReconnectLocked(cfg: SupabaseConfig) {
    if (reconnectJob?.isActive == true) return
    val attempt = (++reconnectAttempt).coerceAtMost(6)
    val delayMs = (1_500L shl (attempt - 1)).coerceAtMost(30_000L)
    reconnectJob =
      scope.launch {
        delay(delayMs)
        if (!isActive) return@launch
        synchronized(lock) { ensureConnectedLocked(cfg) }
      }
  }

  private fun startHeartbeatLocked(ws: WebSocket) {
    heartbeatJob?.cancel()
    heartbeatJob =
      scope.launch {
        while (isActive) {
          delay(HEARTBEAT_INTERVAL_MS)
          val frame = SupabaseRealtimeParser.buildHeartbeatFrame(refCounter.getAndIncrement().toString())
          val sent = runCatching { ws.send(frame) }.getOrDefault(false)
          if (!sent) break
        }
      }
  }

  private fun sendJoinBroadcastsLocked(cfg: SupabaseConfig) {
    val frame =
      SupabaseRealtimeParser.buildJoinFrame(
        topic = TOPIC_BROADCASTS,
        table = "app_broadcasts",
        eventFilter = "*",
        anonKey = cfg.anonKey,
        ref = refCounter.getAndIncrement().toString(),
      )
    webSocket?.send(frame)
  }

  private fun sendJoinRoomLocked(cfg: SupabaseConfig, roomCode: String) {
    val frame =
      SupabaseRealtimeParser.buildJoinFrame(
        topic = "realtime:listen_together_$roomCode",
        table = "listen_together_messages",
        eventFilter = "INSERT",
        rowFilter = "room_code=eq.$roomCode",
        anonKey = cfg.anonKey,
        ref = refCounter.getAndIncrement().toString(),
      )
    webSocket?.send(frame)
  }

  private fun sendLeaveRoomLocked(roomCode: String) {
    val frame =
      SupabaseRealtimeParser.buildLeaveFrame(
        topic = "realtime:listen_together_$roomCode",
        ref = refCounter.getAndIncrement().toString(),
      )
    webSocket?.send(frame)
  }
}
