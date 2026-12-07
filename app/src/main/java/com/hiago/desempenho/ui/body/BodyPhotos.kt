package com.hiago.desempenho.ui.body

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Fotos de progresso: copiadas para a pasta "fotos" do app, reduzidas para no máximo 1600 px
 * e já giradas conforme a câmera. Ficam só no celular: não vão para galeria, nuvem nem backup.
 */
object BodyPhotos {
    private const val MAX_SIDE = 1600
    private const val MAX_BYTES = 40_000_000
    private val memory = LruCache<String, ImageBitmap>(24)

    private fun dir(context: Context) = File(context.filesDir, "fotos")
    fun file(context: Context, name: String) = File(dir(context), name)

    /** Arquivo temporário para a câmera escrever, entregue pelo FileProvider. */
    fun cameraUri(context: Context): Uri {
        val f = File(File(context.cacheDir, "camera").apply { mkdirs() }, "foto.jpg")
        if (f.exists()) f.delete()
        return FileProvider.getUriForFile(context, context.packageName + ".fotos", f)
    }

    /** Copia a foto do [uri] para o app e devolve o nome do arquivo (null se não deu). */
    suspend fun import(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(64 * 1024)
                while (out.size() <= MAX_BYTES) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            } ?: return@runCatching null
            if (bytes.isEmpty() || bytes.size > MAX_BYTES) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@runCatching null
            val rotation = runCatching {
                when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
            val scale = (MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)).coerceAtMost(1f)
            val bmp = if (rotation != 0f || scale < 1f) {
                val m = Matrix().apply { postScale(scale, scale); postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
            } else decoded
            val name = UUID.randomUUID().toString() + ".jpg"
            val f = file(context, name)
            f.parentFile?.mkdirs()
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            name
        }.getOrNull()
    }

    /** Foto reduzida para caber em [maxSide] px (cache em memória). */
    suspend fun load(context: Context, name: String, maxSide: Int): ImageBitmap? {
        val key = "$name@$maxSide"
        memory.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val f = file(context, name)
                if (!f.exists()) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, bounds)
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()?.also { memory.put(key, it) }
        }
    }

    suspend fun delete(context: Context, name: String) = withContext(Dispatchers.IO) {
        runCatching { file(context, name).delete() }
        memory.snapshot().keys.filter { it.startsWith("$name@") }.forEach { memory.remove(it) }
    }
}
