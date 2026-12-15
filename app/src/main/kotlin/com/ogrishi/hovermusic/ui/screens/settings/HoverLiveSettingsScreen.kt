package com.ogrishi.hovermusic.ui.screens.settings

import android.appwidget.AppWidgetManager
import android.content.ComponentName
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.hoverlive.HoverLiveEntryPoint
import com.ogrishi.hovermusic.hoverlive.HoverPlaybackStage
import com.ogrishi.hovermusic.ui.component.IconButton
import com.ogrishi.hovermusic.ui.component.Material3SettingsGroup
import com.ogrishi.hovermusic.ui.component.Material3SettingsItem
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.utils.backToMain
import com.ogrishi.hovermusic.widget.hover.CompactHoverWidgetProvider
import com.ogrishi.hovermusic.widget.hover.LargeHoverWidgetProvider
import com.ogrishi.hovermusic.widget.hover.StandardHoverWidgetProvider
import dagger.hilt.android.EntryPointAccessors

private val LiveAccent = Color(0xFFFA2D48)
private val LivePurple = Color(0xFF8B5CF6)
private val LiveBlue = Color(0xFF38BDF8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoverLiveSettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  val showTopBarTitle by remember { derivedStateOf { scrollState.value > 72 } }
  val topBarBackdropAlpha by
    animateFloatAsState(
      targetValue = if (scrollState.value > 18) 1f else 0f,
      animationSpec = tween(durationMillis = 160),
      label = "hoverLiveHeaderAlpha",
    )

  val hoverLiveRepository = remember {
    EntryPointAccessors.fromApplication(
      context.applicationContext,
      HoverLiveEntryPoint::class.java,
    ).hoverLiveRepository()
  }
  val snapshot by hoverLiveRepository.snapshot.collectAsState()

  val appWidgetManager = remember { AppWidgetManager.getInstance(context) }
  val canPinWidgets =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported

  fun pinWidget(providerClass: Class<*>, label: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
      val component = ComponentName(context, providerClass)
      val requested = runCatching { appWidgetManager.requestPinAppWidget(component, null, null) }.getOrDefault(false)
      if (!requested) {
        Toast.makeText(context, "Long-press your home screen -> Widgets to add $label.", Toast.LENGTH_LONG).show()
      }
    } else {
      Toast.makeText(context, "Long-press your home screen -> Widgets to add $label.", Toast.LENGTH_LONG).show()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
          .verticalScroll(scrollState)
          .padding(horizontal = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Spacer(
        Modifier.windowInsetsPadding(
          LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top),
        ),
      )

      Text(
        text = "Hover Live & Widgets",
        fontSize = 30.sp,
        letterSpacing = (-0.7).sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
      )

      // In-App Hover Live Liquid Preview (Explicitly clarifies system controls OS surfaces)
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(24.dp), elevated = true),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      LivePurple.copy(alpha = 0.22f),
                      LiveBlue.copy(alpha = 0.12f),
                      Color.Transparent,
                    ),
                ),
              )
              .padding(18.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                  imageVector = Icons.Rounded.Sensors,
                  contentDescription = null,
                  tint = LiveAccent,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "IN-APP HOVER LIVE PREVIEW",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.7.sp,
                  color = LiveAccent,
                )
              }
              Surface(
                shape = CircleShape,
                color =
                  when (snapshot.stage) {
                    HoverPlaybackStage.PLAYING -> Color(0xFF30D158).copy(alpha = 0.18f)
                    HoverPlaybackStage.BUFFERING -> LiveBlue.copy(alpha = 0.18f)
                    HoverPlaybackStage.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                  },
              ) {
                Text(
                  text = snapshot.stage.name,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (!snapshot.artworkUri.isNullOrBlank()) {
                AsyncImage(
                  model = snapshot.artworkUri,
                  contentDescription = snapshot.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                )
              } else {
                Image(
                  painter = painterResource(R.drawable.hover_primary_logo),
                  contentDescription = "Hover Music",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = snapshot.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = snapshot.artist,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            LinearProgressIndicator(
              progress = { snapshot.progressFraction },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
              color = LiveAccent,
              trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            )

            Text(
              text =
                "Live MediaSession sync is active for system notifications, lock-screen controls, Quick Settings, and Bluetooth headsets. Your Android OS controls the visual style of system surfaces.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              lineHeight = 16.sp,
            )
          }
        }
      }

      // Home Screen Widgets Section
      Text(
        text = "HOVER HOME SCREEN WIDGETS",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp),
      )

      WidgetPreviewActionCard(
        title = "Hover Compact (4x1)",
        subtitle = "Artwork, track title, artist, play/pause & next track",
        canPin = canPinWidgets,
        onAddClick = { pinWidget(CompactHoverWidgetProvider::class.java, "Hover Compact") },
      )
      WidgetPreviewActionCard(
        title = "Hover Standard (4x2)",
        subtitle = "Artwork, progress bar, previous, play/pause & next track",
        canPin = canPinWidgets,
        onAddClick = { pinWidget(StandardHoverWidgetProvider::class.java, "Hover Standard") },
      )
      WidgetPreviewActionCard(
        title = "Hover Studio Deck (4x3+)",
        subtitle = "Full controls with time counter, shuffle, repeat, and like",
        canPin = canPinWidgets,
        onAddClick = { pinWidget(LargeHoverWidgetProvider::class.java, "Hover Studio Deck") },
      )

      Material3SettingsGroup(
        title = "System & Compatibility",
        scrollState = scrollState,
        items =
          listOf(
            Material3SettingsItem(
              icon = rememberVectorPainter(Icons.Rounded.NotificationsActive),
              iconBadgeColor = LiveAccent,
              title = { Text("Playback Notification Settings") },
              description = { Text("Ensure lock-screen & shade media notifications are allowed") },
              onClick = {
                val intent =
                  Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                  }
                runCatching { context.startActivity(intent) }
              },
            ),
            Material3SettingsItem(
              icon = rememberVectorPainter(Icons.Rounded.BatteryChargingFull),
              iconBadgeColor = Color(0xFF30D158),
              title = { Text("Background Playback & Battery") },
              description = {
                Text("Set Battery to Unrestricted if your device pauses music in the background")
              },
              onClick = {
                val intent =
                  Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                  }
                runCatching { context.startActivity(intent) }
              },
            ),
            Material3SettingsItem(
              icon = rememberVectorPainter(Icons.Rounded.BluetoothAudio),
              iconBadgeColor = LiveBlue,
              title = { Text("Supported Media Surfaces") },
              description = {
                Text("Pixel, Samsung One UI, OPPO ColorOS, Realme UI, Nothing OS, HyperOS, Motorola & Bluetooth AVRCP via standard Android MediaSession")
              },
            ),
            Material3SettingsItem(
              icon = rememberVectorPainter(Icons.Rounded.Lock),
              iconBadgeColor = LivePurple,
              title = { Text("No Overlay or Accessibility Hacks") },
              description = {
                Text("Hover Live uses AndroidX Media3 Foreground MediaLibraryService — zero fake overlays")
              },
            ),
          ),
      )

      Spacer(modifier = Modifier.height(84.dp))
      Spacer(
        Modifier.windowInsetsPadding(
          LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom),
        ),
      )
    }

    Box(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)) {
      if (topBarBackdropAlpha > 0.01f) {
        Box(
          modifier =
            Modifier.matchParentSize()
              .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f * topBarBackdropAlpha))
              .hoverFrostedGlass(shape = RoundedCornerShape(0.dp), elevated = true),
        )
      }
      TopAppBar(
        title = {
          AnimatedVisibility(
            visible = showTopBarTitle,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(120)),
          ) {
            Text("Hover Live & Widgets", fontWeight = FontWeight.SemiBold)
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

@Composable
private fun WidgetPreviewActionCard(
  title: String,
  subtitle: String,
  canPin: Boolean,
  onAddClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color.Transparent,
    modifier = Modifier.fillMaxWidth().hoverFrostedGlass(RoundedCornerShape(20.dp)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = LiveAccent.copy(alpha = 0.16f),
        modifier = Modifier.size(38.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = LiveAccent,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = onAddClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = LiveAccent, contentColor = Color.White),
      ) {
        Text(if (canPin) "Add" else "Guide", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
      }
    }
  }
}
