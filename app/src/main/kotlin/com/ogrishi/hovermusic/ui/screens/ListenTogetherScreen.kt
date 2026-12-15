package com.ogrishi.hovermusic.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.ogrishi.hovermusic.LocalListenTogetherManager
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.LocalPlayerConnection
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.ui.component.HoverLiquidProgressRing
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.constants.AppBarHeight
import com.ogrishi.hovermusic.constants.ListenTogetherAutoApprovalKey
import com.ogrishi.hovermusic.constants.ListenTogetherInTopBarKey
import com.ogrishi.hovermusic.constants.ListenTogetherUsernameKey
import com.ogrishi.hovermusic.listentogether.ChatMessagePayload
import com.ogrishi.hovermusic.listentogether.ConnectionState
import com.ogrishi.hovermusic.listentogether.JoinRequestPayload
import com.ogrishi.hovermusic.listentogether.ListenTogetherEvent
import com.ogrishi.hovermusic.listentogether.SuggestionReceivedPayload
import com.ogrishi.hovermusic.listentogether.TrackInfo
import com.ogrishi.hovermusic.listentogether.UserInfo
import com.ogrishi.hovermusic.ui.component.DefaultDialog
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.Material3SettingsGroup
import com.ogrishi.hovermusic.ui.component.Material3SettingsItem
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.utils.backToMain
import com.ogrishi.hovermusic.utils.rememberPreference
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ListenTogetherScreen(navController: NavController, showTopBar: Boolean = false) {
  val context = LocalContext.current
  val listenTogetherManager = LocalListenTogetherManager.current
  val windowInsets = LocalPlayerAwareWindowInsets.current

  if (listenTogetherManager == null) {
    NotConfiguredContent()
    return
  }

  val connectionState by listenTogetherManager.connectionState.collectAsState()
  val roomState by listenTogetherManager.roomState.collectAsState()
  val userId by listenTogetherManager.userId.collectAsState()
  val pendingJoinRequests by listenTogetherManager.pendingJoinRequests.collectAsState()
  val pendingSuggestions by listenTogetherManager.pendingSuggestions.collectAsState()
  val chatMessages by listenTogetherManager.chatMessages.collectAsState()
  val coupleState by listenTogetherManager.coupleState.collectAsState()
  val roomVolume by listenTogetherManager.roomVolume.collectAsState()
  val rttMs by listenTogetherManager.rtt.collectAsState()
  val playerConnection = LocalPlayerConnection.current
  val localIsPlaying by
    playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) }

  val (listenTogetherInTopBar) = rememberPreference(ListenTogetherInTopBarKey, defaultValue = true)
  val shouldShowTopBar = showTopBar || listenTogetherInTopBar

  var savedUsername by rememberPreference(ListenTogetherUsernameKey, "")
  var roomCodeInput by rememberSaveable { mutableStateOf("") }
  var usernameInput by rememberSaveable { mutableStateOf(savedUsername) }

  var isCreatingRoom by rememberSaveable { mutableStateOf(false) }
  var isJoiningRoom by rememberSaveable { mutableStateOf(false) }
  var joinErrorMessage by rememberSaveable { mutableStateOf<String?>(null) }

  var selectedUserForMenu by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedUsername by rememberSaveable { mutableStateOf<String?>(null) }

  val waitingForApprovalText = stringResource(R.string.waiting_for_approval)
  val invalidRoomCodeText = stringResource(R.string.invalid_room_code)
  val joinRequestDeniedText = stringResource(R.string.join_request_denied)

  LaunchedEffect(savedUsername) {
    if (usernameInput.isBlank() && savedUsername.isNotBlank()) {
      usernameInput = savedUsername
    }
  }

  LaunchedEffect(listenTogetherManager) {
    if (
      connectionState == ConnectionState.DISCONNECTED || connectionState == ConnectionState.ERROR
    ) {
      listenTogetherManager.connect()
    }
    listenTogetherManager.events.collect { event ->
      when (event) {
        is ListenTogetherEvent.JoinRejected -> {
          val reason = event.reason
          joinErrorMessage =
            when {
              reason.isNullOrBlank() -> joinRequestDeniedText
              reason.contains("invalid", ignoreCase = true) -> invalidRoomCodeText
              else -> "$joinRequestDeniedText: $reason"
            }
          isJoiningRoom = false
          isCreatingRoom = false
        }
        is ListenTogetherEvent.JoinApproved -> {
          isJoiningRoom = false
          joinErrorMessage = null
        }
        is ListenTogetherEvent.RoomCreated -> {
          isCreatingRoom = false
          val clipboard =
            context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
          val clip = android.content.ClipData.newPlainText("ListenTogetherRoom", event.roomCode)
          clipboard.setPrimaryClip(clip)
        }
        else -> {}
      }
    }
  }

  val isInRoom = listenTogetherManager.isInRoom
  val isHost = roomState?.hostId == userId

  if (selectedUserForMenu != null && selectedUsername != null) {
    UserActionDialog(
      username = selectedUsername ?: "",
      onKick = {
        selectedUserForMenu?.let { listenTogetherManager.kickUser(it, "Removed by host") }
        selectedUserForMenu = null
        selectedUsername = null
      },
      onPermanentKick = {
        selectedUserForMenu?.let { userId ->
          selectedUsername?.let { username ->
            listenTogetherManager.blockUser(username)
            listenTogetherManager.kickUser(userId, R.string.user_blocked_by_host.toString())
          }
        }
        selectedUserForMenu = null
        selectedUsername = null
      },
      onTransferOwnership = {
        selectedUserForMenu?.let { listenTogetherManager.transferHost(it) }
        selectedUserForMenu = null
        selectedUsername = null
      },
      onDismiss = {
        selectedUserForMenu = null
        selectedUsername = null
      },
    )
  }

  val lazyListState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()
  val bringIntoViewRequester = remember { BringIntoViewRequester() }

  val backStackEntry by navController.currentBackStackEntryAsState()
  val scrollToTop =
    backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()

  LaunchedEffect(scrollToTop?.value) {
    if (scrollToTop?.value == true) {
      lazyListState.animateScrollToItem(0)
      backStackEntry?.savedStateHandle?.set("scrollToTop", false)
    }
  }

  LazyColumn(
    state = lazyListState,
    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding(),
    contentPadding =
      PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = windowInsets.asPaddingValues().calculateTopPadding() + 16.dp,
        bottom = windowInsets.asPaddingValues().calculateBottomPadding() + 56.dp + AppBarHeight,
      ),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    if (connectionState == ConnectionState.CONNECTED && !isInRoom) {
      item {
        Text(
          text = stringResource(R.string.listen_together_background_disconnect_note),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }

    if (isInRoom) {

      roomState?.let { room ->
        val connectedUsers = room.users.filter { it.isConnected }
        item {
          RoomStatusCard(
            roomCode = room.roomCode,
            isHost = isHost,
            allowParticipantControl = room.allowParticipantControl,
            onAllowParticipantControlChange = { enabled ->
              listenTogetherManager.updateRoomSettings(enabled)
            },
            listenerCount = connectedUsers.size,
            context = context,
            navController = navController,
          )
        }

        item {
          CurrentTrackSyncCard(
            currentTrack = room.currentTrack,
            isPlaying = if (isHost) localIsPlaying else room.isPlaying,
            isHost = isHost,
            canControl = isHost || room.allowParticipantControl,
            listenerCount = connectedUsers.size,
            rttMs = rttMs,
            roomVolume = roomVolume,
            onPlayPause = { playerConnection?.togglePlayPause() },
            onSkipPrevious = { playerConnection?.seekToPrevious() },
            onSkipNext = { playerConnection?.seekToNext() },
            onVolumeChange = { listenTogetherManager.setRoomVolume(it) },
            onResync = {
              listenTogetherManager.requestSync()
              Toast.makeText(context, "Syncing with host playback...", Toast.LENGTH_SHORT).show()
            },
            onSendReaction = { emoji ->
              listenTogetherManager.sendChatMessage(emoji)
            },
            onOpenChat = { navController.navigate("listen_together/chat") },
          )
        }

        item {
          HoverDuoSanctuaryCard(
            coupleState = coupleState,
            listenerCount = connectedUsers.size,
            currentTrackTitle = room.currentTrack?.title,
            onToggleCoupleMode = { listenTogetherManager.toggleCoupleMode(it) },
            onSendHeartbeat = { listenTogetherManager.sendCoupleHeartbeat() },
            onSelectMood = { listenTogetherManager.sendCoupleMood(it) },
            onSendDedication = { listenTogetherManager.sendCoupleDedication(it) },
          )
        }

        item {
          LiveRoomChatSection(
            messages = chatMessages,
            currentUserId = userId ?: "",
            onSendMessage = { msg -> listenTogetherManager.sendChatMessage(msg) },
            onOpenFullChat = { navController.navigate("listen_together/chat") },
          )
        }

        val currentUserIdValue = userId ?: ""
        item {
          ConnectedUsersSection(
            users = connectedUsers,
            isHost = isHost,
            currentUserId = currentUserIdValue,
            onUserClick = { clickedUserId, username ->
              if (isHost && clickedUserId != currentUserIdValue) {
                selectedUserForMenu = clickedUserId
                selectedUsername = username
              }
            },
          )
        }

        if (isHost && pendingJoinRequests.isNotEmpty()) {
          item {
            PendingJoinRequestsSection(
              requests = pendingJoinRequests,
              onApprove = { listenTogetherManager.approveJoin(it) },
              onReject = { listenTogetherManager.rejectJoin(it, "Rejected by host") },
            )
          }
        }

        if (isHost && pendingSuggestions.isNotEmpty()) {
          item {
            PendingSuggestionsSection(
              suggestions = pendingSuggestions,
              onApprove = { listenTogetherManager.approveSuggestion(it) },
              onReject = { listenTogetherManager.rejectSuggestion(it, "Rejected by host") },
            )
          }
        }

        item {
          Button(
            onClick = { listenTogetherManager.leaveRoom() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.logout),
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.leave_room), fontWeight = FontWeight.SemiBold)
          }
        }
      }
    } else {

      item {
        JoinCreateRoomSection(
          usernameInput = usernameInput,
          onUsernameChange = { usernameInput = it },
          roomCodeInput = roomCodeInput,
          onRoomCodeChange = { roomCodeInput = it },
          savedUsername = savedUsername,
          isJoiningRoom = isJoiningRoom,
          isCreatingRoom = isCreatingRoom,
          joinErrorMessage = joinErrorMessage,
          waitingForApprovalText = waitingForApprovalText,
          bringIntoViewRequester = bringIntoViewRequester,
          onCreateRoom = {
            val username = usernameInput.takeIf { it.isNotBlank() } ?: savedUsername
            val finalUsername = username.trim()
            if (finalUsername.isNotBlank()) {
              savedUsername = finalUsername
              Toast.makeText(context, R.string.creating_room, Toast.LENGTH_SHORT).show()
              isCreatingRoom = true
              isJoiningRoom = false
              joinErrorMessage = null

              listenTogetherManager.connect()
              listenTogetherManager.createRoom(finalUsername)

              // Simulate a second click in the background to handle dropped first messages
              coroutineScope.launch {
                kotlinx.coroutines.delay(600)
                if (isCreatingRoom) {
                  listenTogetherManager.connect()
                  listenTogetherManager.createRoom(finalUsername)
                }
              }
            } else {
              Toast.makeText(context, R.string.error_username_empty, Toast.LENGTH_SHORT).show()
            }
          },
          onJoinRoom = { explicitCode ->
            val username = usernameInput.takeIf { it.isNotBlank() } ?: savedUsername
            val finalUsername = username.trim()
            val finalRoomCode = (explicitCode ?: roomCodeInput).trim().uppercase()

            if (finalUsername.isNotBlank() && finalRoomCode.length in 6..12) {
              savedUsername = finalUsername
              Toast.makeText(
                  context,
                  context.getString(R.string.joining_room, finalRoomCode),
                  Toast.LENGTH_SHORT,
                )
                .show()
              isJoiningRoom = true
              isCreatingRoom = false
              joinErrorMessage = null

              listenTogetherManager.connect()
              listenTogetherManager.joinRoom(finalRoomCode, finalUsername)

              // Simulate a second click in the background to handle dropped first messages
              coroutineScope.launch {
                kotlinx.coroutines.delay(600)
                if (isJoiningRoom) {
                  listenTogetherManager.connect()
                  listenTogetherManager.joinRoom(finalRoomCode, finalUsername)
                }
              }
            } else {
              Toast.makeText(context, R.string.error_username_empty, Toast.LENGTH_SHORT).show()
            }
          },
          onFieldFocused = { coroutineScope.launch { bringIntoViewRequester.bringIntoView() } },
        )
      }
    }

    if (isInRoom && isHost) {
      item {
        ParticipantControlCard(
          allowParticipantControl = roomState?.allowParticipantControl == true,
          onAllowParticipantControlChange = { enabled ->
            listenTogetherManager.updateRoomSettings(enabled)
          },
        )
      }
    }

    item {
      SettingsLinkCard(
        onClick = { navController.navigate("settings/integrations/listen_together") },
      )
    }

    if (!isInRoom) {
      item {
        Card(
          modifier =
            Modifier.fillMaxWidth().hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true),
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
          ) {
            Text(
              text = "How it Works",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )

            InstructionStep(
              title = "1. Create a Room",
              description = "Start a session and share the unique room code with your friends.",
            )

            InstructionStep(
              title = "2. Join a Friend",
              description = "Enter their room code to join their session instantly.",
            )

            InstructionStep(
              title = "3. Sync Playback",
              description = "The host controls the music. Everyone listens in perfect sync!",
            )
          }
        }
      }
    }
  }

  if (shouldShowTopBar) {
    TopAppBar(
      title = { Text(stringResource(R.string.listen_together)) },
      navigationIcon = {
        IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
          Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
        }
      },
      actions = {
        if (
          connectionState == ConnectionState.DISCONNECTED ||
            connectionState == ConnectionState.ERROR
        ) {
          TextButton(onClick = { listenTogetherManager.connect() }) {
            Text(stringResource(R.string.connect))
          }
        } else if (connectionState == ConnectionState.CONNECTED) {
          TextButton(onClick = { listenTogetherManager.disconnect() }) {
            Text(stringResource(R.string.disconnect))
          }
        } else {
          Box(modifier = Modifier.padding(end = 16.dp)) {
            HoverLiquidProgressRing(size = 22.dp, strokeWidth = 2.5.dp)
          }
        }
      },
    )
  }
}

