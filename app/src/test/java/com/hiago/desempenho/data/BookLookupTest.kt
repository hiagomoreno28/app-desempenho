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
        assertEquals(1, calls.size)
        calls.clear()
        assertEquals("Meditations", BookLookup.search("meditations", fake(null)).first().title)
        assertEquals(2, calls.size)
        assertEquals("Meditations", BookLookup.search("meditations", fake("""{"totalItems":0}""")).first().title)
        assertThrows(IllegalStateException::class.java) { BookLookup.search("x") { error("sem internet") } }
        assertEquals(emptyList<BookLookup.Found>(), BookLookup.search("  ") { error("não deveria buscar") })
    }
}
