package com.hiago.desempenho.ui.reading

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hiago.desempenho.data.Book
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Capas dos livros: baixadas uma vez e guardadas em arquivos do app (pasta "capas"), com o nome
 * tirado do endereço. Se o arquivo sumir (backup restaurado em outro celular), baixa de novo.
 */
object Covers {
    private const val MAX_BYTES = 2_000_000
    private val memory = LruCache<String, ImageBitmap>(48)

    private fun dir(context: Context) = File(context.filesDir, "capas")

    private fun name(url: String): String =
        MessageDigest.getInstance("SHA-1").digest(url.toByteArray()).joinToString("") { "%02x".format(it) } + ".jpg"

    fun file(context: Context, url: String) = File(dir(context), name(url))

    private fun download(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 15_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "Desempenho-Android/1.0")
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            val bytes = c.inputStream.use { it.readNBytesCompat(MAX_BYTES + 1) }
            if (bytes.size > MAX_BYTES) error("capa grande demais")
            return bytes
        } finally {
            c.disconnect()
        }
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (out.size() < limit) {
            val n = read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    /** Capa como imagem; com [save], guarda o arquivo no celular. null se não der para baixar. */
    suspend fun load(context: Context, url: String, save: Boolean = true): ImageBitmap? {
        if (url.isBlank()) return null
        memory.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val f = file(context, url)
                val bytes = if (f.exists()) f.readBytes() else download(url).also {
                    if (save) {
                        f.parentFile?.mkdirs()
                        f.writeBytes(it)
                    }
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()?.also { memory.put(url, it) }
        }
    }

    /** Apaga as capas guardadas que nenhum livro usa mais. */
    suspend fun cleanup(context: Context, inUse: Collection<String>) = withContext(Dispatchers.IO) {
        val keep = inUse.filter { it.isNotBlank() }.map(::name).toSet()
        dir(context).listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }
}

/** Imagem da capa a partir do endereço, ou [fallback] enquanto carrega ou se não houver. */
@Composable
fun CoverImage(url: String, height: Int, modifier: Modifier = Modifier, save: Boolean = true, fallback: @Composable () -> Unit) {
    val context = LocalContext.current
    val img by produceState<ImageBitmap?>(null, url) { value = Covers.load(context, url, save) }
    val bmp = img
    if (bmp == null) {
        fallback()
    } else {
        Image(
            bmp,
            contentDescription = "Capa",
            modifier = modifier.size(width = (height * 0.68f).dp, height = height.dp).clip(RoundedCornerShape(4.dp)),
            contentScale = ContentScale.Crop,
        )
    }
}

/** Capa do livro; sem capa, a lombada colorida. */
@Composable
fun BookCover(book: Book, height: Int, modifier: Modifier = Modifier) {
    CoverImage(book.cover, height, modifier) { BookSpine(book.colorIndex, modifier, height) }
}