@Composable
private fun InstructionStep(title: String, description: String) {
  Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      lineHeight = 20.sp,
    )
  }
}

@Composable
private fun NotConfiguredContent() {
  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
      Icon(
        painter = painterResource(R.drawable.group),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(64.dp),
      )
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.listen_together),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.listen_together_not_configured),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ConnectionStatusCard(
  connectionState: ConnectionState,
  onConnect: () -> Unit,
  onDisconnect: () -> Unit,
  onReconnect: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true)
        .animateContentSize(
          animationSpec =
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        ),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier =
            Modifier.size(10.dp)
              .clip(CircleShape)
              .background(
                color =
                  when (connectionState) {
                    ConnectionState.CONNECTED -> MaterialTheme.colorScheme.onSurface
                    ConnectionState.CONNECTING,
                    ConnectionState.RECONNECTING -> MaterialTheme.colorScheme.tertiary
                    ConnectionState.ERROR -> MaterialTheme.colorScheme.error
                    ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.outline
                  },
              ),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text =
            when (connectionState) {
              ConnectionState.CONNECTED -> stringResource(R.string.listen_together_connected)
              ConnectionState.CONNECTING -> stringResource(R.string.listen_together_connecting)
              ConnectionState.RECONNECTING -> stringResource(R.string.listen_together_reconnecting)
              ConnectionState.ERROR -> stringResource(R.string.listen_together_error)
              ConnectionState.DISCONNECTED -> stringResource(R.string.listen_together_disconnected)
            },
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color =
            when (connectionState) {
              ConnectionState.CONNECTED -> MaterialTheme.colorScheme.onSurface
              ConnectionState.CONNECTING,
              ConnectionState.RECONNECTING -> MaterialTheme.colorScheme.tertiary
              ConnectionState.ERROR -> MaterialTheme.colorScheme.error
              ConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
      }

      if (
        connectionState == ConnectionState.CONNECTING ||
          connectionState == ConnectionState.RECONNECTING
      ) {
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        if (
          connectionState == ConnectionState.DISCONNECTED ||
            connectionState == ConnectionState.ERROR
        ) {
          Button(
            onClick = onConnect,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface),
          ) {
            Icon(
              painter = painterResource(R.drawable.link),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.connect), fontWeight = FontWeight.SemiBold)
          }
        } else {
          Button(
            onClick = onDisconnect,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface),
          ) {
            Text(stringResource(R.string.disconnect), fontWeight = FontWeight.SemiBold)
          }
          FilledTonalButton(
            onClick = onReconnect,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
          ) {
            Text("Reconnect", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun RoomStatusCard(
  roomCode: String,
  isHost: Boolean,
  allowParticipantControl: Boolean,
  onAllowParticipantControlChange: (Boolean) -> Unit,
  listenerCount: Int,
  context: Context,
  navController: NavController,
) {
  var autoApproveFriends by
    rememberPreference(ListenTogetherAutoApprovalKey, defaultValue = true)
  var showRoomQrDialog by remember { mutableStateOf(false) }

  if (showRoomQrDialog) {
    HoverRoomQrDialog(
      roomCode = roomCode,
      onDismiss = { showRoomQrDialog = false },
    )
  }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .hoverFrostedGlass(shape = RoundedCornerShape(24.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
      ) {
        Text(
          text = "LIVE ROOM • $listenerCount ${if (listenerCount == 1) "LISTENER" else "LISTENERS"}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = stringResource(R.string.room_code),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = roomCode,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        letterSpacing = 6.sp,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text =
          if (isHost) stringResource(R.string.listen_together_you_are_host)
          else if (allowParticipantControl)
            stringResource(R.string.listen_together_participant_control_enabled)
          else stringResource(R.string.listen_together_you_are_guest),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (isHost) {
        Spacer(modifier = Modifier.height(16.dp))
        val inviteLink =
          remember(roomCode) {
            com.ogrishi.hovermusic.utils.HoverShareLinks.listenTogetherUrl(roomCode)
          }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          modifier = Modifier.fillMaxWidth(),
        ) {
          FilledTonalButton(
            onClick = {
              val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE)
                  as android.content.ClipboardManager
              val clip = android.content.ClipData.newPlainText("Hover Listen Link", inviteLink)
              clipboard.setPrimaryClip(clip)
              Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.link),
              contentDescription = stringResource(R.string.copy_link),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.copy_link))
          }

          FilledTonalButton(
            onClick = {
              val clipboard =
                context.getSystemService(Context.CLIPBOARD_SERVICE)
                  as android.content.ClipboardManager
              val clip = android.content.ClipData.newPlainText("Room Code", roomCode)
              clipboard.setPrimaryClip(clip)
              Toast.makeText(context, R.string.copied_to_clipboard, Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.content_copy),
              contentDescription = stringResource(R.string.copy_code),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.copy_code))
          }

          FilledTonalIconButton(
            onClick = { showRoomQrDialog = true },
            modifier = Modifier.size(40.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = "Show Room QR",
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Instant Group Join",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Auto-approve 2+ friends joining this room",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoApproveFriends,
            onCheckedChange = { autoApproveFriends = it },
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.listen_together_allow_participant_control),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "Let joined listeners queue or control playback",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = allowParticipantControl,
            onCheckedChange = onAllowParticipantControlChange,
          )
        }
      }
    }
  }
}

