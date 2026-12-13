package echo.music.iad1tya.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.music.echo.auth.HoverAuthPreferences
import echo.music.iad1tya.BuildConfig
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R
import echo.music.iad1tya.constants.AudioQuality
import echo.music.iad1tya.constants.AudioQualityKey
import echo.music.iad1tya.echomusic.updater.getUpdateAvailableState
import echo.music.iad1tya.ui.component.IconButton
import echo.music.iad1tya.ui.component.Material3SettingsGroup
import echo.music.iad1tya.ui.component.Material3SettingsItem
import echo.music.iad1tya.ui.screens.Screens
import echo.music.iad1tya.ui.utils.backToMain
import echo.music.iad1tya.utils.rememberEnumPreference
import echo.music.iad1tya.utils.rememberPreference

private enum class SettingsCategory(val label: String) {
  ALL("All"),
  AUDIO("Audio & DSP"),
  ACCOUNT("Account & Cloud"),
  PERSONALIZE("Personalize"),
  LIBRARY("Library"),
  SYSTEM("System"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val context = LocalContext.current
  val isUpdateAvailable =
    getUpdateAvailableState(context) &&
      echo.music.iad1tya.echomusic.updater.getAutoUpdateCheckSetting(context)

  val hoverUsername by rememberPreference(HoverAuthPreferences.UsernameKey, "")
  val hoverEmail by rememberPreference(HoverAuthPreferences.EmailKey, "")
  val hoverPhone by rememberPreference(HoverAuthPreferences.PhoneKey, "")
  val audioQuality by rememberEnumPreference(AudioQualityKey, defaultValue = AudioQuality.OPUS)

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.ALL) }
  val searchLower = searchQuery.lowercase()

  val accountText = stringResource(R.string.account)
  val appearanceText = stringResource(R.string.appearance)
  val playerText = stringResource(R.string.player_and_audio)
  val eqText = stringResource(R.string.echo_equalizer)
  val eqDesc = stringResource(R.string.echo_equalizer_desc)
  val musicFlowText = stringResource(R.string.music_flow)
  val musicFlowDesc = stringResource(R.string.music_flow_settings_description)
  val listenTogetherText = stringResource(R.string.listen_together)
  val contentText = stringResource(R.string.content)
  val aiLyricsText = stringResource(R.string.ai_lyrics_translation)
  val privacyText = stringResource(R.string.privacy)
  val storageText = stringResource(R.string.storage)
  val backupText = stringResource(R.string.backup_restore)
  val systemUpdateText = stringResource(R.string.system_update)
  val aboutText = stringResource(R.string.about)

  val accountDesc = stringResource(R.string.setting_desc_account)
  val appearanceDesc = stringResource(R.string.setting_desc_appearance)
  val playerDesc = stringResource(R.string.setting_desc_player)
  val listenTogetherDesc = stringResource(R.string.setting_desc_listen_together)
  val contentDesc = stringResource(R.string.setting_desc_content)
  val aiLyricsDesc = stringResource(R.string.setting_desc_ai)
  val privacyDesc = stringResource(R.string.setting_desc_privacy)
  val storageDesc = stringResource(R.string.setting_desc_storage)
  val backupDesc = stringResource(R.string.setting_desc_backup)
  val systemUpdateDesc = stringResource(R.string.setting_desc_update)
  val aboutDesc = stringResource(R.string.setting_desc_about)

  fun matches(vararg terms: String): Boolean =
    searchLower.isBlank() || terms.any { it.lowercase().contains(searchLower) }

  val accountItems = buildList {
    if (matches(accountText, accountDesc, "firebase", "google", "phone", "otp")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == accountText),
          icon = painterResource(R.drawable.account),
          title = { Text(accountText) },
          description = { Text(accountDesc) },
          onClick = { navController.navigate("settings/account") },
        ),
      )
    }
    if (matches("hover connect", "echo connect", "sync", "desktop", "pair")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == "Hover Connect" || highlightKey == "Echo Connect"),
          icon = painterResource(R.drawable.ic_echo_connect),
          title = { Text("Hover Connect") },
          description = { Text("Pair devices, sync playlists & handoff playback") },
          onClick = { navController.navigate("settings/echo_connect") },
        ),
      )
    }
    if (matches(listenTogetherText, listenTogetherDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == listenTogetherText),
          icon = painterResource(R.drawable.group),
          title = { Text(listenTogetherText) },
          description = { Text(listenTogetherDesc) },
          onClick = { navController.navigate(Screens.ListenTogether.route) },
        ),
      )
    }
    if (matches("listening summary", "history", "stats")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.history),
          title = { Text(stringResource(R.string.listening_summary)) },
          description = { Text(stringResource(R.string.listening_summary_desc)) },
          onClick = { navController.navigate("settings/listening_summary") },
        ),
      )
    }
    if (matches("hover wrapped", "wrapped", "replay")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.ic_echo_wrapped),
          title = { Text("Hover Wrapped") },
          description = { Text("Your year in sound & personal music recap") },
          onClick = { navController.navigate("wrapped") },
        ),
      )
    }
  }

  val audioItems = buildList {
    if (matches(playerText, playerDesc, "crossfade", "crossmix", "automix", "quality")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == playerText),
          icon = painterResource(R.drawable.play),
          title = { Text(playerText) },
          description = { Text(playerDesc) },
          onClick = { navController.navigate("settings/player") },
        ),
      )
    }
    if (matches(eqText, eqDesc, "equalizer", "eq", "autoeq")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == eqText),
          icon = painterResource(R.drawable.echoequlizer),
          title = { Text(eqText) },
          description = { Text(eqDesc) },
          onClick = { navController.navigate("settings/equalizer") },
        ),
      )
    }
    if (matches("audio lab", "signal path", "reverb", "8d", "spatial", "dsp")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.graphic_eq),
          title = { Text("Audio Lab & Signal Path") },
          description = { Text("Studio reverb, Spatial 8D orbit & live DSP chain") },
          onClick = { navController.navigate("settings/audio_lab") },
        ),
      )
    }
    if (matches("extensions", "audio sources", "monochrome", "jiosaavn", "flac", "lossless")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.extension),
          title = { Text("Extensions & Audio Sources") },
          description = { Text("Manage audio addons, Monochrome FLAC & JioSaavn") },
          onClick = { navController.navigate("settings/extensions") },
        ),
      )
    }
    if (matches(musicFlowText, musicFlowDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == musicFlowText),
          icon = painterResource(R.drawable.swipe_vertical),
          title = { Text(musicFlowText) },
          description = { Text(musicFlowDesc) },
          onClick = { navController.navigate("settings/music_flow") },
        ),
      )
    }
  }

  val personalizeItems = buildList {
    if (matches(appearanceText, appearanceDesc, "theme", "liquid glass", "font", "icon")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == appearanceText),
          icon = painterResource(R.drawable.palette),
          title = { Text(appearanceText) },
          description = { Text(appearanceDesc) },
          onClick = { navController.navigate("settings/appearance") },
        ),
      )
    }
    if (matches("app icon", "official", "wave", "vinyl", "headphones", "disco", "apple")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.grid_view),
          title = { Text("App Icon Studio") },
          description = { Text("4 Official Hover logos & curated aesthetic styles") },
          onClick = { navController.navigate("settings/appearance/app_icon") },
        ),
      )
    }
    if (matches(aiLyricsText, aiLyricsDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == aiLyricsText),
          customIcon = {
            Text(
              text = "Ai",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          },
          title = { Text(aiLyricsText) },
          description = { Text(aiLyricsDesc) },
          onClick = { navController.navigate("settings/ai") },
        ),
      )
    }
  }

  val libraryItems = buildList {
    if (matches(contentText, contentDesc, "language", "country", "lyrics")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == contentText),
          icon = painterResource(R.drawable.language),
          title = { Text(contentText) },
          description = { Text(contentDesc) },
          onClick = { navController.navigate("settings/content") },
        ),
      )
    }
    if (matches(storageText, storageDesc, "cache", "downloads")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == storageText),
          icon = painterResource(R.drawable.storage),
          title = { Text(storageText) },
          description = { Text(storageDesc) },
          onClick = { navController.navigate("settings/storage") },
        ),
      )
    }
    if (matches(backupText, backupDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == backupText),
          icon = painterResource(R.drawable.restore),
          title = { Text(backupText) },
          description = { Text(backupDesc) },
          onClick = { navController.navigate("settings/backup_restore") },
        ),
      )
    }
    if (matches(privacyText, privacyDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == privacyText),
          icon = painterResource(R.drawable.security),
          title = { Text(privacyText) },
          description = { Text(privacyDesc) },
          onClick = { navController.navigate("settings/privacy") },
        ),
      )
    }
  }

  val systemItems = buildList {
    if (matches(systemUpdateText, systemUpdateDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == systemUpdateText),
          icon =
            painterResource(
              if (isUpdateAvailable) R.drawable.ic_launcher_nobg else R.drawable.update,
            ),
          title = { Text(systemUpdateText) },
          description =
            if (isUpdateAvailable) {
              {
                Text(
                  text = stringResource(R.string.update_available),
                  color = MaterialTheme.colorScheme.error,
                )
              }
            } else {
              { Text(systemUpdateDesc) }
            },
          onClick = { navController.navigate("settings/update") },
        ),
      )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && matches("supported links", "app linking")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == "supported links"),
          icon = painterResource(R.drawable.link),
          title = { Text("Supported Links") },
          description = { Text("App linking settings") },
          onClick = {
            try {
              val intent =
                Intent(
                  Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                  Uri.parse("package:${context.packageName}"),
                )
              intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              context.startActivity(intent)
            } catch (e: Exception) {
              when (e) {
                is ActivityNotFoundException,
                is SecurityException -> {
                  Toast.makeText(context, "Cannot open settings", Toast.LENGTH_SHORT).show()
                }
                else -> {
                  Toast.makeText(context, "An error occurred", Toast.LENGTH_SHORT).show()
                }
              }
            }
          },
        ),
      )
    }
    if (matches(aboutText, aboutDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == aboutText),
          icon = painterResource(R.drawable.info),
          title = { Text(aboutText) },
          description = { Text(aboutDesc) },
          onClick = { navController.navigate("settings/about") },
        ),
      )
    }
  }

  val allTopLevelItems = accountItems + audioItems + personalizeItems + libraryItems + systemItems

  val scrollState = rememberScrollState()
  val showTopBarTitle by remember { derivedStateOf { scrollState.value > 110 } }

  Column(
    Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
      )
      .verticalScroll(scrollState)
      .padding(horizontal = 16.dp),
  ) {
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
      ),
    )

    // Flagship Hover Studio Header
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 14.dp, start = 4.dp, end = 4.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.size(44.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.hover_primary_logo),
          contentDescription = "Hover Music",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "Hover Music Control Center",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
      ) {
        Text(
          text = audioQuality.name,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }

    // Hover Verified Identity Card
    if (searchQuery.isEmpty()) {
      Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier =
          Modifier.fillMaxWidth()
            .padding(bottom = 14.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable { navController.navigate("settings/account") },
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.horizontalGradient(
                  listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    Color.Transparent,
                  ),
                ),
              )
              .padding(16.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = hoverUsername.take(1).ifBlank { "H" }.uppercase(),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.ExtraBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = if (hoverUsername.isNotBlank()) "@$hoverUsername" else "Hover Account",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (hoverPhone.isNotBlank()) {
                  Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = "OTP Verified",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Text(
                text =
                  listOfNotNull(
                    hoverEmail.takeIf { it.isNotBlank() },
                    hoverPhone.takeIf { it.isNotBlank() },
                  ).joinToString(" • ").ifBlank { "Manage Firebase Profile & YouTube Sync" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
              Text(
                text = "Manage",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }
        }
      }

      // Quick Studio 2x2 Bento Grid
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StudioBentoTile(
          title = "Appearance",
          subtitle = "Theme & Glass",
          iconRes = R.drawable.palette,
          onClick = { navController.navigate("settings/appearance") },
          modifier = Modifier.weight(1f),
        )
        StudioBentoTile(
          title = "App Icons",
          subtitle = "Hover Official",
          previewRes = R.drawable.icon_preview_default,
          onClick = { navController.navigate("settings/appearance/app_icon") },
          modifier = Modifier.weight(1f),
        )
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StudioBentoTile(
          title = "Audio Lab",
          subtitle = "EQ & Spatial 8D",
          iconRes = R.drawable.graphic_eq,
          onClick = { navController.navigate("settings/audio_lab") },
          modifier = Modifier.weight(1f),
        )
        StudioBentoTile(
          title = "Playback",
          subtitle = "Mix & Quality",
          iconRes = R.drawable.play,
          onClick = { navController.navigate("settings/player") },
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Pill Search Bar
    TextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text("Search settings, icons, audio...") },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = stringResource(R.string.search),
        )
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          MaterialIconButton(onClick = { searchQuery = "" }) {
            Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear")
          }
        }
      },
      singleLine = true,
      shape = CircleShape,
      colors =
        TextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          focusedIndicatorColor = Color.Transparent,
          unfocusedIndicatorColor = Color.Transparent,
          disabledIndicatorColor = Color.Transparent,
        ),
      modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    )

    if (searchQuery.isEmpty()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsCategory.entries.forEach { category ->
          FilterChip(
            selected = selectedCategory == category,
            onClick = { selectedCategory = category },
            shape = CircleShape,
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            label = { Text(category.label, fontWeight = FontWeight.Medium) },
          )
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
    }

    if (searchQuery.isNotEmpty()) {
      val allSearchableSettings = getAllSearchableSettings()
      val filteredSubSettings =
        remember(searchLower, allSearchableSettings) {
          allSearchableSettings.filter {
            it.title.lowercase().contains(searchLower) ||
              (it.description?.lowercase()?.contains(searchLower) == true)
          }
        }
      val matchedSubSettings =
        filteredSubSettings.map { setting ->
          Material3SettingsItem(
            icon = painterResource(R.drawable.search),
            title = { Text(setting.title) },
            description = {
              if (setting.description != null) {
                Text("${setting.category} • ${setting.description}")
              } else {
                Text(setting.category)
              }
            },
            onClick = {
              val encodedTitle = Uri.encode(setting.title)
              val finalRoute =
                if (setting.route.contains("?")) "${setting.route}&highlightKey=$encodedTitle"
                else "${setting.route}?highlightKey=$encodedTitle"
              navController.navigate(finalRoute)
            },
          )
        }
      val searchResults = allTopLevelItems + matchedSubSettings
      if (searchResults.isEmpty()) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(
          text = "No settings found for \"$searchQuery\"",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
      } else {
        Spacer(modifier = Modifier.height(8.dp))
        Material3SettingsGroup(
          title = "Search Results (${searchResults.size})",
          scrollState = scrollState,
          items = searchResults,
        )
      }
    } else {
      if (
        (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.AUDIO) &&
          audioItems.isNotEmpty()
      ) {
        Material3SettingsGroup(
          title = "Audio & Playback",
          scrollState = scrollState,
          items = audioItems,
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      if (
        (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.ACCOUNT) &&
          accountItems.isNotEmpty()
      ) {
        Material3SettingsGroup(
          title = "Account & Cloud",
          scrollState = scrollState,
          items = accountItems,
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      if (
        (selectedCategory == SettingsCategory.ALL ||
          selectedCategory == SettingsCategory.PERSONALIZE) && personalizeItems.isNotEmpty()
      ) {
        Material3SettingsGroup(
          title = "Personalization & Icons",
          scrollState = scrollState,
          items = personalizeItems,
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      if (
        (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.LIBRARY) &&
          libraryItems.isNotEmpty()
      ) {
        Material3SettingsGroup(
          title = "Library & Data",
          scrollState = scrollState,
          items = libraryItems,
        )
        Spacer(modifier = Modifier.height(16.dp))
      }

      if (
        (selectedCategory == SettingsCategory.ALL || selectedCategory == SettingsCategory.SYSTEM) &&
          systemItems.isNotEmpty()
      ) {
        Material3SettingsGroup(
          title = "System & About",
          scrollState = scrollState,
          items = systemItems,
        )
      }
    }

    // Hover Music Brand Footer Card
    Spacer(modifier = Modifier.height(24.dp))
    Card(
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.hover_primary_logo),
          contentDescription = "Hover Music",
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Hover Music",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Music, Your Way. • Crafted by OG RISHI",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }

    Spacer(modifier = Modifier.height(36.dp))
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  TopAppBar(
    title = {
      androidx.compose.animation.AnimatedVisibility(
        visible = showTopBarTitle,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut(),
      ) {
        Text("Settings")
      }
    },
    navigationIcon = {
      IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
        Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
      }
    },
    colors =
      TopAppBarDefaults.topAppBarColors(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        scrolledContainerColor = androidx.compose.ui.graphics.Color.Transparent,
      ),
    scrollBehavior = scrollBehavior,
  )
}

@Composable
private fun StudioBentoTile(
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
  iconRes: Int? = null,
  previewRes: Int? = null,
  onClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = modifier.clip(RoundedCornerShape(22.dp)).clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (previewRes != null) {
        Image(
          painter = painterResource(previewRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)),
        )
      } else if (iconRes != null) {
        Box(
          modifier =
            Modifier.size(38.dp)
              .clip(RoundedCornerShape(11.dp))
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
