package com.ogrishi.hovermusic.supabase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass

@Composable
fun HoverBroadcastDialog(
  broadcast: AppBroadcastDto,
  onDismiss: () -> Unit,
) {
  val uriHandler = LocalUriHandler.current

  val (badgeLabel, badgeColor, badgeIcon) =
    when (broadcast.kind.lowercase()) {
      "update" -> Triple("APP UPDATE", Color(0xFF0A84FF), Icons.Rounded.NewReleases)
      "feature" -> Triple("NEW FEATURE", Color(0xFFBF5AF2), Icons.Rounded.AutoAwesome)
      "alert" -> Triple("IMPORTANT ALERT", Color(0xFFFF453A), Icons.Rounded.WarningAmber)
      "event" -> Triple("LIVE EVENT", Color(0xFF30D158), Icons.Rounded.Celebration)
      else -> Triple("ANNOUNCEMENT", Color(0xFFFF375F), Icons.Rounded.Campaign)
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true),
      shape = RoundedCornerShape(28.dp),
      color = Color.Transparent,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    badgeColor.copy(alpha = 0.14f),
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                  ),
              ),
            ),
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(20.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              shape = CircleShape,
              color = badgeColor.copy(alpha = 0.18f),
              border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.35f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = badgeIcon,
                  contentDescription = null,
                  tint = badgeColor,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = badgeLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                  color = badgeColor,
                )
              }
            }

            IconButton(
              onClick = onDismiss,
              modifier = Modifier.size(32.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss broadcast",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }

          if (!broadcast.imageUrl.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            AsyncImage(
              model = broadcast.imageUrl,
              contentDescription = broadcast.title,
              contentScale = ContentScale.Crop,
              modifier =
                Modifier.fillMaxWidth()
                  .heightIn(max = 170.dp)
                  .clip(RoundedCornerShape(18.dp)),
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          Text(
            text = broadcast.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = broadcast.message,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 21.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (broadcast.createdBy.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Broadcast from ${broadcast.createdBy}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.height(18.dp))

          val hasAction = !broadcast.actionLabel.isNullOrBlank() && !broadcast.actionUrl.isNullOrBlank()
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (hasAction) {
              OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp),
              ) {
                Text("Dismiss", maxLines = 1)
              }
              Button(
                onClick = {
                  val url = broadcast.actionUrl.orEmpty().trim()
                  if (url.isNotEmpty()) {
                    runCatching { uriHandler.openUri(url) }
                  }
                  onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = badgeColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1.25f).height(46.dp),
              ) {
                Text(
                  text = broadcast.actionLabel.orEmpty(),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.Rounded.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
            } else {
              Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = badgeColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp),
              ) {
                Text("Got it", fontWeight = FontWeight.SemiBold)
              }
            }
          }
        }
      }
    }
  }
}
