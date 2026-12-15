package com.ogrishi.hovermusic.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.material3.ExperimentalMaterial3Api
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
import coil3.compose.AsyncImage
import com.music.echo.auth.HoverAuthPreferences
import com.ogrishi.hovermusic.BuildConfig
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.constants.AudioQuality
import com.ogrishi.hovermusic.constants.AudioQualityKey
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.Material3SettingsGroup
import com.ogrishi.hovermusic.ui.component.Material3SettingsItem
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.component.hoverGlassChip
import com.ogrishi.hovermusic.ui.component.hoverTopBarScrim
import com.ogrishi.hovermusic.ui.screens.Screens
import com.ogrishi.hovermusic.ui.utils.backToMain
import com.ogrishi.hovermusic.utils.rememberEnumPreference
import com.ogrishi.hovermusic.utils.rememberPreference

private enum class SettingsCategory(val label: String) {
  ALL("All"),
  AUDIO("Audio"),
  ACCOUNT("Account"),
  PERSONALIZE("Style"),
  LIBRARY("Library"),
  SYSTEM("System"),
}

private val AppleCrimson = Color(0xFFFA2D48)
private val IosBlue = Color(0xFF0A84FF)
private val IosPurple = Color(0xFFBF5AF2)
private val IosGreen = Color(0xFF30D158)
private val IosOrange = Color(0xFFFF9F0A)
private val IosIndigo = Color(0xFF5E5CE6)
private val IosTeal = Color(0xFF64D2FF)
private val IosGray = Color(0xFF636366)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null,
) {
  val context = LocalContext.current

  val hoverUsername by rememberPreference(HoverAuthPreferences.UsernameKey, "")
  val hoverEmail by rememberPreference(HoverAuthPreferences.EmailKey, "")
  val hoverPhoto by rememberPreference(HoverAuthPreferences.PhotoUrlKey, "")
  var audioQuality by rememberEnumPreference(AudioQualityKey, defaultValue = AudioQuality.AUTO)
  var audioQualityWifi by
    rememberEnumPreference(
      com.ogrishi.hovermusic.constants.AudioQualityWifiKey,
      defaultValue = AudioQuality.LOSSLESS,
    )
  var showQualityDropdown by remember { mutableStateOf(false) }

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
  val aboutDesc = stringResource(R.string.setting_desc_about)

  fun matches(vararg terms: String): Boolean =
    searchLower.isBlank() || terms.any { it.lowercase().contains(searchLower) }

  val accountItems = buildList {
    if (matches("premium", "subscription", "trial", "coupon", "upi", "billing", "plan")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == "Hover Premium"),
          icon = rememberVectorPainter(Icons.Rounded.WorkspacePremium),
          iconBadgeColor = AppleCrimson,
          title = { Text("Hover Premium") },
          description = { Text("7-day free trial, UPI plans & promo coupons") },
          onClick = { navController.navigate("premium") },
        ),
      )
    }
    if (matches(accountText, accountDesc, "google", "email", "otp", "account", "profile")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == accountText),
          icon = painterResource(R.drawable.account),
          iconBadgeColor = AppleCrimson,
          title = { Text(accountText) },
          description = { Text(accountDesc) },
          onClick = { navController.navigate("settings/account") },
        ),
      )
    }
    if (matches(listenTogetherText, listenTogetherDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == listenTogetherText),
          icon = painterResource(R.drawable.group),
          iconBadgeColor = IosPurple,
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
          iconBadgeColor = IosOrange,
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
          iconBadgeColor = AppleCrimson,
          title = { Text("Hover Wrapped") },
          description = { Text("Your year in sound") },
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
          iconBadgeColor = AppleCrimson,
          title = { Text(playerText) },
          description = { Text("Quality: ${audioQuality.name} • $playerDesc") },
          onClick = { navController.navigate("settings/player") },
        ),
      )
    }
    if (matches(eqText, eqDesc, "equalizer", "eq", "autoeq")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == eqText),
          icon = painterResource(R.drawable.echoequlizer),
          iconBadgeColor = IosIndigo,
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
          iconBadgeColor = IosTeal,
          title = { Text("Audio Lab & Signal Path") },
          description = { Text("Spatial 8D orbit, reverb & DSP chain") },
          onClick = { navController.navigate("settings/audio_lab") },
        ),
      )
    }
    if (matches("audio quality", "lossless", "high", "opus", "best", "bitrate", "codec", "quality")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.ic_hq),
          iconBadgeColor = IosGreen,
          title = { Text("Stream Quality Preset") },
          description = { Text("${audioQuality.label} • ${audioQuality.detail}") },
          trailingContent = {
            Box {
              Text(
                text = audioQuality.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = AppleCrimson,
              )
              androidx.compose.material3.DropdownMenu(
                expanded = showQualityDropdown,
                onDismissRequest = { showQualityDropdown = false },
              ) {
                listOf(
                    AudioQuality.LOSSLESS,
                    AudioQuality.HIGH,
                    AudioQuality.OPUS,
                    AudioQuality.AUTO,
                  )
                  .forEach { preset ->
                    androidx.compose.material3.DropdownMenuItem(
                      text = {
                        Column {
                          Text(preset.label, fontWeight = FontWeight.SemiBold)
                          Text(
                            preset.detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      },
                      trailingIcon = {
                        if (audioQuality == preset) {
                          Icon(
                            painter = painterResource(R.drawable.check),
                            contentDescription = null,
                            tint = AppleCrimson,
                          )
                        }
                      },
                      onClick = {
                        audioQuality = preset
                        audioQualityWifi = preset
                        showQualityDropdown = false
                      },
                    )
                  }
              }
            }
          },
          onClick = { showQualityDropdown = true },
        ),
      )
    }
    if (matches(musicFlowText, musicFlowDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == musicFlowText),
          icon = painterResource(R.drawable.swipe_vertical),
          iconBadgeColor = IosOrange,
          title = { Text(musicFlowText) },
          description = { Text(musicFlowDesc) },
          onClick = { navController.navigate("settings/music_flow") },
        ),
      )
    }
  }

  val personalizeItems = buildList {
    if (matches(appearanceText, appearanceDesc, "theme", "liquid glass", "font", "icon", "apple")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == appearanceText),
          icon = painterResource(R.drawable.palette),
          iconBadgeColor = IosBlue,
          title = { Text(appearanceText) },
          description = { Text(appearanceDesc) },
          onClick = { navController.navigate("settings/appearance") },
        ),
      )
    }
    if (matches("liquid glass", "frosted", "blur", "refraction")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.palette),
          iconBadgeColor = IosTeal,
          title = { Text("Liquid Glass Studio") },
          description = { Text("Blur radius, vibrancy & frosted nav bar") },
          onClick = { navController.navigate("settings/appearance/liquidglass") },
        ),
      )
    }
    if (matches("app icon", "official", "wave", "vinyl", "headphones", "prism", "gold")) {
      add(
        Material3SettingsItem(
          icon = painterResource(R.drawable.icon_preview_default),
          tintIcon = false,
          title = { Text("App Icon Studio") },
          description = { Text("10 Hover Music launcher icons") },
          onClick = { navController.navigate("settings/appearance/app_icon") },
        ),
      )
    }
    if (matches(aiLyricsText, aiLyricsDesc)) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == aiLyricsText),
          iconBadgeColor = IosPurple,
          customIcon = {
            Text(
              text = "Ai",
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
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
          iconBadgeColor = IosBlue,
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
          iconBadgeColor = IosGreen,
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
          iconBadgeColor = IosOrange,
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
          iconBadgeColor = IosIndigo,
          title = { Text(privacyText) },
          description = { Text(privacyDesc) },
          onClick = { navController.navigate("settings/privacy") },
        ),
      )
    }
  }

  val systemItems = buildList {
    if (matches("hover live", "widgets", "media controls", "lock screen", "notification", "home screen")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == "Hover Live & Widgets"),
          icon = rememberVectorPainter(Icons.Rounded.Sensors),
          iconBadgeColor = AppleCrimson,
          title = { Text("Hover Live & Widgets") },
          description = { Text("System media controls, lock screen & home-screen widgets") },
          onClick = { navController.navigate("settings/hover_live") },
        ),
      )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && matches("supported links", "app linking")) {
      add(
        Material3SettingsItem(
          isHighlighted = (highlightKey == "supported links"),
          icon = painterResource(R.drawable.link),
          iconBadgeColor = IosBlue,
          title = { Text("Supported Links") },
          description = { Text("Default link handling") },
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
          iconBadgeColor = IosGray,
          title = { Text(aboutText) },
          description = { Text(aboutDesc) },
          onClick = { navController.navigate("settings/about") },
        ),
      )
    }
  }

  val allTopLevelItems = accountItems + audioItems + personalizeItems + libraryItems + systemItems

  val scrollState = rememberScrollState()
  val showTopBarTitle by remember { derivedStateOf { scrollState.value > 72 } }
  val topBarBackdropAlpha by
    animateFloatAsState(
      targetValue = if (scrollState.value > 18) 1f else 0f,
      animationSpec = tween(durationMillis = 160),
      label = "settingsTopBarAlpha",
    )

  Box(modifier = Modifier.fillMaxSize()) {
  Column(
    Modifier.fillMaxSize()
      .windowInsetsPadding(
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

    // Large iOS Settings Title
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp, start = 4.dp, end = 4.dp),
    ) {
      Text(
        text = "Settings",
        fontSize = 32.sp,
        letterSpacing = (-0.8).sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.weight(1f),
      )
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
      ) {
        Text(
          text = "v${BuildConfig.VERSION_NAME}",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }

    // Compact iOS Frosted Search Field
    TextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = {
        Text(
          text = "Search settings",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      leadingIcon = {
        Icon(
          imageVector = Icons.Rounded.Search,
          contentDescription = stringResource(R.string.search),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
      shape = RoundedCornerShape(14.dp),
      colors =
        TextFieldDefaults.colors(
          focusedContainerColor = Color.Transparent,
          unfocusedContainerColor = Color.Transparent,
          focusedIndicatorColor = Color.Transparent,
          unfocusedIndicatorColor = Color.Transparent,
          disabledIndicatorColor = Color.Transparent,
        ),
      modifier =
        Modifier.fillMaxWidth()
          .padding(bottom = 14.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(14.dp)),
    )

    // Apple ID / Hover Profile Card
    if (searchQuery.isEmpty()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(bottom = 14.dp)
            .hoverFrostedGlass(shape = RoundedCornerShape(20.dp), elevated = true)
            .clickable { navController.navigate("profile") }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(54.dp),
        ) {
          if (hoverPhoto.isNotBlank()) {
            AsyncImage(
              model = hoverPhoto,
              contentDescription = "Profile",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
          } else {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = hoverUsername.take(1).ifBlank { "H" }.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = if (hoverUsername.isNotBlank()) "@$hoverUsername" else "Hover Profile",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (hoverEmail.isNotBlank()) {
              Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = "Verified",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              hoverEmail.takeIf { it.isNotBlank() } ?: "Account, Sync & Devices",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Icon(
          painter = painterResource(R.drawable.arrow_forward),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier.size(15.dp),
        )
      }

      // Liquid Glass Category Filter Pills (single clean stroke via hoverGlassChip)
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SettingsCategory.entries.forEach { category ->
          val selected = selectedCategory == category
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.hoverGlassChip(
                  selected = selected,
                  accentTint = AppleCrimson,
                  shape = CircleShape,
                )
                .clickable { selectedCategory = category }
                .padding(horizontal = 16.dp, vertical = 8.dp),
          ) {
            Text(
              text = category.label,
              fontSize = 13.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              color =
                if (selected) Color.White
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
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
          title = "Results (${searchResults.size})",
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
          title = "Account & Sync",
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
          title = "Appearance & Personalize",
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
          title = "Library & Privacy",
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
          title = "System",
          scrollState = scrollState,
          items = systemItems,
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(shape = RoundedCornerShape(18.dp))
          .padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Image(
        painter = painterResource(R.drawable.hover_primary_logo),
        contentDescription = "Hover Music",
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Hover Music",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Music, Your Way. • OG RISHI",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(148.dp))
    Spacer(
      Modifier.windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
      ),
    )
  }

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .align(Alignment.TopCenter)
        .hoverTopBarScrim(topBarBackdropAlpha),
  ) {
    TopAppBar(
      title = {
        AnimatedVisibility(
          visible = showTopBarTitle,
          enter = fadeIn(tween(150)),
          exit = fadeOut(tween(120)),
        ) {
          Text("Settings", fontWeight = FontWeight.SemiBold)
        }
      },
      navigationIcon = {
        IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
          Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
        }
      },
      colors =
        TopAppBarDefaults.topAppBarColors(
          containerColor = Color.Transparent,
          scrolledContainerColor = Color.Transparent,
        ),
      scrollBehavior = scrollBehavior,
    )
  }
  }
}
