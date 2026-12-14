package com.ogrishi.hovermusic.supabase

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SupabaseRealtimeAndModelsTest {

  @Test
  fun config_formatsUrlsCorrectly() {
    val cfg =
      SupabaseConfig(
        baseUrl = "https://sdawgpshvjneofodcwxn.supabase.co/",
        anonKey = "eyJ_test_key",
      )
    assertTrue(cfg.isConfigured)
    assertEquals(
      "https://sdawgpshvjneofodcwxn.supabase.co/rest/v1/listen_together_messages",
      cfg.restUrl("listen_together_messages"),
    )
    assertEquals(
      "https://sdawgpshvjneofodcwxn.supabase.co/rest/v1/rpc/record_app_download",
      cfg.rpcUrl("record_app_download"),
    )
    assertEquals(
      "https://sdawgpshvjneofodcwxn.supabase.co/storage/v1/object/avatars/user_1.jpg",
      cfg.storageUploadUrl("avatars", "user_1.jpg"),
    )
    assertEquals(
      "https://sdawgpshvjneofodcwxn.supabase.co/storage/v1/object/public/avatars/user_1.jpg",
      cfg.storagePublicUrl("avatars", "user_1.jpg"),
    )
    assertEquals(
      "wss://sdawgpshvjneofodcwxn.supabase.co/realtime/v1/websocket?apikey=eyJ_test_key&vsn=1.0.0",
      cfg.realtimeWebSocketUrl(),
    )
  }

  @Test
  fun config_missingKeyIsNotConfigured() {
    val cfg = SupabaseConfig(baseUrl = "https://sdawgpshvjneofodcwxn.supabase.co", anonKey = "  ")
    assertFalse(cfg.isConfigured)
  }

  @Test
  fun parser_decodesRoomChatPostgresInsertFrame() {
    val frame =
      """
      {
        "event": "postgres_changes",
        "topic": "realtime:listen_together_ROOM99",
        "payload": {
          "data": {
            "table": "listen_together_messages",
            "type": "INSERT",
            "record": {
              "id": "b7c82a10-1234-4abc-9def-010203040506",
              "client_msg_id": "client-42",
              "room_code": "ROOM99",
              "user_id": "user_og",
              "username": "realrishi",
              "avatar_url": "https://example.com/a.jpg",
              "message": "Drop the beat!",
              "reply_to_username": "alex",
              "reply_to_message": "Ready?",
              "created_at": "2026-12-15T10:15:30Z"
            }
          }
        },
        "ref": null
      }
      """.trimIndent()

    val parsed = SupabaseRealtimeParser.parseFrame(frame)
    assertTrue(parsed is SupabaseRealtimeEvent.RoomChatInserted)
    val msg = (parsed as SupabaseRealtimeEvent.RoomChatInserted).message
    assertEquals("ROOM99", msg.roomCode)
    assertEquals("user_og", msg.userId)
    assertEquals("realrishi", msg.username)
    assertEquals("Drop the beat!", msg.message)
    assertEquals("alex", msg.replyToUsername)
    assertEquals("Ready?", msg.replyToMessage)
    assertEquals("client-42", msg.clientMsgId)
  }

  @Test
  fun parser_decodesBroadcastUpdateAndDeleteFrames() {
    val insertFrame =
      """
      {
        "event": "postgres_changes",
        "topic": "realtime:app_broadcasts",
        "payload": {
          "data": {
            "table": "app_broadcasts",
            "type": "INSERT",
            "record": {
              "id": "bc-100",
              "title": "Hover Music Live Drop",
              "message": "New lossless spatial presets unlocked.",
              "kind": "feature",
              "action_label": "Open",
              "action_url": "https://github.com/utkarshrishii",
              "is_active": true,
              "min_version_code": 150,
              "created_by": "OG RISHI"
            }
          }
        }
      }
      """.trimIndent()

    val parsed = SupabaseRealtimeParser.parseFrame(insertFrame)
    assertTrue(parsed is SupabaseRealtimeEvent.BroadcastChanged)
    val ev = parsed as SupabaseRealtimeEvent.BroadcastChanged
    assertEquals("INSERT", ev.eventType)
    assertEquals("bc-100", ev.broadcast.id)
    assertEquals("Hover Music Live Drop", ev.broadcast.title)
    assertTrue(ev.broadcast.isActive)
  }

  @Test
  fun broadcastSelection_filtersDismissedExpiredAndOutOfRangeVersions() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = SupabaseRepository(context)
    val nowMs = 1_800_000_000_000L

    val list =
      listOf(
        AppBroadcastDto(id = "dismissed", title = "Old", message = "Hidden", isActive = true),
        AppBroadcastDto(
          id = "expired",
          title = "Expired",
          message = "Gone",
          isActive = true,
          expiresAt = "2020-01-01T00:00:00Z",
        ),
        AppBroadcastDto(
          id = "future_ver",
          title = "Future",
          message = "Needs newer APK",
          isActive = true,
          minVersionCode = 999,
        ),
        AppBroadcastDto(
          id = "winner",
          title = "Welcome",
          message = "Live broadcast!",
          isActive = true,
          minVersionCode = 100,
          maxVersionCode = 500,
        ),
      )

    val selected =
      repo.selectEligibleBroadcast(
        candidates = list,
        dismissedIds = setOf("dismissed"),
        versionCode = 172,
        nowMs = nowMs,
      )
    assertNotNull(selected)
    assertEquals("winner", selected?.id)

    val none =
      repo.selectEligibleBroadcast(
        candidates = listOf(AppBroadcastDto(id = "inactive", title = "X", message = "Y", isActive = false)),
        dismissedIds = emptySet(),
        versionCode = 172,
        nowMs = nowMs,
      )
    assertNull(none)
  }
}
