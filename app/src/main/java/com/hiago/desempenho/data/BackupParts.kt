package com.hiago.desempenho.data

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Ajustes que vão no backup. Só entra o que está nesta lista: o PIN, os cronômetros em andamento
 * e o endereço do arquivo de backup ficam de fora de propósito.
 */
object BackupSettings {
    private val texts = setOf("tema", "destaque", "frase_mistura")
    private val flags = setOf(
        "hoje_por_area", "estante_lombadas", "so_o_que_falta", "silencio", "lembrete_assinaturas", "avisos_dinheiro",
        "lembrete_habitos", "lembrete_leitura", "lembrete_manha", "lembrete_agua", "lembrete_sono", "lembrete_jejum", "corpo_em_hoje",
    )
    private const val LAST_MINUTE = 24 * 60 - 1
    private val ints = mapOf(
        "acorda" to 0..LAST_MINUTE, "dorme" to 0..LAST_MINUTE,
        "lembrete_habitos_hora" to 0..LAST_MINUTE, "lembrete_leitura_hora" to 0..LAST_MINUTE, "lembrete_manha_hora" to 0..LAST_MINUTE,
        "lembrete_agua_de" to 0..LAST_MINUTE, "lembrete_agua_ate" to 0..LAST_MINUTE, "lembrete_sono_hora" to 0..LAST_MINUTE,
        "lembrete_agua_cada" to 15..LAST_MINUTE, "foco_padrao" to 1..600, "pausa_padrao" to 1..600,
    )
    private val decimals = setOf("meta_poupar", "meta_aporte", "meta_parcelados", "renda_mensal")
    private const val BIRTH = "nascimento"

    /** "Onde conta": guardam o id de um item (0 = não contar). */
    private const val COUNT = "conta_"
    private const val FOCUS = "foco_item_area_"

    fun isItemChoice(key: String) = key.startsWith(COUNT) || key.startsWith(FOCUS)
    fun accepts(key: String) = key in texts || key in flags || key in ints || key in decimals || key == BIRTH || isItemChoice(key)

    /** Lê os ajustes; as escolhas de item passam para os ids novos, e as que apontam para nada saem. */
    fun read(o: JSONObject, areaIds: Map<Long, Long>, itemIds: Map<Long, Long>): Map<String, Any> {
        val out = mutableMapOf<String, Any>()
        fun item(v: Any): Long? = (v as? Number)?.toLong()?.let { if (it == 0L) 0L else itemIds[it] }
        for (key in o.keys()) {
            val v = o.get(key)
            when {
                key in texts -> (v as? String)?.let { out[key] = it }
                key in flags -> (v as? Boolean)?.let { out[key] = it }
                key in ints -> (v as? Number)?.toInt()?.takeIf { it in ints.getValue(key) }?.let { out[key] = it }
                key in decimals -> (v as? Number)?.toFloat()?.takeIf { it.isFinite() && it >= 0 }?.let { out[key] = it }
                key == BIRTH -> (v as? Number)?.let { out[key] = it.toLong() }
                key.startsWith(COUNT) -> item(v)?.let { out[key] = it }
                key.startsWith(FOCUS) -> {
                    val area = key.removePrefix(FOCUS).toLongOrNull()?.let { areaIds[it] } ?: continue
                    item(v)?.let { out[FOCUS + area] = it }
                }
            }
        }
        return out
    }
}

/** Arquivo do backup: um .zip com "dados.json" e, se a pessoa quiser, a pasta "fotos". Lê também o .json puro de antes. */
object BackupFile {
    private const val DATA = "dados.json"
    private const val PHOTOS = "fotos/"
    private val photoName = Regex("[A-Za-z0-9-]+\\.jpg")

    fun isPhotoName(name: String) = photoName.matches(name)

    fun write(out: OutputStream, json: String, photos: List<File>) {
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(DATA))
            zip.write(json.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            photos.filter { it.isFile && isPhotoName(it.name) }.distinctBy { it.name }.forEach { f ->
                zip.putNextEntry(ZipEntry(PHOTOS + f.name))
                f.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Devolve o JSON e deixa as fotos em [photoDir], sem mexer nas que estão no app. */
    fun read(input: InputStream, photoDir: File): String {
        val stream = BufferedInputStream(input)
        stream.mark(4)
        val isZip = stream.read() == 'P'.code && stream.read() == 'K'.code
        stream.reset()
        if (!isZip) return stream.readBytes().toString(Charsets.UTF_8)
        var json: String? = null
        ZipInputStream(stream).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                val name = e.name.removePrefix(PHOTOS)
                if (e.name == DATA) {
                    json = zip.readBytes().toString(Charsets.UTF_8)
                } else if (e.name.startsWith(PHOTOS) && isPhotoName(name)) {
                    photoDir.mkdirs()
                    File(photoDir, name).outputStream().use { zip.copyTo(it) }
                }
            }
        }
        return json ?: throw IllegalArgumentException(Backup.NOT_A_BACKUP)
    }
}
