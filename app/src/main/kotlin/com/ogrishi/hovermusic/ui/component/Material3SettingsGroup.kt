package com.ogrishi.hovermusic.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ogrishi.hovermusic.ui.utils.scrollToOnHighlight

@Composable
fun Material3SettingsGroup(
  title: String? = null,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
  items: List<Material3SettingsItem>,
) {
  if (items.isEmpty()) return

  Column(modifier = Modifier.fillMaxWidth()) {
    title?.let {
      Text(
        text = it.uppercase(),
        style =
          MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
          ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
          Modifier.padding(
            bottom = if (compact) 6.dp else 8.dp,
            top = if (compact) 4.dp else 6.dp,
            start = 14.dp,
          ),
      )
    }

    val containerShape = RoundedCornerShape(20.dp)
    val hasHighlight = items.any { it.isHighlighted }
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .hoverFrostedGlass(
            shape = containerShape,
            elevated = hasHighlight,
          ),
    ) {
      items.forEachIndexed { index, item ->
        Material3SettingsItemRow(item = item, compact = compact, scrollState = scrollState)
        if (index < items.lastIndex) {
          HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
            modifier = Modifier.padding(start = if (item.icon != null || item.customIcon != null) 66.dp else 18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun Material3SettingsItemRow(
  item: Material3SettingsItem,
  compact: Boolean = false,
  scrollState: ScrollState? = null,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .then(
          if (item.isHighlighted) {
            Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
          } else {
            Modifier
          },
        )
        .clickable(
          enabled = item.enabled && item.onClick != null,
          onClick = { item.onClick?.invoke() },
        )
        .then(
          if (scrollState != null) Modifier.scrollToOnHighlight(scrollState, item.isHighlighted)
          else Modifier,
        )
        .padding(
          horizontal = if (compact) 14.dp else 16.dp,
          vertical = if (compact) 10.dp else 13.dp,
        ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val badgeSize = if (compact) 30.dp else 34.dp
    val badgeRadius = if (compact) 8.dp else 9.dp

    if (item.customIcon != null) {
      Box(
        modifier =
          Modifier.size(badgeSize)
            .clip(item.iconShape ?: RoundedCornerShape(badgeRadius))
            .background(
              if (item.iconBadgeColor.isSpecified) item.iconBadgeColor
              else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f),
            ),
        contentAlignment = Alignment.Center,
      ) {
        item.customIcon.invoke()
      }
      Spacer(modifier = Modifier.width(if (compact) 12.dp else 14.dp))
    } else {
      item.icon?.let { icon ->
        val badgeBg =
          when {
            item.iconBadgeColor.isSpecified -> item.iconBadgeColor
            item.isHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
          }
        val iconTint =
          when {
            !item.enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            item.iconBadgeColor.isSpecified || item.isHighlighted -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
          }

        Box(
          modifier =
            Modifier.size(badgeSize)
              .clip(item.iconShape ?: RoundedCornerShape(badgeRadius)),
          contentAlignment = Alignment.Center,
        ) {
          if (item.showBadge) {
            BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.error) }) {
              if (item.tintIcon) {
                Box(
                  modifier = Modifier.size(badgeSize).clip(RoundedCornerShape(badgeRadius)).background(badgeBg),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painter = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(if (compact) 17.dp else 19.dp),
                  )
                }
              } else {
                Image(
                  painter = icon,
                  contentDescription = null,
                  modifier = Modifier.size(badgeSize).clip(RoundedCornerShape(badgeRadius)),
                  contentScale = ContentScale.Crop,
                )
              }
            }
          } else if (item.tintIcon) {
            Box(
              modifier = Modifier.size(badgeSize).clip(RoundedCornerShape(badgeRadius)).background(badgeBg),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(if (compact) 17.dp else 19.dp),
              )
            }
          } else {
            Image(
              painter = icon,
              contentDescription = null,
              modifier = Modifier.size(badgeSize).clip(RoundedCornerShape(badgeRadius)),
              contentScale = ContentScale.Crop,
            )
          }
        }

        Spacer(modifier = Modifier.width(if (compact) 12.dp else 14.dp))
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      ProvideTextStyle(
        MaterialTheme.typography.titleMedium.copy(
          fontWeight = FontWeight.Medium,
          fontSize = 15.sp,
          color =
            if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            else MaterialTheme.colorScheme.onSurface,
        ),
      ) {
        item.title()
      }

      item.description?.let { desc ->
        Spacer(modifier = Modifier.height(1.dp))
        ProvideTextStyle(
          MaterialTheme.typography.bodySmall.copy(
            fontSize = 12.5.sp,
            color =
              if (!item.enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
              else MaterialTheme.colorScheme.onSurfaceVariant,
          ),
        ) {
          desc()
        }
      }
    }

    if (item.trailingContent != null) {
      Spacer(modifier = Modifier.width(8.dp))
      item.trailingContent.invoke()
    } else if (item.onClick != null && item.enabled) {
      Spacer(modifier = Modifier.width(8.dp))
      Icon(
        painter = androidx.compose.ui.res.painterResource(com.ogrishi.hovermusic.R.drawable.arrow_forward),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.size(15.dp),
      )
    }
  }
}

data class Material3SettingsItem(
  val icon: Painter? = null,
  val customIcon: (@Composable () -> Unit)? = null,
  val title: @Composable () -> Unit,
  val description: (@Composable () -> Unit)? = null,
  val trailingContent: (@Composable () -> Unit)? = null,
  val showBadge: Boolean = false,
  val isHighlighted: Boolean = false,
  val tintIcon: Boolean = true,
  val iconShape: Shape? = null,
  val enabled: Boolean = true,
  val iconBadgeColor: Color = Color.Unspecified,
  val onClick: (() -> Unit)? = null,
)
