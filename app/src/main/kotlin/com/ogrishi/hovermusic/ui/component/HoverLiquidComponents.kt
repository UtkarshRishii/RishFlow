package com.ogrishi.hovermusic.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ogrishi.hovermusic.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val HoverCrimson = Color(0xFFFA2D48)
private val HoverViolet = Color(0xFF8B5CF6)
private val HoverCyan = Color(0xFF38BDF8)

/**
 * Custom Liquid Glass circular progress indicator (determinate when [progress] is non-null, or a
 * silky sweep-gradient ring when indeterminate).
 */
@Composable
fun HoverLiquidProgressRing(
  modifier: Modifier = Modifier,
  progress: Float? = null,
  size: Dp = 36.dp,
  strokeWidth: Dp = 3.5.dp,
  accentColor: Color = HoverCrimson,
) {
  val infinite = rememberInfiniteTransition(label = "hoverLiquidRing")
  val rotation by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
      label = "ringRotation",
    )
  val animatedProgress by
    animateFloatAsState(
      targetValue = (progress ?: 0f).coerceIn(0f, 1f),
      animationSpec = spring(stiffness = 420f, dampingRatio = 0.85f),
      label = "ringProgress",
    )

  Canvas(modifier = modifier.size(size)) {
    val strokePx = strokeWidth.toPx()
    val inset = strokePx / 2f
    val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
    val topLeft = Offset(inset, inset)

    // Subtle frosted glass track
    drawArc(
      color = Color.White.copy(alpha = 0.14f),
      startAngle = 0f,
      sweepAngle = 360f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokePx, cap = StrokeCap.Round),
    )

    val sweepBrush =
      Brush.sweepGradient(
        colors = listOf(accentColor, HoverViolet, HoverCyan, accentColor),
      )

    if (progress != null) {
      drawArc(
        brush = sweepBrush,
        startAngle = -90f,
        sweepAngle = 360f * animatedProgress,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    } else {
      drawArc(
        brush = sweepBrush,
        startAngle = rotation - 90f,
        sweepAngle = 225f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
  }
}

/**
 * Smooth bottom black fade gradient anchored behind the floating mini-player and dock so
 * scrollable feed items transition cleanly into deep obsidian without harsh cutoffs.
 */
@Composable
fun HoverBottomBlackFadeOverlay(
  modifier: Modifier = Modifier,
  height: Dp = 112.dp,
  fadeColor: Color = Color.Black,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(height)
        .background(
          Brush.verticalGradient(
            0.0f to fadeColor.copy(alpha = 0.0f),
            0.45f to fadeColor.copy(alpha = 0.48f),
            0.82f to fadeColor.copy(alpha = 0.84f),
            1.0f to fadeColor.copy(alpha = 0.96f),
          ),
        ),
  )
}

/**
 * Redesigned Liquid Glass Sleep Timer dialog with continuous glass bar slider, quick presets,
 * liquid progress ring preview, and unclipped full-pill "End of Current Track" option.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoverSleepTimerDialog(
  initialMinutes: Float = 30f,
  onStartMinutes: (Int) -> Unit,
  onEndOfTrack: () -> Unit,
  onDismiss: () -> Unit,
) {
  var minutes by remember { mutableFloatStateOf(initialMinutes.coerceIn(5f, 120f)) }
  var trackWidthPx by remember { mutableFloatStateOf(1f) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 24.dp)
          .hoverFrostedGlass(
            shape = RoundedCornerShape(30.dp),
            elevated = true,
            accentTint = HoverCrimson,
          ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          HoverLiquidProgressRing(
            progress = minutes / 120f,
            size = 64.dp,
            strokeWidth = 4.dp,
            accentColor = HoverCrimson,
          )
          Icon(
            imageVector = Icons.Rounded.Bedtime,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(24.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "Sleep Timer",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "${minutes.roundToInt()} minutes",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = HoverCrimson,
          )
        }

        // Smooth continuous Liquid Glass capsule slider (zero dotted ticks)
        val fraction = ((minutes - 5f) / 115f).coerceIn(0f, 1f)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(28.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.08f))
              .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
              .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                  minutes = (5f + f * 115f).roundToInt().toFloat()
                }
              }
              .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                  change.consume()
                  val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                  minutes = (5f + f * 115f).roundToInt().toFloat()
                }
              },
          contentAlignment = Alignment.CenterStart,
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(fraction.coerceAtLeast(0.06f))
                .height(28.dp)
                .clip(CircleShape)
                .background(
                  Brush.horizontalGradient(
                    listOf(HoverCrimson.copy(alpha = 0.72f), HoverViolet.copy(alpha = 0.78f)),
                  ),
                ),
          )
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          listOf(10, 15, 30, 45, 60, 90).forEach { preset ->
            val selected = minutes.roundToInt() == preset
            Box(
              modifier =
                Modifier.hoverGlassChip(
                    selected = selected,
                    accentTint = HoverCrimson,
                    shape = CircleShape,
                  )
                  .clickable { minutes = preset.toFloat() }
                  .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
              Text(
                text = "${preset}m",
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        OutlinedButton(
          onClick = {
            onEndOfTrack()
            onDismiss()
          },
          shape = CircleShape,
          modifier = Modifier.fillMaxWidth().height(44.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = "End of Current Track",
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TextButton(
            onClick = onDismiss,
            shape = CircleShape,
            modifier = Modifier.weight(1f).height(46.dp),
          ) {
            Text("Cancel", fontWeight = FontWeight.SemiBold)
          }
          Button(
            onClick = {
              onStartMinutes(minutes.roundToInt())
              onDismiss()
            },
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = HoverCrimson, contentColor = Color.White),
            modifier = Modifier.weight(1.4f).height(46.dp),
          ) {
            Text("Start Timer", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

/**
 * Brief animated Obsidian Liquid Glass splash veil during cold app startup (auto-fades in ~650ms).
 */
@Composable
fun HoverSplashVeil(
  visible: Boolean,
  onFinished: () -> Unit,
) {
  var showContent by remember { mutableStateOf(visible) }
  LaunchedEffect(visible) {
    if (visible) {
      delay(650)
      showContent = false
      delay(300)
      onFinished()
    }
  }

  AnimatedVisibility(
    visible = showContent,
    exit = fadeOut(tween(300, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 1.06f),
  ) {
    val logoScale by
      animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.72f),
        label = "splashLogoScale",
      )
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.radialGradient(
              colors =
                listOf(
                  Color(0xFF191224),
                  Color(0xFF0A0B10),
                  Color(0xFF050609),
                ),
            ),
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.graphicsLayer { scaleX = logoScale; scaleY = logoScale },
      ) {
        Surface(
          shape = RoundedCornerShape(30.dp),
          color = Color.Transparent,
          modifier =
            Modifier.size(98.dp)
              .hoverFrostedGlass(
                shape = RoundedCornerShape(30.dp),
                elevated = true,
                accentTint = HoverCrimson,
              ),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Image(
              painter = painterResource(R.drawable.hover_primary_logo),
              contentDescription = "Hover Music",
              modifier = Modifier.size(72.dp).clip(RoundedCornerShape(22.dp)),
            )
          }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "HOVER MUSIC",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 3.sp,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Music, Your Way.",
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.65f),
            letterSpacing = 1.sp,
          )
        }
      }
    }
  }
}
