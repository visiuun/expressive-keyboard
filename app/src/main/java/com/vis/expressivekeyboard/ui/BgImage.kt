package com.vis.expressivekeyboard.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import com.vis.expressivekeyboard.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Keyboard background image: stored in files/kb_bg.jpg, blurred by down/up-scaling (works on every API level). */
object BgImage {
    private fun file(ctx: Context) = File(ctx.filesDir, "kb_bg.jpg")

    /** Copies + downsizes the picked image. Returns true on success. */
    suspend fun import(ctx: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 1080 && bounds.outHeight / (sample * 2) >= 720) sample *= 2
            val bmp = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching false
            file(ctx).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bmp.recycle()
            Prefs.bgImage.value = (System.currentTimeMillis() % Int.MAX_VALUE).toInt().coerceAtLeast(1)
            true
        }.getOrDefault(false)
    }

    fun clear(ctx: Context) {
        file(ctx).delete()
        Prefs.bgImage.value = 0
    }

    fun load(ctx: Context, blur: Float): ImageBitmap? {
        val f = file(ctx)
        if (!f.exists()) return null
        val src = BitmapFactory.decodeFile(f.path) ?: return null
        if (blur <= 0.01f) return src.asImageBitmap()
        // downscale, then a real box blur on the small copy; bilinear upscaling at draw time keeps it smooth
        val factor = 2f + blur * 10f
        val w = (src.width / factor).toInt().coerceAtLeast(4)
        val h = (src.height / factor).toInt().coerceAtLeast(4)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        if (small !== src) src.recycle()
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        val r = (1 + blur * 6f).toInt()
        repeat(3) { boxBlur(px, w, h, r) }
        val out = small.copy(Bitmap.Config.ARGB_8888, true)
        small.recycle()
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out.asImageBitmap()
    }

    private fun boxBlur(px: IntArray, w: Int, h: Int, r: Int) {
        val tmp = IntArray(px.size)
        pass(px, tmp, w, h, r, true)
        pass(tmp, px, w, h, r, false)
    }

    private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        for (l in 0 until lines) {
            for (i in 0 until len) {
                var a = 0; var rr = 0; var g = 0; var b = 0; var n = 0
                for (k in -r..r) {
                    val j = (i + k).coerceIn(0, len - 1)
                    val c = if (horizontal) src[l * w + j] else src[j * w + l]
                    a += c ushr 24; rr += (c shr 16) and 255; g += (c shr 8) and 255; b += c and 255; n++
                }
                val idx = if (horizontal) l * w + i else i * w + l
                dst[idx] = ((a / n) shl 24) or ((rr / n) shl 16) or ((g / n) shl 8) or (b / n)
            }
        }
    }
}

/** Draws the background image (with dim + saturation) behind the keyboard, if one is set. */
@Composable
fun Modifier.keyboardBackground(base: Color): Modifier {
    val ctx = LocalContext.current
    val ver = Prefs.bgImage.value
    val blur = Prefs.bgBlur.value
    var img by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(ver, blur) {
        img = if (ver == 0) null else withContext(Dispatchers.IO) { runCatching { BgImage.load(ctx, blur) }.getOrNull() }
    }
    val bmp = img
    if (ver == 0 || bmp == null) return this.background(base)
    val sat = Prefs.bgSaturation.value
    val filter = remember(sat) { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(sat) }) }
    val dim = Prefs.bgDim.value
    return this
        .background(base)
        .drawBehind {
            // centre-crop the image into the keyboard bounds; drawing only, never affects layout
            val scale = maxOf(size.width / bmp.width, size.height / bmp.height)
            val sw = (size.width / scale).toInt().coerceAtMost(bmp.width)
            val sh = (size.height / scale).toInt().coerceAtMost(bmp.height)
            drawImage(
                bmp,
                srcOffset = androidx.compose.ui.unit.IntOffset((bmp.width - sw) / 2, (bmp.height - sh) / 2),
                srcSize = androidx.compose.ui.unit.IntSize(sw, sh),
                dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()),
                colorFilter = filter,
                filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
            )
            drawRect(Color.Black.copy(alpha = dim))
        }
}
