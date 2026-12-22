package com.hiago.desempenho.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BookLookupTest {
    private val google = """
        {"kind":"books#volumes","totalItems":2,"items":[
          {"volumeInfo":{"title":"Meditações","authors":["Marco Aurélio"],"pageCount":256,
            "industryIdentifiers":[{"type":"ISBN_10","identifier":"8543105757"},{"type":"ISBN_13","identifier":"9788543105758"}],
            "imageLinks":{"smallThumbnail":"http://books.google.com/books/content?id=a&img=1&zoom=5&edge=curl&source=gbs_api",
                          "thumbnail":"http://books.google.com/books/content?id=a&img=1&zoom=1&edge=curl&source=gbs_api"}}},
          {"volumeInfo":{"title":"Hábitos Atômicos","subtitle":"Um método fácil","authors":["James Clear"]}},
          {"volumeInfo":{"authors":["Sem título"]}}
        ]}
    """.trimIndent()

    private val openLibrary = """
        {"numFound":1,"docs":[{"title":"Meditations","author_name":["Marcus Aurelius","Gregory Hays"],
          "number_of_pages_median":254,"cover_i":12345,"isbn":["0812968255","9780812968255"]}]}
    """.trimIndent()

    @Test fun reconheceIsbn() {
        assertEquals("9788543105758", BookLookup.isbnOf("978-85-431-0575-8"))
        assertEquals("080442957X", BookLookup.isbnOf("0-8044-2957-x"))
        assertNull(BookLookup.isbnOf("Meditações"))
        assertNull(BookLookup.isbnOf("12345"))
        assertTrue(BookLookup.googleUrl("978-85-431-0575-8").contains("q=isbn%3A9788543105758"))
        assertTrue(BookLookup.openLibraryUrl("9788543105758").contains("isbn=9788543105758"))
        assertTrue(BookLookup.googleUrl("hábitos atômicos").contains("q=h%C3%A1bitos+at%C3%B4micos"))
    }

    @Test fun leGoogleBooks() {
        val r = BookLookup.parseGoogle(google)
        assertEquals(2, r.size)
        val m = r[0]
        assertEquals("Meditações", m.title)
        assertEquals("Marco Aurélio", m.author)
        assertEquals(256, m.pages)
        assertEquals("9788543105758", m.isbn)
        assertEquals("https://books.google.com/books/content?id=a&img=1&zoom=1&source=gbs_api", m.cover)
        assertEquals("Hábitos Atômicos: Um método fácil", r[1].title)
        assertEquals(0, r[1].pages)
        assertEquals("", r[1].cover)
        assertEquals(emptyList<BookLookup.Found>(), BookLookup.parseGoogle("""{"totalItems":0}"""))
    }

    @Test fun leOpenLibrary() {
        val r = BookLookup.parseOpenLibrary(openLibrary).single()
        assertEquals("Meditations", r.title)
        assertEquals("Marcus Aurelius, Gregory Hays", r.author)
        assertEquals(254, r.pages)
        assertEquals("9780812968255", r.isbn)
        assertEquals("https://covers.openlibrary.org/b/id/12345-M.jpg", r.cover)
    }

    @Test fun usaOpenLibrarySeGoogleFalhaOuNaoAcha() {
        val calls = mutableListOf<String>()
        fun fake(googleBody: String?): (String) -> String = { url ->
            calls += url
            if (url.contains("googleapis")) googleBody ?: error("429") else openLibrary
        }
        assertEquals("Meditações", BookLookup.search("meditações", fake(google)).first().title)
        assertEquals(2, calls.size) // Google em português e em todos os idiomas
        assertTrue(calls[0].contains("langRestrict=pt"))
        calls.clear()
        assertEquals("Meditations", BookLookup.search("meditations", fake(null)).first().title)
        assertEquals(3, calls.size)
        assertEquals("Meditations", BookLookup.search("meditations", fake("""{"totalItems":0}""")).first().title)
        assertThrows(IllegalStateException::class.java) { BookLookup.search("x") { error("sem internet") } }
        assertEquals(emptyList<BookLookup.Found>(), BookLookup.search("  ") { error("não deveria buscar") })
    }

    @Test fun separaIsbnDeCodigoDeProduto() {
        assertEquals("9788543105758", BookLookup.isbnOf("ISBN 978-85-431-0575-8"))
        assertNull(BookLookup.isbnOf("9788543105759"))
        assertEquals(BookLookup.Code.Product, BookLookup.codeOf("4870000180042"))
        assertTrue(BookLookup.ean13Ok("4870000180042"))
        assertEquals(BookLookup.Code.BadIsbn, BookLookup.codeOf("978-85-431-0575-9"))
        assertEquals(BookLookup.Code.Isbn, BookLookup.codeOf("9788543105758"))
        assertEquals(BookLookup.Code.Text, BookLookup.codeOf("1984"))
        assertEquals(BookLookup.Code.Text, BookLookup.codeOf("Meditações"))
        assertTrue(BookLookup.emptyMessage("4870000180042").contains("não o ISBN"))
        assertTrue(BookLookup.emptyMessage("978-85-431-0575-9").contains("número trocado"))
    }

    @Test fun isbnBrasileiroVaiPrimeiroNaBrasilApi() {
        val brasil = """{"isbn":"9788543105758","title":"Meditações","authors":["Marco Aurélio"],"page_count":256,
            "cover_url":"http://exemplo/capa.jpg","provider":"cbl"}"""
        val calls = mutableListOf<String>()
        val r = BookLookup.search("978-85-431-0575-8") { url -> calls += url; if (url.contains("brasilapi")) brasil else error("não") }
        assertEquals("Meditações", r.single().title)
        assertEquals("https://exemplo/capa.jpg", r.single().cover)
        assertEquals(256, r.single().pages)
        assertEquals(1, calls.size)
        // BrasilAPI sem o livro ({} do 404) e Google fora do ar: cai no Open Library
        val r2 = BookLookup.search("9788543105758") { url ->
            when {
                url.contains("brasilapi") -> "{}"
                url.contains("googleapis") -> error("429")
                else -> openLibrary
            }
        }
        assertEquals("Meditations", r2.single().title)
    }

    @Test fun codigoDeProdutoBuscaComoNumeroERespondeVazio() {
        val calls = mutableListOf<String>()
        val r = BookLookup.search("4870000180042") { url -> calls += url; if (url.contains("googleapis")) "{\"totalItems\":0}" else "{\"docs\":[]}" }
        assertTrue(r.isEmpty())
        assertEquals(3, calls.size)
        assertTrue(calls.all { it.contains("q=4870000180042") })
    }

    @Test fun limpaLivroUmDaBusca() {
        assertEquals("a guerra dos tronos", BookLookup.cleanQuery("a guerra dos tronos livro 1"))
        assertEquals("Harry Potter", BookLookup.cleanQuery("Harry Potter volume 3"))
        assertEquals("Duna", BookLookup.cleanQuery("Duna pdf"))
        assertEquals("1984", BookLookup.cleanQuery("1984"))
        assertEquals("livro 1", BookLookup.cleanQuery("livro 1"))
    }

    @Test fun livroCertoApareceEmPrimeiro() {
        fun f(t: String, a: String, lang: String = "", cover: String = "") = BookLookup.Found(t, a, 0, "", cover, "Google Books", lang)
        val found = listOf(
            f("Game of Thrones and Philosophy", "Henry Jacoby", "en"),
            f("Tronos de vidro", "Fulano", "pt"),
            f("A Guerra dos Tronos", "George R. R. Martin", "pt", "https://capa"),
            f("A Game of Thrones", "George R. R. Martin", "en"),
            f("A Guerra dos Tronos", "George R. R. Martin", "pt", "https://capa"),
        )
        val r = BookLookup.rank("a guerra dos tronos", found)
        assertEquals("A Guerra dos Tronos", r.first().title)
        assertEquals(4, r.size) // repetido some
        val calls = mutableListOf<String>()
        BookLookup.search("a guerra dos tronos livro 1") { url -> calls += url; "{}" }
        assertTrue(calls.take(3).all { it.contains("q=a+guerra+dos+tronos&") })
    }

    @Test fun googleSemCotaNaoEhChamadoDeNovo() {
        val calls = mutableListOf<String>()
        val r = BookLookup.search("meditations") { url ->
            calls += url
            if (url.contains("googleapis")) throw BookLookup.HttpError(429) else openLibrary
        }
        assertEquals("Meditations", r.first().title)
        assertEquals(2, calls.size) // um Google (429) e o Open Library
        assertTrue(calls[1].contains("openlibrary"))
    }

    @Test fun leituraDaLombadaComPalavrasAMaisTentaBuscaMenor() {
        assertEquals(listOf("Deception Point Dan", "Deception Point Brown"), BookLookup.shorter("Deception Point Dan Brown"))
        assertEquals(emptyList<String>(), BookLookup.shorter("Meditações Marco Aurélio"))
        val calls = mutableListOf<String>()
        val r = BookLookup.search("Meditations Marcus Aurelius Penguin Classics xq") { url ->
            calls += url
            when {
                url.contains("googleapis") -> throw BookLookup.HttpError(429)
                url.contains("q=Meditations+Marcus+Aurelius&") -> openLibrary
                else -> """{"docs":[]}"""
            }
        }
        assertEquals("Meditations", r.single().title)
        assertTrue(calls.last().contains("q=Meditations+Marcus+Aurelius&"))
    }

    /** O Open Library dá a obra com o título original e, em "editions", a edição em português. */
    private val tronos = """{"docs":[
        {"title":"A Dance with Dragons","author_name":["George R. R. Martin"],"language":["eng","por"]},
        {"title":"A Game of Thrones","author_name":["George R. R. Martin"],"number_of_pages_median":592,"cover_i":1,"language":["eng","por"],
         "editions":{"numFound":1,"docs":[{"title":"A guerra dos tronos","cover_i":77,"language":["por"],"isbn":["9788562936524"]}]}}]}"""

    @Test fun edicaoEmPortuguesMostraOTituloEmPortugues() {
        val f = BookLookup.parseOpenLibrary(tronos)[1]
        assertEquals("A guerra dos tronos", f.title)
        assertEquals("A Game of Thrones", f.original)
        assertEquals("pt", f.language)
        assertEquals("9788562936524", f.isbn)
        assertTrue(f.cover.contains("/77-"))
        assertEquals("A guerra dos tronos", BookLookup.rank("a game of thrones", BookLookup.parseOpenLibrary(tronos)).first().title)
    }

    @Test fun lombadaAchaOLivroMesmoComOAutorMalLido() {
        val lines = listOf(
            SpineText.Line("A GUERRA", 59), SpineText.Line("DOS TRONOS", 60),
            SpineText.Line("GEORGE R.R.", 46), SpineText.Line("LARTIN", 161),
        )
        val calls = mutableListOf<String>()
        val r = BookLookup.searchSpine(SpineText.read(lines)) { url ->
            calls += url
            when {
                "googleapis" in url -> throw BookLookup.HttpError(429)
                "Lartin" in url -> """{"docs":[]}"""
                else -> tronos
            }
        }
        assertTrue(r.sure)
        assertEquals("A guerra dos tronos", r.found.first().title)
        assertEquals(1, calls.count { "googleapis" in it })
        assertEquals(3, calls.size)
    }

    @Test fun lombadaSemCertezaAvisa() {
        val spine = SpineText.Reading(listOf("Martin"), listOf("Martin"))
        val r = BookLookup.searchSpine(spine) { url -> if ("googleapis" in url) throw BookLookup.HttpError(429) else tronos }
        assertEquals(false, r.sure)
        assertThrows(IllegalStateException::class.java) { BookLookup.searchSpine(spine) { error("sem internet") } }
    }

    @Test fun palavraQuaseIgual() {
        assertTrue(BookLookup.near("lartin", "martin"))
        assertTrue(BookLookup.near("artin", "martin"))
        assertTrue(BookLookup.near("tronos", "tronoss"))
        assertEquals(false, BookLookup.near("gelo", "gela"))
        assertEquals(false, BookLookup.near("guerra", "guitar"))
    }

    /** Como no celular: a busca traz a obra com edição em inglês e outros livros; a da LeYa só está na lista de edições. */
    private val buscaTronos = """{"docs":[
        {"key":"/works/OL9W","edition_count":1,"title":"Guerra Espiritual","number_of_pages_median":148,"cover_i":3,"language":["por"]},
        {"key":"/works/OL8W","edition_count":1,"title":"A Guerra dos Tronos em 2 volumes","cover_i":4,"language":["por"]},
        {"key":"/works/OL1W","edition_count":136,"title":"A Game of Thrones","author_name":["George R. R. Martin"],
         "number_of_pages_median":801,"cover_i":5,"language":["eng","por"],
         "editions":{"docs":[{"title":"A Game of Thrones","language":["eng"]}]}}]}"""
    private val edicoesTronos = """{"entries":[
        {"title":"A Game of Thrones","languages":[{"key":"/languages/eng"}],"publishers":["Bantam"]},
        {"title":"A guerra dos tronos","languages":[{"key":"/languages/por"}],"publishers":["Suma"],"number_of_pages":600,"covers":[8]},
        {"title":"A guerra dos tronos","languages":[{"key":"/languages/por"}],"publishers":["Leya"],"number_of_pages":592,
         "covers":[-1,7],"isbn_13":["9788562936524"]},
        {"title":"Sem idioma"}]}"""
    private fun celular(url: String) = when {
        "googleapis" in url -> throw BookLookup.HttpError(429)
        "/works/OL1W/editions.json" in url -> edicoesTronos
        "artii" in url -> """{"docs":[]}"""
        else -> buscaTronos
    }

    @Test fun lombadaAchaAEdicaoDaLeya() {
        val spine = SpineText.Reading(
            listOf("A Guerra Dos Tronos Lartii", "A Guerra Dos Tronos"), listOf("A", "GUERRA", "DOS", "TRONOS", "LARTII"),
            "A Guerra dos Tronos", "Lartii", "A GUERRA DOS TRONOS LARTII LeYa",
        )
        val r = BookLookup.searchSpine(spine, ::celular)
        assertTrue(r.sure)
        val f = r.found.first()
        assertEquals("A guerra dos tronos", f.title)
        assertEquals("Leya", f.publisher)
        assertEquals(592, f.pages)
        assertEquals("9788562936524", f.isbn)
        assertTrue(f.cover.contains("/7-"))
        assertEquals("A Guerra dos Tronos", r.guess?.title)
        assertEquals("George R. R. Martin", r.guess?.author)
    }

    @Test fun buscaDigitadaTrazAsEdicoesEmPortuguesPrimeiro() {
        val r = BookLookup.search("a guerra dos tronos livro um", ::celular)
        assertEquals(setOf("Suma", "Leya"), r.take(2).map { it.publisher }.toSet())
        assertTrue(r.none { it.title == "Guerra Espiritual" })
        // sem a lista de edições a busca continua valendo
        val semLista = BookLookup.search("a guerra dos tronos") { u -> if ("editions.json" in u) error("fora do ar") else celular(u) }
        assertEquals("A Guerra dos Tronos em 2 volumes", semLista.first().title)
    }

    @Test fun nomeComDuasLetrasErradas() {
        assertTrue(BookLookup.nearName("lartii", "martin"))
        assertEquals(false, BookLookup.nearName("gelo", "george"))
        assertEquals(false, BookLookup.nearName("tronos", "martin"))
    }
}