@Composable
private fun CurrentTrackSyncCard(
  currentTrack: TrackInfo?,
  isPlaying: Boolean,
  isHost: Boolean,
  canControl: Boolean,
  listenerCount: Int,
  rttMs: Long,
  roomVolume: Float,
  onPlayPause: () -> Unit,
  onSkipPrevious: () -> Unit,
  onSkipNext: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onResync: () -> Unit,
  onSendReaction: (String) -> Unit,
  onOpenChat: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .hoverFrostedGlass(shape = RoundedCornerShape(24.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (!currentTrack?.thumbnail.isNullOrBlank()) {
          AsyncImage(
            model = currentTrack?.thumbnail,
            contentDescription = currentTrack?.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)),
          )
        } else {
          Surface(
            modifier = Modifier.size(54.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                painter = painterResource(R.drawable.music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = currentTrack?.title ?: "Waiting for host to play a song",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              if (currentTrack != null) {
                "${currentTrack.artist} • ${if (isPlaying) "Playing together" else "Paused"}"
              } else {
                "Play any track and all $listenerCount listeners sync together"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        ) {
          Text(
            text = if (rttMs > 0) "${rttMs}ms" else "LIVE",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      if (canControl) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalIconButton(onClick = onSkipPrevious, modifier = Modifier.size(42.dp)) {
            Icon(
              painter = painterResource(R.drawable.skip_previous),
              contentDescription = "Previous",
              modifier = Modifier.size(20.dp),
            )
          }
          FilledTonalIconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
              contentDescription = if (isPlaying) "Pause" else "Play",
              modifier = Modifier.size(24.dp),
            )
          }
          FilledTonalIconButton(onClick = onSkipNext, modifier = Modifier.size(42.dp)) {
            Icon(
              painter = painterResource(R.drawable.skip_next),
              contentDescription = "Next",
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.volume_up),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (canControl) "Synced Room Volume" else "Host Volume Sync",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "${(roomVolume * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
        Slider(
          value = roomVolume.coerceIn(0f, 1f),
          onValueChange = { if (canControl) onVolumeChange(it) },
          enabled = canControl,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        listOf("🔥", "❤️", "🎧", "✨").forEach { emoji ->
          Surface(
            onClick = { onSendReaction(emoji) },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
          ) {
            Text(
              text = emoji,
              fontSize = 16.sp,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (!isHost) {
          FilledTonalButton(
            onClick = onResync,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text("Resync", style = MaterialTheme.typography.labelMedium)
          }
        }
        FilledTonalButton(
          onClick = onOpenChat,
          shape = CircleShape,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text("Full Chat", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@Composable
private fun LiveRoomChatSection(
  messages: List<ChatMessagePayload>,
  currentUserId: String,
  onSendMessage: (String) -> Unit,
  onOpenFullChat: () -> Unit,
) {
  var draftMessage by rememberSaveable { mutableStateOf("") }
  val visibleMessages = remember(messages) { messages.takeLast(5) }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .hoverFrostedGlass(shape = RoundedCornerShape(24.dp)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.chat_msg),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Room Chat (${messages.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        TextButton(
          onClick = onOpenFullChat,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        ) {
          Text("Expand", style = MaterialTheme.typography.labelLarge)
        }
      }

      if (visibleMessages.isEmpty()) {
        Text(
          text = "Say hi or drop an emoji reaction — all listeners see it live.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          visibleMessages.forEach { msg ->
            val isMe = msg.userId == currentUserId
            Surface(
              shape = RoundedCornerShape(14.dp),
              color =
                if (isMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = if (isMe) "You:" else "${msg.username}:",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (isMe) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = msg.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = draftMessage,
          onValueChange = { draftMessage = it },
          placeholder = { Text("Message everyone...", maxLines = 1) },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.weight(1f),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions =
            KeyboardActions(
              onSend = {
                if (draftMessage.isNotBlank()) {
                  onSendMessage(draftMessage)
                  draftMessage = ""
                }
              },
            ),
        )
        FilledTonalIconButton(
          onClick = {
            if (draftMessage.isNotBlank()) {
              onSendMessage(draftMessage)
              draftMessage = ""
            }
          },
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.send_chat),
            contentDescription = stringResource(R.string.send),
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ConnectedUsersSection(
  users: List<UserInfo>,
  isHost: Boolean,
  currentUserId: String,
  onUserClick: (String, String) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = "${stringResource(R.string.connected_users)} (${users.size})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        users.forEach { user ->
          UserAvatar(
            user = user,
            isCurrentUser = user.userId == currentUserId,
            isClickable = isHost && user.userId != currentUserId,
            onClick = { onUserClick(user.userId, user.username) },
          )
        }
      }
    }
  }
}

@Composable
private fun UserAvatar(
  user: UserInfo,
  isCurrentUser: Boolean,
  isClickable: Boolean,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.width(72.dp).clickable(enabled = isClickable, onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Surface(
        modifier = Modifier.size(56.dp),
        shape = CircleShape,
        color =
          when {
            user.isHost -> MaterialTheme.colorScheme.onSurface
            isCurrentUser -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceVariant
          },
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Text(
            text = user.username.take(1).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color =
              when {
                user.isHost -> MaterialTheme.colorScheme.surface
                isCurrentUser -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }
      }

      if (user.isHost || isCurrentUser) {
        Surface(
          modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 4.dp).size(20.dp),
          shape = CircleShape,
          color =
            if (user.isHost) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Icon(
              painter = painterResource(if (user.isHost) R.drawable.crown else R.drawable.person),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.surface,
              modifier = Modifier.size(12.dp),
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
      text = user.username,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (isCurrentUser) FontWeight.Bold else FontWeight.Medium,
      color =
        if (user.isHost) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
    )

    if (user.isHost) {
      Text(
        text = stringResource(R.string.host_label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
      )
    } else if (isCurrentUser) {
      Text(
        text = stringResource(R.string.you_label),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PendingJoinRequestsSection(
  requests: List<JoinRequestPayload>,
  onApprove: (String) -> Unit,
  onReject: (String) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = stringResource(R.string.listen_together_join_requests),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      requests.forEach { request ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
              Text(
                text = request.username.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Text(
            text = request.username,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
          )
          MaterialIconButton(onClick = { onApprove(request.userId) }) {
            Icon(
              painter = painterResource(R.drawable.check),
              contentDescription = stringResource(R.string.approve),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(24.dp),
            )
          }
          MaterialIconButton(onClick = { onReject(request.userId) }) {
            Icon(
              painter = painterResource(R.drawable.close),
              contentDescription = stringResource(R.string.reject),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PendingSuggestionsSection(
  suggestions: List<SuggestionReceivedPayload>,
  onApprove: (String) -> Unit,
  onReject: (String) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = stringResource(R.string.pending_suggestions),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))

      suggestions.forEach { suggestion ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.queue_music),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = suggestion.trackInfo.title,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = suggestion.fromUsername,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          MaterialIconButton(onClick = { onApprove(suggestion.suggestionId) }) {
            Icon(
              painter = painterResource(R.drawable.check),
              contentDescription = stringResource(R.string.approve),
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(24.dp),
            )
          }
          MaterialIconButton(onClick = { onReject(suggestion.suggestionId) }) {
            Icon(
              painter = painterResource(R.drawable.close),
              contentDescription = stringResource(R.string.reject),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun JoinCreateRoomSection(
  usernameInput: String,
  onUsernameChange: (String) -> Unit,
  roomCodeInput: String,
  onRoomCodeChange: (String) -> Unit,
  savedUsername: String,
  isJoiningRoom: Boolean,
  isCreatingRoom: Boolean,
  joinErrorMessage: String?,
  waitingForApprovalText: String,
  bringIntoViewRequester: BringIntoViewRequester,
  onCreateRoom: () -> Unit,
  onJoinRoom: (String?) -> Unit,
  onFieldFocused: () -> Unit = {},
) {
  var selectedTab by rememberSaveable { mutableStateOf(0) }
  var showQrScanner by remember { mutableStateOf(false) }

  if (showQrScanner) {
    HoverQrScannerDialog(
      onCodeScanned = { code ->
        showQrScanner = false
        selectedTab = 1
        onRoomCodeChange(code)
        val hasName = usernameInput.trim().isNotBlank() || savedUsername.isNotBlank()
        if (hasName) {
          onJoinRoom(code)
        }
      },
      onDismiss = { showQrScanner = false },
    )
  }

  Card(
    modifier = Modifier.fillMaxWidth().hoverFrostedGlass(shape = RoundedCornerShape(24.dp), elevated = true),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
      ) {
        Button(
          onClick = { selectedTab = 0 },
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (selectedTab == 0) MaterialTheme.colorScheme.onSurface else Color.Transparent,
              contentColor =
                if (selectedTab == 0) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.add),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.create_room), fontWeight = FontWeight.SemiBold)
        }
        Button(
          onClick = { selectedTab = 1 },
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor =
                if (selectedTab == 1) MaterialTheme.colorScheme.onSurface else Color.Transparent,
              contentColor =
                if (selectedTab == 1) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
          elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.login),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.join_room), fontWeight = FontWeight.SemiBold)
        }
      }

      OutlinedTextField(
        value = usernameInput,
        onValueChange = onUsernameChange,
        label = { Text(stringResource(R.string.username)) },
        placeholder = { Text(stringResource(R.string.enter_username)) },
        leadingIcon = {
          Icon(painterResource(R.drawable.person), null, tint = MaterialTheme.colorScheme.onSurface)
        },
        trailingIcon = {
          if (usernameInput.isNotBlank()) {
            MaterialIconButton(onClick = { onUsernameChange("") }) {
              Icon(painterResource(R.drawable.close), null)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.onSurface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFieldFocused() },
      )

      AnimatedVisibility(
        visible = selectedTab == 1,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        OutlinedTextField(
          value = roomCodeInput,
          onValueChange = { if (it.length <= 8) onRoomCodeChange(it.uppercase()) },
          label = { Text(stringResource(R.string.room_code)) },
          placeholder = { Text(stringResource(R.string.enter_room_code)) },
          leadingIcon = {
            Icon(
              painterResource(R.drawable.group),
              null,
              tint = MaterialTheme.colorScheme.onSurface,
            )
          },
          trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
              MaterialIconButton(onClick = { showQrScanner = true }) {
                Icon(
                  imageVector = Icons.Rounded.QrCodeScanner,
                  contentDescription = "Scan Room QR",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              if (roomCodeInput.isNotBlank()) {
                MaterialIconButton(onClick = { onRoomCodeChange("") }) {
                  Icon(painterResource(R.drawable.close), null)
                }
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.onSurface,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
          modifier =
            Modifier.fillMaxWidth().bringIntoViewRequester(bringIntoViewRequester).onFocusChanged {
              if (it.isFocused) onFieldFocused()
            },
        )
      }

      AnimatedVisibility(
        visible = isJoiningRoom,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
          ) {
            HoverLiquidProgressRing(size = 22.dp, strokeWidth = 2.5.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = waitingForApprovalText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Medium,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      AnimatedVisibility(
        visible = joinErrorMessage != null,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
          ) {
            Icon(
              painterResource(R.drawable.error),
              contentDescription = null,
              modifier = Modifier.size(20.dp),
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = joinErrorMessage ?: "",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              fontWeight = FontWeight.Medium,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      val hasUsername = usernameInput.trim().isNotBlank() || savedUsername.isNotBlank()
      val hasRoomCode = roomCodeInput.length == 8

      if (selectedTab == 0) {
        Button(
          onClick = onCreateRoom,
          modifier = Modifier.fillMaxWidth(),
          enabled = hasUsername && !isCreatingRoom && !isJoiningRoom,
          shape = RoundedCornerShape(16.dp),
          colors =
            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface),
        ) {
          Icon(
            painter = painterResource(R.drawable.add),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(stringResource(R.string.create_room), fontWeight = FontWeight.SemiBold)
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { onJoinRoom(null) },
            modifier = Modifier.weight(1f),
            enabled = hasUsername && hasRoomCode && !isCreatingRoom && !isJoiningRoom,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
          ) {
            Icon(
              painter = painterResource(R.drawable.login),
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.join_room), fontWeight = FontWeight.SemiBold)
          }
          FilledTonalButton(
            onClick = { showQrScanner = true },
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "Scan QR",
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Scan QR", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsLinkCard(onClick: () -> Unit) {
  Material3SettingsGroup(
    items =
      listOf(
        Material3SettingsItem(
          icon = painterResource(R.drawable.settings),
          title = { Text(stringResource(R.string.settings)) },
          description = { Text(stringResource(R.string.listen_together_settings_desc)) },
          onClick = onClick,
        ),
      ),
  )
}

@Composable
private fun ParticipantControlCard(
  allowParticipantControl: Boolean,
  onAllowParticipantControlChange: (Boolean) -> Unit,
) {
  Material3SettingsGroup(
    items =
      listOf(
        Material3SettingsItem(
          icon = painterResource(R.drawable.music_note),
          title = { Text(stringResource(R.string.listen_together_allow_participant_control)) },
          description = {
            Text(stringResource(R.string.listen_together_allow_participant_control_desc))
          },
          trailingContent = {
            Switch(
              checked = allowParticipantControl,
              onCheckedChange = onAllowParticipantControlChange,
            )
          },
          onClick = { onAllowParticipantControlChange(!allowParticipantControl) },
        ),
      ),
  )
}

@Composable
private fun UserActionDialog(
  username: String,
  onKick: () -> Unit,
  onPermanentKick: () -> Unit,
  onTransferOwnership: () -> Unit,
  onDismiss: () -> Unit,
) {
  DefaultDialog(
    onDismiss = onDismiss,
    icon = {
      Icon(
        painter = painterResource(R.drawable.group),
        contentDescription = null,
        modifier = Modifier.size(28.dp),
      )
    },
    title = {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = stringResource(R.string.manage_user), fontWeight = FontWeight.Bold)
        Text(
          text = username,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    buttons = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onKick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
          Icon(
            painter = painterResource(R.drawable.close),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.kick_user),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.error,
            )
            Text(
              text = stringResource(R.string.kick_user_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onPermanentKick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
          Icon(
            painter = painterResource(R.drawable.close),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.permanently_kick_user),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = stringResource(R.string.permanently_kick_user_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onTransferOwnership),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
          Icon(
            painter = painterResource(R.drawable.crown),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.transfer_ownership),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.transfer_ownership_desc),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
