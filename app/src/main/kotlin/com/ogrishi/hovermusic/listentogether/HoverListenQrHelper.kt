package com.ogrishi.hovermusic.listentogether

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URI

/**
 * Generates and parses Listen Together room QR codes and invite URLs cleanly across
 * Hover Music (`hovermusic.space`, `hovermusic://listen`, and bare room codes).
 */
object HoverListenQrHelper {
  private val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{6,12}$")

  fun encodeRoomQrUrl(roomCode: String): String {
    val normalized = roomCode.trim().uppercase()
    return "https://hovermusic.space/listen?code=$normalized"
  }

  fun extractRoomCode(rawInput: String?): String? {
    val trimmed = rawInput?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (ROOM_CODE_REGEX.matches(trimmed.uppercase())) {
      return trimmed.uppercase()
    }
    val candidate =
      runCatching {
        val uri = URI(trimmed)
        val query = uri.rawQuery.orEmpty()
        val queryParams =
          query.split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null
            else part.substring(0, idx).lowercase() to java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8")
          }.toMap()
        queryParams["code"]
          ?: queryParams["room"]
          ?: uri.path?.trim('/')?.split('/')?.lastOrNull()?.takeUnless {
            it.equals("listen", ignoreCase = true)
          }
      }.getOrNull()

    return candidate?.trim()?.uppercase()?.takeIf { ROOM_CODE_REGEX.matches(it) }
  }

  fun generateQrBitmap(payload: String, sizePx: Int = 560): Bitmap {
    val hints =
      mapOf(
        com.google.zxing.EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        com.google.zxing.EncodeHintType.MARGIN to 2,
      )
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val width = matrix.width
    val height = matrix.height
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val rowOffset = y * width
      for (x in 0 until width) {
        pixels[rowOffset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
      }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
      setPixels(pixels, 0, width, 0, 0, width, height)
    }
  }

  fun decodeQrFromYuvPlane(
    yPlaneData: ByteArray,
    width: Int,
    height: Int,
  ): String? {
    if (width <= 0 || height <= 0 || yPlaneData.isEmpty()) return null
    return runCatching {
      val source =
        PlanarYUVLuminanceSource(
          yPlaneData,
          width,
          height,
          0,
          0,
          width,
          height,
          false,
        )
      decodeLuminanceSource(source)
    }.getOrNull()
  }

  fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val maxSide = 1024
    val scale = minOf(1f, maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1))
    val target =
      if (scale < 1f) {
        Bitmap.createScaledBitmap(
          bitmap,
          (bitmap.width * scale).toInt().coerceAtLeast(1),
          (bitmap.height * scale).toInt().coerceAtLeast(1),
          true,
        )
      } else {
        bitmap
      }
    val w = target.width
    val h = target.height
    val pixels = IntArray(w * h)
    target.getPixels(pixels, 0, w, 0, 0, w, h)
    if (target !== bitmap) target.recycle()

    return runCatching {
      decodeLuminanceSource(RGBLuminanceSource(w, h, pixels))
    }.getOrNull()
  }

  private fun decodeLuminanceSource(source: com.google.zxing.LuminanceSource): String? {
    val reader =
      MultiFormatReader().apply {
        setHints(
          mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true,
          ),
        )
      }
    return runCatching {
      reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    }.getOrNull()
      ?: runCatching {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(source.invert()))).text
      }.getOrNull()
  }
}
