package com.ogrishi.hovermusic.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.music.echo.auth.HoverAuthEntryPoint
import com.music.echo.auth.HoverAuthPreferences
import com.music.echo.auth.HoverAuthSessionState
import com.music.echo.auth.HoverAuthValidators
import com.music.innertube.utils.parseCookieString
import dagger.hilt.android.EntryPointAccessors
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.constants.AccountNameKey
import com.ogrishi.hovermusic.constants.InnerTubeCookieKey
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.Material3SettingsGroup
import com.ogrishi.hovermusic.ui.component.Material3SettingsItem
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.utils.backToMain
import com.ogrishi.hovermusic.utils.makeTimeString
import com.ogrishi.hovermusic.utils.rememberPreference
import com.ogrishi.hovermusic.viewmodels.StatsViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  statsViewModel: StatsViewModel = hiltViewModel(),
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val scrollState = rememberScrollState()

  val hoverAuthRepository = remember {
    EntryPointAccessors.fromApplication(
      context.applicationContext,
      HoverAuthEntryPoint::class.java,
    ).hoverAuthRepository()
  }
  val hoverSessionState by hoverAuthRepository.sessionState.collectAsState()
  val hoverProfile =
    (hoverSessionState as? HoverAuthSessionState.Authenticated)?.profile

  val cachedUsername by rememberPreference(HoverAuthPreferences.UsernameKey, "")
  val cachedEmail by rememberPreference(HoverAuthPreferences.EmailKey, "")
  val cachedPhone by rememberPreference(HoverAuthPreferences.PhoneKey, "")
  val cachedPhoto by rememberPreference(HoverAuthPreferences.PhotoUrlKey, "")
  val cachedProvider by rememberPreference(HoverAuthPreferences.AuthProviderKey, "hover")

  val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
  val ytmAccountName by rememberPreference(AccountNameKey, "")
  val isYtmLinked = remember(innerTubeCookie) { "SAPISID" in parseCookieString(innerTubeCookie) }

  val displayUsername = hoverProfile?.username?.ifBlank { cachedUsername } ?: cachedUsername
  val displayEmail = hoverProfile?.email?.ifBlank { cachedEmail } ?: cachedEmail
  val displayPhone = hoverProfile?.phoneNumber?.ifBlank { cachedPhone } ?: cachedPhone
  val displayPhoto = hoverProfile?.photoUrl?.ifBlank { cachedPhoto } ?: cachedPhoto
  val displayProvider =
    (hoverProfile?.authProvider?.ifBlank { cachedProvider } ?: cachedProvider).uppercase()

  val allTimePlayTime by statsViewModel.allTimePlayTime.collectAsState()
  val uniqueSongsCount by statsViewModel.uniqueSongsCount.collectAsState()
  val uniqueArtistsCount by statsViewModel.uniqueArtistsCount.collectAsState()

  var showEditUsernameDialog by remember { mutableStateOf(false) }
  var editedUsername by remember(displayUsername) { mutableStateOf(displayUsername) }
  var editError by remember { mutableStateOf<String?>(null) }
  var isSavingUsername by remember { mutableStateOf(false) }
  var showSignOutConfirm by remember { mutableStateOf(false) }

  Scaffold(
    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    topBar = {
      TopAppBar(
        title = { Text("Account", fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
          IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
          }
        },
        actions = {
          MaterialIconButton(onClick = { navController.navigate("settings") }) {
            Icon(painterResource(R.drawable.settings), contentDescription = "Settings")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
          ),
        scrollBehavior = scrollBehavior,
      )
    },
  ) { padding ->
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(padding)
          .windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
          )
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Spacer(modifier = Modifier.height(10.dp))

      // Apple Music Centered Account Header
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
        modifier = Modifier.size(86.dp),
      ) {
        if (displayPhoto.isNotBlank()) {
          AsyncImage(
            model = displayPhoto,
            contentDescription = "Profile photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape),
          )
        } else {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = displayUsername.take(1).ifBlank { "H" }.uppercase(),
              fontSize = 32.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (displayUsername.isNotBlank()) "@$displayUsername" else "Hover Member",
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onBackground,
        )
        if (displayEmail.isNotBlank() || displayPhone.isNotBlank()) {
          Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = "Verified",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      val subtitleText =
        listOfNotNull(
          displayEmail.takeIf { it.isNotBlank() },
          displayPhone.takeIf { it.isNotBlank() },
        ).joinToString(" • ")
      if (subtitleText.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = subtitleText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
        ) {
          Text(
            text = displayProvider,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        if (isYtmLinked) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
          ) {
            Text(
              text = ytmAccountName.ifBlank { "YT Music Linked" },
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = {
            editedUsername = displayUsername
            editError = null
            showEditUsernameDialog = true
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Edit Handle", maxLines = 1)
        }

        Button(
          onClick = { navController.navigate("settings") },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(44.dp),
        ) {
          Icon(
            painter = painterResource(R.drawable.settings),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Settings", maxLines = 1)
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // Single Unified Frosted Glass Metrics Capsule
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .hoverFrostedGlass(shape = RoundedCornerShape(20.dp), elevated = true)
            .clickable { navController.navigate("stats") }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ProfileMetricCell(
          value = makeTimeString(allTimePlayTime).ifBlank { "0m" },
          label = "Listened",
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier =
            Modifier.width(0.5.dp)
              .height(30.dp)
              .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        )
        ProfileMetricCell(
          value = uniqueSongsCount.toString(),
          label = "Tracks",
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier =
            Modifier.width(0.5.dp)
              .height(30.dp)
              .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
        )
        ProfileMetricCell(
          value = uniqueArtistsCount.toString(),
          label = "Artists",
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Material3SettingsGroup(
        title = "Library & Sync",
        scrollState = scrollState,
        items =
          listOf(
            Material3SettingsItem(
              icon = painterResource(R.drawable.account),
              iconBadgeColor = Color(0xFFFA2D48),
              title = { Text("YouTube Music & Cloud Sync") },
              description = {
                Text(
                  if (isYtmLinked) "Connected as ${ytmAccountName.ifBlank { "YouTube Music" }}"
                  else "Connect YouTube Music, Navidrome, or Jellyfin",
                )
              },
              onClick = { navController.navigate("settings/account") },
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.music_history),
              iconBadgeColor = Color(0xFFFF9F0A),
              title = { Text("Listening History") },
              description = { Text("Recently played songs") },
              onClick = { navController.navigate("history") },
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.stats),
              iconBadgeColor = Color(0xFF30D158),
              title = { Text("Listening Stats") },
              description = { Text("Top artists, albums & tracks") },
              onClick = { navController.navigate("stats") },
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.ic_echo_wrapped),
              iconBadgeColor = Color(0xFFBF5AF2),
              title = { Text("Hover Wrapped") },
              description = { Text("Your year in sound") },
              onClick = { navController.navigate("wrapped") },
            ),
          ),
      )

      Spacer(modifier = Modifier.height(16.dp))

      Material3SettingsGroup(
        title = "Preferences",
        scrollState = scrollState,
        items =
          listOf(
            Material3SettingsItem(
              icon = painterResource(R.drawable.settings),
              iconBadgeColor = Color(0xFF0A84FF),
              title = { Text("Settings") },
              description = { Text("Audio DSP, Liquid Glass, Appearance & About") },
              onClick = { navController.navigate("settings") },
            ),
            Material3SettingsItem(
              icon = painterResource(R.drawable.icon_preview_default),
              tintIcon = false,
              title = { Text("App Icon Studio") },
              description = { Text("Choose from 10 Hover Music launcher icons") },
              onClick = { navController.navigate("settings/appearance/app_icon") },
            ),
          ),
      )

      Spacer(modifier = Modifier.height(16.dp))

      Material3SettingsGroup(
        scrollState = scrollState,
        items =
          listOf(
            Material3SettingsItem(
              icon = painterResource(R.drawable.logout),
              iconBadgeColor = Color(0xFFFF453A),
              title = {
                Text(
                  text = "Sign Out",
                  color = Color(0xFFFF453A),
                  fontWeight = FontWeight.SemiBold,
                )
              },
              onClick = { showSignOutConfirm = true },
            ),
          ),
      )

      Spacer(modifier = Modifier.height(32.dp))
      Spacer(
        Modifier.windowInsetsPadding(
          LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
        ),
      )
    }
  }

  if (showEditUsernameDialog) {
    AlertDialog(
      onDismissRequest = { if (!isSavingUsername) showEditUsernameDialog = false },
      title = { Text("Update Handle", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Choose a unique Hover handle (3-24 characters, letters, numbers, _).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = editedUsername,
            onValueChange = { input ->
              editedUsername = input.filter { it.isLetterOrDigit() || it == '_' }.take(24)
              editError = null
            },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          if (!editError.isNullOrBlank()) {
            Text(
              text = editError.orEmpty(),
              color = MaterialTheme.colorScheme.error,
              fontSize = 12.sp,
            )
          }
        }
      },
      confirmButton = {
        Button(
          enabled = !isSavingUsername && HoverAuthValidators.isValidUsername(editedUsername),
          onClick = {
            isSavingUsername = true
            editError = null
            coroutineScope.launch {
              hoverAuthRepository
                .updateUsername(editedUsername)
                .onSuccess {
                  isSavingUsername = false
                  showEditUsernameDialog = false
                }
                .onFailure { err ->
                  isSavingUsername = false
                  editError = err.message ?: "Unable to update username."
                }
            }
          },
        ) {
          Text(if (isSavingUsername) "Saving..." else "Save")
        }
      },
      dismissButton = {
        TextButton(
          enabled = !isSavingUsername,
          onClick = { showEditUsernameDialog = false },
        ) {
          Text("Cancel")
        }
      },
    )
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      title = { Text("Sign out of Hover Music?", fontWeight = FontWeight.Bold) },
      text = {
        Text("Your downloaded library stays on this device. You can sign back in anytime.")
      },
      confirmButton = {
        Button(
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          onClick = {
            showSignOutConfirm = false
            coroutineScope.launch { hoverAuthRepository.signOut() }
          },
        ) {
          Text("Sign Out")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun ProfileMetricCell(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.padding(horizontal = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}
