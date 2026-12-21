package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupPartsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val day = LocalDate.of(2026, 12, 21)
    private val d = day.toEpochDay()

    private fun roundTrip(settings: Map<String, Any>?, photos: List<BodyPhoto> = emptyList()): Backup.Content = Backup.fromJson(
        Backup.toJson(
            Backup.Content(
                listOf(Area(id = 5, name = "Mente", icon = "📚", colorIndex = 0)),
                listOf(Item(id = 7, name = "Água", createdDay = d), Item(id = 9, areaId = 5, name = "Leitura", createdDay = d)),
                emptyList(), emptyList(), settings = settings, photos = photos,
            ),
            day,
        ),
    )

    @Test fun ajustesVoltamComOTipoCerto() {
        val s = mapOf("tema" to "Dark", "silencio" to false, "acorda" to 390, "nascimento" to 9000L, "renda_mensal" to 3500f)
        assertEquals(s, roundTrip(s).settings)
        assertNull(roundTrip(null).settings)
    }

    @Test fun escolhaDeItemAcompanhaOIdNovo() {
        // Leitura era 9 e vira 2; Mente era 5 e vira 1
        val s = roundTrip(mapOf("conta_leitura" to 9L, "conta_respiracao" to 0L, "foco_item_area_5" to 9L, "foco_item_area_77" to 9L)).settings
        assertEquals(mapOf("conta_leitura" to 2L, "conta_respiracao" to 0L, "foco_item_area_1" to 2L), s)
        assertEquals(emptyMap<String, Any>(), roundTrip(mapOf("conta_leitura" to 99L)).settings)
    }

    @Test fun pinEValoresInvalidosFicamDeFora() {
        val s = roundTrip(mapOf("bloqueio_pin" to "sal:hash", "backup_auto" to "content://x", "acorda" to 5000, "lembrete_agua_cada" to 0)).settings
        assertEquals(emptyMap<String, Any>(), s)
    }

    @Test fun zipLevaDadosEFotos() {
        val photo = File(tmp.newFolder("fotos"), "abc-1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val out = ByteArrayOutputStream()
        BackupFile.write(out, """{"a":"ç"}""", listOf(photo, File("sumiu.jpg")))
        val dir = File(tmp.root, "restaurar")
        assertEquals("""{"a":"ç"}""", BackupFile.read(out.toByteArray().inputStream(), dir))
        assertEquals(listOf<Byte>(1, 2, 3), File(dir, "abc-1.jpg").readBytes().toList())
        // o .json de antes continua valendo
        assertEquals("{}", BackupFile.read("{}".byteInputStream(), dir))
    }

    @Test fun zipNaoEscreveForaDaPasta() {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            z.putNextEntry(ZipEntry("fotos/../fora.jpg")); z.write(1); z.closeEntry()
        }
        assertThrows(IllegalArgumentException::class.java) { BackupFile.read(out.toByteArray().inputStream(), File(tmp.root, "restaurar")) }
        assertFalse(File(tmp.root, "fora.jpg").exists())
    }

    @Test fun fotosRegistradasNoBackup() {
        val c = roundTrip(null, listOf(BodyPhoto(id = 4, day = d, file = "abc-1.jpg", note = "frente"), BodyPhoto(id = 6, day = d, file = "../x.jpg")))
        assertEquals(listOf(BodyPhoto(id = 1, day = d, file = "abc-1.jpg", note = "frente")), c.photos)
        assertTrue(roundTrip(null).photos.isEmpty())
    }
}
