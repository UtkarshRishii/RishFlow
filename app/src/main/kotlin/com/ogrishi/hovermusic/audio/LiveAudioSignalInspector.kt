package com.ogrishi.hovermusic.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ogrishi.hovermusic.db.entities.FormatEntity
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import java.util.Locale

data class AudioOutputRoute(
  val name: String,
  val transportLabel: String,
  val maxSampleRateHz: Int?,
  val icon: ImageVector,
)

object LiveAudioSignalInspector {
  fun resolveOutputRoute(context: Context): AudioOutputRoute {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val outputs = runCatching { audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty() }.getOrNull().orEmpty()

    val preferred =
      outputs.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
          it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
          (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
      }
        ?: outputs.firstOrNull {
          it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
        ?: outputs.firstOrNull {
          it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
        }
        ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

    if (preferred == null) {
      return AudioOutputRoute("Device Speaker", "Internal Output", 48_000, Icons.Rounded.Speaker)
    }

    val productName =
      preferred.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: "Audio Output"
    val maxRate = preferred.sampleRates?.maxOrNull()

    return when (preferred.type) {
      AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
      AudioDeviceInfo.TYPE_BLUETOOTH_SCO ->
        AudioOutputRoute(productName, "Bluetooth Wireless", maxRate, Icons.Rounded.BluetoothAudio)
      AudioDeviceInfo.TYPE_USB_DEVICE,
      AudioDeviceInfo.TYPE_USB_HEADSET ->
        AudioOutputRoute(productName, "USB Digital Audio", maxRate, Icons.Rounded.Usb)
      AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
      AudioDeviceInfo.TYPE_WIRED_HEADSET ->
        AudioOutputRoute(productName, "Wired Jack", maxRate, Icons.Rounded.Headphones)
      else -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
          (preferred.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            preferred.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
            preferred.type == AudioDeviceInfo.TYPE_BLE_BROADCAST)
        ) {
          AudioOutputRoute(productName, "LE Audio", maxRate, Icons.Rounded.BluetoothAudio)
        } else {
          AudioOutputRoute("Phone Speaker", "Internal Stereo", maxRate, Icons.Rounded.Speaker)
        }
      }
    }
  }

  fun formatCodecSummary(format: FormatEntity?): String {
    if (format == null) return "Adaptive Audio Stream"
    val rawCodec =
      format.mimeType
        .substringAfter('/')
        .uppercase(Locale.US)
        .let {
          when {
            it.contains("OPUS") -> "OPUS"
            it.contains("MP4A") || it.contains("AAC") -> "AAC"
            it.contains("FLAC") -> "FLAC"
            it.contains("MPEG") -> "MP3"
            else -> it
          }
        }
    val bitrateKbps = format.bitrate?.let { "${(it / 1000).coerceAtLeast(1)} kbps" }
    val sampleKhz =
      format.sampleRate?.let {
        val khz = it / 1000.0
        if (khz == khz.toInt().toDouble()) "${khz.toInt()} kHz"
        else String.format(Locale.US, "%.1f kHz", khz)
      }
    return listOfNotNull(rawCodec, bitrateKbps, sampleKhz).joinToString(" • ")
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoverSignalPathDialog(
  format: FormatEntity?,
  sleepTimerActive: Boolean,
  onSelectSleepMinutes: (Int) -> Unit,
  onClearSleepTimer: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val outputRoute = remember { LiveAudioSignalInspector.resolveOutputRoute(context) }
  val codecSummary = remember(format) { LiveAudioSignalInspector.formatCodecSummary(format) }
  val accent = Color(0xFFFA2D48)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true, accentTint = accent),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = accent)
            Text(
              text = "Live Signal Path",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
          }
        }

        SignalStageRow(
          label = "SOURCE STREAM",
          title = codecSummary,
          subtitle =
            format?.loudnessDb?.let { String.format(Locale.US, "Track loudness: %.1f dB", it) }
              ?: "Lossless / adaptive bitrate managed by Hover engine",
          icon = Icons.Rounded.GraphicEq,
          accent = accent,
        )

        SignalStageRow(
          label = "ACTIVE OUTPUT",
          title = outputRoute.name,
          subtitle =
            buildString {
              append(outputRoute.transportLabel)
              outputRoute.maxSampleRateHz?.let { rate ->
                append(" • Up to ${rate / 1000} kHz")
              }
            },
          icon = outputRoute.icon,
          accent = Color(0xFF38BDF8),
        )

        Spacer(modifier = Modifier.height(2.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Bedtime,
            contentDescription = null,
            tint = Color(0xFFBF5AF2),
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "QUICK SLEEP TIMER",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m", -1 to "End of Track").forEach { (mins, label) ->
            FilterChip(
              selected = false,
              onClick = {
                onSelectSleepMinutes(mins)
                onDismiss()
              },
              label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) },
              colors = FilterChipDefaults.filterChipColors(),
            )
          }
          if (sleepTimerActive) {
            FilterChip(
              selected = true,
              onClick = {
                onClearSleepTimer()
                onDismiss()
              },
              label = { Text("Turn Off", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SignalStageRow(
  label: String,
  title: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.16f),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.6.sp,
          color = accent,
        )
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
