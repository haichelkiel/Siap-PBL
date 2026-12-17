package com.example.aplikasiaplikasiusulanmahasiswav.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.util.LruCache
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.aplikasiaplikasiusulanmahasiswav.R
import com.example.aplikasiaplikasiusulanmahasiswav.model.User
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min

/**
 * Utilitas pengolahan foto profil SIAP-PBL:
 * - Koreksi rotasi EXIF (native API 24+)
 * - Resize maksimal 512x512 & kompresi JPEG < 150 KB (< 200.000 karakter Base64)
 * - Avatar inisial nama bila belum ada foto
 * - Cache memori (LruCache) + cache file lokal di cacheDir/avatars
 */
object AvatarManager {

    private const val MAX_DIMENSION_PX = 512
    private const val MAX_JPEG_BYTES = 140 * 1024 // ~191k Base64 chars (< 200k Firestore rule limit & < 150 KB)
    private const val MAX_BASE64_CHARS = 195_000

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    private val memoryCache: LruCache<String, Bitmap> by lazy {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        val cacheKb = (maxKb / 16).coerceIn(2048, 8192)
        object : LruCache<String, Bitmap>(cacheKb) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
        }
    }

    fun createTempCameraUri(context: Context): Uri {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        // Bersihkan tangkapan lama agar cache tetap ringkas
        cameraDir.listFiles()?.forEach { it.delete() }
        val file = File(cameraDir, "profile_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun decodeWithExifCorrection(context: Context, uri: Uri, maxInputDim: Int = 1600): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val maxSide = max(bounds.outWidth, bounds.outHeight)
        while (maxSide / sampleSize > maxInputDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return decoded
        }

        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) {
            decoded.recycle()
        }
        return rotated
    }

    /**
     * Resize maksimal 512x512 dan kompres JPEG sampai di bawah 150 KB
     * serta di bawah batas 200.000 karakter Base64 di Firestore.
     */
    fun compressToBase64(bitmap: Bitmap): String? {
        var current = ensureMaxDimension(bitmap, MAX_DIMENSION_PX)
        val out = ByteArrayOutputStream()

        var sideLimit = MAX_DIMENSION_PX
        repeat(3) {
            var quality = 88
            while (quality >= 40) {
                out.reset()
                current.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val bytes = out.toByteArray()
                if (bytes.size <= MAX_JPEG_BYTES) {
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    if (encoded.length < MAX_BASE64_CHARS) {
                        if (current !== bitmap) current.recycle()
                        return encoded
                    }
                }
                quality -= 8
            }
            sideLimit = (sideLimit * 3) / 4
            val smaller = ensureMaxDimension(current, sideLimit)
            if (current !== bitmap && current !== smaller) current.recycle()
            current = smaller
        }

        if (current !== bitmap) current.recycle()
        return null
    }

    private fun ensureMaxDimension(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxDim) return source
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    fun bindAvatar(imageView: ImageView, user: User) {
        val base64 = user.photoBase64
        if (base64.isNullOrBlank()) {
            imageView.tag = null
            imageView.setImageDrawable(createInitialsDrawable(imageView.context, user.name))
            return
        }

        val cacheKey = "${user.id}_${base64.hashCode()}"
        imageView.tag = cacheKey

        memoryCache.get(cacheKey)?.let { cached ->
            imageView.setImageBitmap(cached)
            return
        }

        // Tampilkan inisial terlebih dahulu sambil decode / baca disk cache di background
        imageView.setImageDrawable(createInitialsDrawable(imageView.context, user.name))
        val appContext = imageView.context.applicationContext

        executor.execute {
            val bitmap = loadFromDiskCache(appContext, cacheKey)
                ?: decodeBase64AndSaveDisk(appContext, user.id, cacheKey, base64)

            if (bitmap != null) {
                memoryCache.put(cacheKey, bitmap)
                mainHandler.post {
                    if (imageView.tag == cacheKey) {
                        imageView.setImageBitmap(bitmap)
                    }
                }
            }
        }
    }

    fun cacheAndEvictOld(context: Context, userId: String, base64: String?, bitmap: Bitmap?) {
        val avatarsDir = File(context.applicationContext.cacheDir, "avatars")
        if (avatarsDir.exists()) {
            avatarsDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("${safeFileSegment(userId)}_")) {
                    file.delete()
                }
            }
        }
        if (!base64.isNullOrBlank() && bitmap != null) {
            val key = "${userId}_${base64.hashCode()}"
            memoryCache.put(key, bitmap)
            executor.execute {
                saveBitmapToDisk(context.applicationContext, key, bitmap)
            }
        }
    }

    private fun loadFromDiskCache(context: Context, cacheKey: String): Bitmap? {
        val file = File(File(context.cacheDir, "avatars"), "${safeFileSegment(cacheKey)}.jpg")
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun decodeBase64AndSaveDisk(
        context: Context,
        userId: String,
        cacheKey: String,
        base64: String
    ): Bitmap? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            // Bersihkan file cache lama milik user ini
            val dir = File(context.cacheDir, "avatars")
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.name.startsWith("${safeFileSegment(userId)}_")) {
                        file.delete()
                    }
                }
            }
            saveBitmapToDisk(context, cacheKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    private fun saveBitmapToDisk(context: Context, cacheKey: String, bitmap: Bitmap) {
        runCatching {
            val dir = File(context.cacheDir, "avatars").apply { mkdirs() }
            val file = File(dir, "${safeFileSegment(cacheKey)}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
        }
    }

    private fun safeFileSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    fun createInitialsDrawable(context: Context, fullName: String, sizePx: Int = 192): Drawable {
        val initials = extractInitials(fullName)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ContextCompat.getColor(context, R.color.pbl_primary)
            style = Paint.Style.FILL
        }
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = sizePx * 0.40f
        }
        val textBoundsOffset = (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(initials, radius, radius - textBoundsOffset, textPaint)

        return BitmapDrawable(context.resources, bitmap)
    }

    private fun extractInitials(name: String): String {
        val parts = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase(Locale.getDefault())
            else -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase(Locale.getDefault())
        }
    }
}
