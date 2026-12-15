package com.ogrishi.hovermusic.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ogrishi.hovermusic.listentogether.HoverListenQrHelper
import com.ogrishi.hovermusic.ui.component.hoverFrostedGlass
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HoverRoomQrDialog(
  roomCode: String,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val roomUrl = remember(roomCode) { HoverListenQrHelper.encodeRoomQrUrl(roomCode) }
  val qrBitmap =
    remember(roomUrl) {
      runCatching { HoverListenQrHelper.generateQrBitmap(roomUrl, sizePx = 560) }.getOrNull()
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 24.dp)
          .hoverFrostedGlass(
            shape = RoundedCornerShape(28.dp),
            elevated = true,
            accentTint = Color(0xFFFA2D48),
          ),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
            Icon(
              imageVector = Icons.Rounded.QrCode2,
              contentDescription = null,
              tint = Color(0xFFFA2D48),
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "Listen Together QR Pass",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Close")
          }
        }

        if (qrBitmap != null) {
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            modifier = Modifier.size(230.dp),
          ) {
            Image(
              bitmap = qrBitmap.asImageBitmap(),
              contentDescription = "Room QR Code",
              modifier = Modifier.fillMaxSize().padding(14.dp),
            )
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = roomCode.uppercase(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 5.sp,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Friends can scan this QR from Listen Together -> Scan QR to join immediately.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
        }

        Button(
          onClick = {
            val shareIntent =
              Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                  Intent.EXTRA_TEXT,
                  "Join my Hover Music Listen Together room ($roomCode): $roomUrl",
                )
              }
            runCatching {
              context.startActivity(Intent.createChooser(shareIntent, "Share Listen Together Room"))
            }
          },
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFA2D48), contentColor = Color.White),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Share Room Invite Link", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
fun HoverQrScannerDialog(
  onCodeScanned: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val coroutineScope = rememberCoroutineScope()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var torchEnabled by remember { mutableStateOf(false) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  val handledScan = remember { AtomicBoolean(false) }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
      if (!granted) {
        Toast.makeText(context, "Camera permission needed to scan QR codes", Toast.LENGTH_SHORT).show()
      }
    }

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      coroutineScope.launch {
        val code =
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                val raw = HoverListenQrHelper.decodeQrFromBitmap(bmp)
                bmp.recycle()
                HoverListenQrHelper.extractRoomCode(raw)
              }
            }.getOrNull()
          }
        if (code != null) {
          onCodeScanned(code)
        } else {
          Toast.makeText(context, "No valid Listen Together QR found in image", Toast.LENGTH_SHORT).show()
        }
      }
    }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      permissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  DisposableEffect(Unit) {
    onDispose {
      analysisExecutor.shutdownNow()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 20.dp)
          .hoverFrostedGlass(shape = RoundedCornerShape(28.dp), elevated = true),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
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
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = null,
              tint = Color(0xFFFA2D48),
            )
            Text(
              text = "Scan Room QR",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
              IconButton(
                onClick = {
                  val next = !torchEnabled
                  torchEnabled = next
                  boundCamera?.cameraControl?.enableTorch(next)
                },
                modifier = Modifier.size(34.dp),
              ) {
                Icon(
                  imageVector =
                    if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                  contentDescription = "Flashlight",
                )
              }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
          }
        }

        if (hasCameraPermission) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
          ) {
            AndroidView(
              modifier = Modifier.fillMaxSize(),
              factory = { ctx ->
                val previewView =
                  PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                  }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener(
                  {
                    runCatching {
                      val cameraProvider = cameraProviderFuture.get()
                      val preview =
                        Preview.Builder().build().also {
                          it.surfaceProvider = previewView.surfaceProvider
                        }
                      val analyzer =
                        ImageAnalysis.Builder()
                          .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                          .build()
                          .also { analysis ->
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                              try {
                                if (handledScan.get()) return@setAnalyzer
                                val plane = imageProxy.planes.firstOrNull() ?: return@setAnalyzer
                                val buffer = plane.buffer
                                val rowStride = plane.rowStride
                                val w = imageProxy.width
                                val h = imageProxy.height
                                val yBytes =
                                  if (rowStride == w) {
                                    ByteArray(buffer.remaining()).also { buffer.get(it) }
                                  } else {
                                    ByteArray(w * h).also { out ->
                                      val rowBuf = ByteArray(rowStride)
                                      for (row in 0 until h) {
                                        val len = minOf(rowStride, buffer.remaining())
                                        if (len <= 0) break
                                        buffer.get(rowBuf, 0, len)
                                        System.arraycopy(rowBuf, 0, out, row * w, minOf(w, len))
                                      }
                                    }
                                  }
                                val raw = HoverListenQrHelper.decodeQrFromYuvPlane(yBytes, w, h)
                                val parsedCode = HoverListenQrHelper.extractRoomCode(raw)
                                if (parsedCode != null && handledScan.compareAndSet(false, true)) {
                                  previewView.post { onCodeScanned(parsedCode) }
                                }
                              } finally {
                                imageProxy.close()
                              }
                            }
                          }
                      cameraProvider.unbindAll()
                      boundCamera =
                        cameraProvider.bindToLifecycle(
                          lifecycleOwner,
                          CameraSelector.DEFAULT_BACK_CAMERA,
                          preview,
                          analyzer,
                        )
                    }
                  },
                  ContextCompat.getMainExecutor(ctx),
                )
                previewView
              },
            )

            // Minimalist crisp viewfinder reticle
            Box(
              modifier =
                Modifier.size(190.dp)
                  .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(24.dp)),
            )
          }
        } else {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(16.dp),
            ) {
              Text(
                text = "Camera access allows scanning friend QR passes live.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
              )
              Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                shape = CircleShape,
              ) {
                Text("Allow Camera")
              }
            }
          }
        }

        OutlinedButton(
          onClick = {
            galleryPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Pick QR Image from Gallery", fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
