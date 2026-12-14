@file:OptIn(ExperimentalMaterial3Api::class)

package com.ogrishi.hovermusic.ui.screens.settings

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.ogrishi.hovermusic.LocalPlayerAwareWindowInsets
import com.ogrishi.hovermusic.R
import com.ogrishi.hovermusic.constants.AppIconTypeKey
import com.ogrishi.hovermusic.utils.AppIconType
import com.ogrishi.hovermusic.utils.IconUtils
import com.ogrishi.hovermusic.utils.rememberEnumPreference
import kotlinx.coroutines.launch

@Composable
fun AppIconSettingsScreen(
  navController: NavController,
  activity: Activity,
  snackbarHostState: SnackbarHostState,
) {
  val (appIconType, onAppIconTypeChange) =
    rememberEnumPreference(AppIconTypeKey, defaultValue = AppIconType.DEFAULT)
  val coroutineScope = rememberCoroutineScope()

  fun handleIconChange(iconType: AppIconType) {
    if (appIconType == iconType) return
    onAppIconTypeChange(iconType)
    IconUtils.setIcon(activity, iconType)
    coroutineScope.launch {
      val result =
        snackbarHostState.showSnackbar(
          message = "Icon updated — tap Restart if launcher caches old preview",
          actionLabel = "Restart",
        )
      if (result == SnackbarResult.ActionPerformed) {
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
        if (intent != null) {
          val mainIntent = android.content.Intent.makeRestartActivityTask(intent.component)
          activity.startActivity(mainIntent)
          Runtime.getRuntime().exit(0)
        }
      }
    }
  }

  val icons = remember {
    listOf(
      AppIconOption(
        type = AppIconType.DEFAULT,
        title = "Hover Note",
        styleTag = "Primary",
        description = "Official cyan orbital music note",
        previewRes = R.drawable.icon_preview_default,
      ),
      AppIconOption(
        type = AppIconType.HOVER_WAVE,
        title = "Hover Wave",
        styleTag = "Official",
        description = "Official holographic sonic waveform",
        previewRes = R.drawable.icon_preview_wave,
      ),
      AppIconOption(
        type = AppIconType.VINYL_NOIR,
        title = "Hover Vinyl",
        styleTag = "Official",
        description = "Official cyan & violet turntable disc",
        previewRes = R.drawable.icon_preview_vinyl,
      ),
      AppIconOption(
        type = AppIconType.HOVER_HEADPHONES,
        title = "Hover Studio",
        styleTag = "Official",
        description = "Official studio headphones & EQ",
        previewRes = R.drawable.icon_preview_headphones,
      ),
      AppIconOption(
        type = AppIconType.HOVER_PRISM,
        title = "Hover Prism",
        styleTag = "Platinum",
        description = "Crystal silver translucent Hover note",
        previewRes = R.drawable.icon_preview_prism,
      ),
      AppIconOption(
        type = AppIconType.HOVER_GOLD,
        title = "Hover Gold",
        styleTag = "Edition",
        description = "Brushed champagne gold Hover note",
        previewRes = R.drawable.icon_preview_gold,
      ),
      AppIconOption(
        type = AppIconType.HOVER_AMETHYST,
        title = "Hover Amethyst",
        styleTag = "Edition",
        description = "Ultraviolet crystal Hover note",
        previewRes = R.drawable.icon_preview_amethyst,
      ),
      AppIconOption(
        type = AppIconType.HOVER_EMERALD,
        title = "Hover Emerald",
        styleTag = "Edition",
        description = "Aurora jade translucent wave",
        previewRes = R.drawable.icon_preview_emerald,
      ),
      AppIconOption(
        type = AppIconType.HOVER_CRIMSON,
        title = "Hover Crimson",
        styleTag = "Edition",
        description = "Ruby obsidian analog turntable",
        previewRes = R.drawable.icon_preview_crimson,
      ),
      AppIconOption(
        type = AppIconType.HOVER_COBALT,
        title = "Hover Cobalt",
        styleTag = "Edition",
        description = "Deep ice-blue studio headphones",
        previewRes = R.drawable.icon_preview_cobalt,
      ),
    )
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.surface,
    topBar = {
      TopAppBar(
        title = { Text("App Icon Studio", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    LazyVerticalGrid(
      columns = GridCells.Fixed(2),
      modifier =
        Modifier.fillMaxSize()
          .background(MaterialTheme.colorScheme.surface)
          .windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal),
          )
          .padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
          Text(
            text = "Aesthetic Hover Music Editions",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Pick an original launcher icon style curated for Hover Music.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      items(items = icons, key = { it.type.name }) { option ->
        AppIconCard(
          option = option,
          isSelected = appIconType == option.type,
          onClick = { handleIconChange(option.type) },
        )
      }
    }
  }
}

@Immutable
private data class AppIconOption(
  val type: AppIconType,
  val title: String,
  val styleTag: String,
  val description: String,
  val previewRes: Int,
)

@Composable
private fun AppIconCard(
  option: AppIconOption,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(24.dp),
    border =
      if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
          else MaterialTheme.colorScheme.surfaceContainerHigh,
      ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopEnd) {
        Box(
          modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = painterResource(option.previewRes),
            contentDescription = option.title,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)),
          )
        }

        if (isSelected) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier.size(22.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
              )
            }
          }
        }
      }

      Surface(
        color =
          if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        shape = CircleShape,
      ) {
        Text(
          text = option.styleTag,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = option.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = option.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        minLines = 2,
      )
    }
  }
}
