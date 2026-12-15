package com.ogrishi.hovermusic.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ogrishi.hovermusic.listentogether.HoverCoupleMood
import com.ogrishi.hovermusic.listentogether.HoverCoupleState
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import com.ogrishi.hovermusic.ui.component.hoverGlassChip
import kotlinx.coroutines.delay

@Composable
fun HoverDuoSanctuaryCard(
  coupleState: HoverCoupleState,
  listenerCount: Int,
  currentTrackTitle: String?,
  onToggleCoupleMode: (Boolean) -> Unit,
  onSendHeartbeat: () -> Unit,
  onSelectMood: (HoverCoupleMood) -> Unit,
  onSendDedication: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val roseAccent = Color(0xFFFA2D48)
  val pulseScale = remember { Animatable(1f) }
  var dedicationInput by rememberSaveable { mutableStateOf("") }
  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(coupleState.lastHeartbeatAtMs) {
    if (coupleState.lastHeartbeatAtMs > 0L) {
      pulseScale.snapTo(1.28f)
      pulseScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
      )
    }
  }

  LaunchedEffect(coupleState.coupleModeEnabled, coupleState.sessionStartedAtMs) {
    if (coupleState.coupleModeEnabled && coupleState.sessionStartedAtMs > 0L) {
      while (true) {
        nowMs = System.currentTimeMillis()
        delay(5_000L)
      }
    }
  }

  val elapsedLabel =
    remember(nowMs, coupleState.sessionStartedAtMs) {
      if (coupleState.sessionStartedAtMs <= 0L) {
        "Just started"
      } else {
        val mins = ((nowMs - coupleState.sessionStartedAtMs).coerceAtLeast(0L) / 60_000L)
        if (mins < 60L) "${mins.coerceAtLeast(1L)}m together" else "${mins / 60L}h ${mins % 60L}m"
      }
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .hoverFrostedGlass(
          shape = RoundedCornerShape(24.dp),
          elevated = true,
          accentTint = if (coupleState.coupleModeEnabled) roseAccent else Color.Unspecified,
        ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(38.dp)
                .scale(pulseScale.value)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    colors = listOf(roseAccent.copy(alpha = 0.28f), Color(0xFFBF5AF2).copy(alpha = 0.22f)),
                  ),
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector =
                if (coupleState.coupleModeEnabled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = null,
              tint = if (coupleState.coupleModeEnabled) roseAccent else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
          Column {
            Text(
              text = "Duo Sanctuary",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                if (coupleState.coupleModeEnabled) {
                  "$elapsedLabel • ${coupleState.syncedTracksCount} synced • $listenerCount connected"
                } else {
                  "Private heartbeat, synced mood & song dedications"
                },
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Switch(
          checked = coupleState.coupleModeEnabled,
          onCheckedChange = onToggleCoupleMode,
          colors =
            SwitchDefaults.colors(
              checkedThumbColor = Color.White,
              checkedTrackColor = roseAccent,
            ),
        )
      }

      AnimatedVisibility(
        visible = coupleState.coupleModeEnabled,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Button(
              onClick = onSendHeartbeat,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = roseAccent,
                  contentColor = Color.White,
                ),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f).height(44.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                modifier = Modifier.size(18.dp).scale(pulseScale.value),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text =
                  if (coupleState.heartbeatCount > 0) "Pulse (${coupleState.heartbeatCount})"
                  else "Send Heartbeat",
                fontWeight = FontWeight.SemiBold,
              )
            }

            if (coupleState.partnerMood != null) {
              Surface(
                color = Color.Transparent,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.hoverGlassChip(selected = true, accentTint = roseAccent),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = roseAccent,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = coupleState.partnerMood.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          if (!coupleState.lastHeartbeatFrom.isNullOrBlank()) {
            Text(
              text = "Last pulse from ${coupleState.lastHeartbeatFrom}",
              style = MaterialTheme.typography.labelSmall,
              color = roseAccent.copy(alpha = 0.92f),
              fontWeight = FontWeight.Medium,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HoverCoupleMood.entries.forEach { mood ->
              val isSelected = coupleState.partnerMood == mood
              Box(
                modifier =
                  Modifier.hoverGlassChip(selected = isSelected, accentTint = roseAccent)
                    .clickable { onSelectMood(mood) }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
              ) {
                Text(
                  text = mood.label,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  color =
                    if (isSelected) Color.White
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                )
              }
            }
          }

          if (!coupleState.dedicationNote.isNullOrBlank()) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .hoverFrostedGlass(
                    shape = RoundedCornerShape(16.dp),
                    elevated = false,
                    accentTint = roseAccent,
                  )
                  .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text =
                    buildString {
                      append("Pinned note")
                      if (!coupleState.dedicationAuthor.isNullOrBlank()) {
                        append(" • ${coupleState.dedicationAuthor}")
                      }
                      if (!currentTrackTitle.isNullOrBlank()) {
                        append(" • $currentTrackTitle")
                      }
                    },
                  style = MaterialTheme.typography.labelSmall,
                  color = roseAccent,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = coupleState.dedicationNote,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = dedicationInput,
              onValueChange = { dedicationInput = it.take(120) },
              placeholder = { Text("Dedicate a short note for this song...", maxLines = 1) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions =
                KeyboardActions(
                  onSend = {
                    val trimmed = dedicationInput.trim()
                    if (trimmed.isNotEmpty()) {
                      onSendDedication(trimmed)
                      dedicationInput = ""
                    }
                  },
                ),
              shape = RoundedCornerShape(14.dp),
              colors =
                OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = roseAccent,
                  unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                ),
              modifier = Modifier.weight(1f),
            )
            Surface(
              onClick = {
                val trimmed = dedicationInput.trim()
                if (trimmed.isNotEmpty()) {
                  onSendDedication(trimmed)
                  dedicationInput = ""
                }
              },
              color = Color.Transparent,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(50.dp).hoverGlassChip(selected = dedicationInput.isNotBlank(), accentTint = roseAccent),
            ) {
              Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                Text(
                  text = "Pin",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }
    }
  }
}
