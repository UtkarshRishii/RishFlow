package com.ogrishi.hovermusic.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.music.innertube.YouTube
import com.music.innertube.utils.parseCookieString
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.constants.*
import com.ogrishi.hovermusic.ui.component.*
import com.ogrishi.hovermusic.ui.utils.backToMain
import com.ogrishi.hovermusic.utils.rememberPreference
import com.ogrishi.hovermusic.viewmodels.AccountSettingsViewModel
import com.ogrishi.hovermusic.viewmodels.HomeViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AccountSettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val scrollState = androidx.compose.foundation.rememberScrollState()

  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current

  val (innerTubeCookie, onInnerTubeCookieChange) = rememberPreference(InnerTubeCookieKey, "")

  val isLoggedIn = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }

  val homeViewModel: HomeViewModel = hiltViewModel()
  val accountSettingsViewModel: AccountSettingsViewModel = hiltViewModel()
  val accountName by homeViewModel.accountName.collectAsState()
  val accountImageUrl by homeViewModel.accountImageUrl.collectAsState()

  val hoverAuthRepository = remember {
    dagger.hilt.android.EntryPointAccessors.fromApplication(
      context.applicationContext,
      com.music.echo.auth.HoverAuthEntryPoint::class.java,
    ).hoverAuthRepository()
  }
  val hoverSessionState by hoverAuthRepository.sessionState.collectAsState()
  val coroutineScope = rememberCoroutineScope()

  var showLogoutDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.account)) },
        navigationIcon = {
          IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    Column(
      modifier =
        Modifier.padding(padding)
          .windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
          )
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp),
    ) {
      Spacer(modifier = Modifier.height(16.dp))

      val hoverProfile =
        (hoverSessionState as? com.music.echo.auth.HoverAuthSessionState.Authenticated)?.profile
      if (hoverProfile != null) {
        Material3SettingsGroup(
          scrollState = scrollState,
          title = "Hover Account",
          items =
            listOf(
              Material3SettingsItem(
                icon = painterResource(R.drawable.person),
                title = { Text("@${hoverProfile.username}") },
                description = {
                  Text(
                    hoverProfile.email.takeIf { it.isNotBlank() } ?: "Verified Hover Account",
                  )
                },
                trailingContent = {
                  Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                  ) {
                    Text(
                      text = hoverProfile.authProvider.uppercase(),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                },
              ),
              Material3SettingsItem(
                icon = painterResource(R.drawable.person),
                title = { Text("Manage Profile") },
                description = { Text("Edit username, photo, and personal preferences") },
                onClick = { navController.navigate("profile") },
              ),
              Material3SettingsItem(
                icon = painterResource(R.drawable.logout),
                title = {
                  Text(
                    text = "Sign out of Hover Music",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                  )
                },
                description = { Text("Return to start login screen") },
                onClick = {
                  coroutineScope.launch {
                    hoverAuthRepository.signOut()
                  }
                },
              ),
            ),
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      Material3SettingsGroup(
        scrollState = scrollState,
        title = "YouTube Music",
        items =
          listOf(
            Material3SettingsItem(
              icon =
                if (isLoggedIn && !accountImageUrl.isNullOrBlank()) null
                else painterResource(R.drawable.login),
              title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  if (isLoggedIn && !accountImageUrl.isNullOrBlank()) {
                    AsyncImage(
                      model = accountImageUrl,
                      contentDescription = null,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.size(40.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                  }
                  Text(
                    text =
                      if (isLoggedIn) accountName.ifBlank { "YouTube Music Connected" }
                      else "Connect YouTube Music",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                  )
                }
              },
              description =
                if (!isLoggedIn) {
                  { Text("Sign in to access your YouTube Music library & playlists") }
                } else null,
              trailingContent =
                if (isLoggedIn) {
                  {
                    OutlinedButton(
                      onClick = { showLogoutDialog = true },
                      colors =
                        ButtonDefaults.outlinedButtonColors(
                          containerColor = MaterialTheme.colorScheme.surfaceContainer,
                          contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                      Text(stringResource(R.string.action_logout))
                    }
                  }
                } else null,
              onClick = { if (!isLoggedIn) navController.navigate("login") },
            ),
          ),
      )

      Spacer(modifier = Modifier.height(16.dp))

      Material3SettingsGroup(
        scrollState = scrollState,
        title = stringResource(R.string.integrations),
        items =
          listOf(
            Material3SettingsItem(
              isHighlighted =
                (highlightKey == "Spotify" ||
                  highlightKey == "Integrations" ||
                  highlightKey == stringResource(R.string.integrations)),
              icon = painterResource(R.drawable.ic_spotify),
              title = { Text("Spotify") },
              description = { Text("Connect Spotify for recommendations and import") },
              onClick = { navController.navigate("settings/spotify_import") },
            ),
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.discord)),
              icon = painterResource(R.drawable.discord),
              title = { Text(stringResource(R.string.discord)) },
              description = { Text(stringResource(R.string.discord_integration_desc)) },
              onClick = { navController.navigate("settings/discord") },
            ),
            Material3SettingsItem(
              isHighlighted = (highlightKey == stringResource(R.string.listen_together)),
              icon = painterResource(R.drawable.group_outlined),
              title = { Text(stringResource(R.string.listen_together)) },
              description = { Text("Real-time multi-listener rooms with instant playback sync") },
              onClick = { navController.navigate("listen_together") },
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.ic_echo_connect),
              title = { Text("Hover Connect") },
              description = { Text("Handoff & control playback across your local devices") },
              onClick = { navController.navigate("settings/echo_connect") },
            ),
          ),
      )
    }

    if (showLogoutDialog) {
      DefaultDialog(
        onDismiss = { showLogoutDialog = false },
        title = { Text(stringResource(R.string.logout_dialog_title)) },
        buttons = {
          Column(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = {
                accountSettingsViewModel.logoutKeepData(context, onInnerTubeCookieChange)
                showLogoutDialog = false
                navController.navigateUp()
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(stringResource(R.string.logout_keep_data))
            }

            FilledTonalButton(
              onClick = {
                accountSettingsViewModel.logoutAndClearSyncedContent(
                  context,
                  onInnerTubeCookieChange,
                )
                showLogoutDialog = false
              },
              modifier = Modifier.fillMaxWidth(),
              colors =
                ButtonDefaults.filledTonalButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
              Text(stringResource(R.string.logout_clear_data))
            }

            TextButton(onClick = { showLogoutDialog = false }, modifier = Modifier.fillMaxWidth()) {
              Text(stringResource(android.R.string.cancel))
            }
          }
        },
      ) {
        Text(
          text = stringResource(R.string.logout_dialog_message),
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(bottom = 8.dp),
        )
      }
    }

    Spacer(Modifier.height(100.dp))
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }
}
