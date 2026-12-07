package com.hiago.desempenho.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Busca de livros por título, autor ou ISBN: Google Books primeiro e Open Library se o Google
 * falhar ou não achar nada. Os dois são gratuitos e sem conta. Só roda quando a pessoa toca em buscar.
 */
object BookLookup {

    data class Found(
        val title: String,
        val author: String,
        val pages: Int,
        val isbn: String,
        /** Endereço https da capa ("" = sem capa). */
        val cover: String,
        val source: String,
    )

    /** ISBN-10 ou ISBN-13 sem traços e espaços; null se o texto não for um ISBN. */
    fun isbnOf(text: String): String? {
        val clean = text.replace("-", "").replace(" ", "").uppercase()
        val ok = (clean.length == 13 && clean.all { it.isDigit() }) ||
            (clean.length == 10 && clean.take(9).all { it.isDigit() } && (clean.last().isDigit() || clean.last() == 'X'))
        return clean.takeIf { ok }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun googleUrl(query: String): String {
        val q = isbnOf(query)?.let { "isbn:$it" } ?: query.trim()
        return "https://www.googleapis.com/books/v1/volumes?q=${enc(q)}&maxResults=12&printType=books"
    }

    fun openLibraryUrl(query: String): String {
        val fields = "title,subtitle,author_name,number_of_pages_median,cover_i,isbn"
        val isbn = isbnOf(query)
        return if (isbn != null) "https://openlibrary.org/search.json?isbn=$isbn&limit=12&fields=$fields"
        else "https://openlibrary.org/search.json?q=${enc(query.trim())}&limit=12&fields=$fields"
    }

    /** Resultados do Google Books (volumes). */
    fun parseGoogle(json: String): List<Found> {
        val items = JSONObject(json).optJSONArray("items") ?: return emptyList()
        return (0 until items.length()).mapNotNull { i ->
            val v = items.getJSONObject(i).optJSONObject("volumeInfo") ?: return@mapNotNull null
            val title = v.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val subtitle = v.optString("subtitle").trim()
            val ids = v.optJSONArray("industryIdentifiers") ?: JSONArray()
            val isbns = (0 until ids.length()).map { ids.getJSONObject(it) }
            val isbn = (isbns.firstOrNull { it.optString("type") == "ISBN_13" } ?: isbns.firstOrNull { it.optString("type") == "ISBN_10" })
                ?.optString("identifier").orEmpty()
            val links = v.optJSONObject("imageLinks")
            val cover = (links?.optString("thumbnail")?.takeIf { it.isNotEmpty() } ?: links?.optString("smallThumbnail").orEmpty())
                .replace("http://", "https://").replace("&edge=curl", "")
            Found(
                title = if (subtitle.isNotEmpty() && title.length + subtitle.length <= 80) "$title: $subtitle" else title,
                author = joinNames(v.optJSONArray("authors")),
                pages = v.optInt("pageCount", 0).coerceAtLeast(0),
                isbn = isbn,
                cover = cover,
                source = "Google Books",
            )
        }
    }

    /** Resultados da busca do Open Library. */
    fun parseOpenLibrary(json: String): List<Found> {
        val docs = JSONObject(json).optJSONArray("docs") ?: return emptyList()
        return (0 until docs.length()).mapNotNull { i ->
            val d = docs.getJSONObject(i)
            val title = d.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val isbns = d.optJSONArray("isbn") ?: JSONArray()
            val all = (0 until isbns.length()).map { isbns.optString(it) }
            val coverId = d.optLong("cover_i", 0)
            Found(
                title = title,
                author = joinNames(d.optJSONArray("author_name")),
                pages = d.optInt("number_of_pages_median", 0).coerceAtLeast(0),
                isbn = all.firstOrNull { it.length == 13 } ?: all.firstOrNull().orEmpty(),
                cover = if (coverId > 0) "https://covers.openlibrary.org/b/id/$coverId-M.jpg" else "",
                source = "Open Library",
            )
        }
    }

    private fun joinNames(arr: JSONArray?): String =
        if (arr == null) "" else (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.take(3).joinToString(", ")

    /** Baixa o texto de [url] (10 s de limite). */
    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.setRequestProperty("User-Agent", "Desempenho-Android/1.0")
            c.setRequestProperty("Accept", "application/json")
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            c.disconnect()
        }
    }

    /**
     * Busca (bloqueia: chame fora da thread principal). Lança exceção só se as duas fontes
     * falharem; lista vazia = nada encontrado.
     */
    fun search(query: String, fetch: (String) -> String = ::get): List<Found> {
        if (query.isBlank()) return emptyList()
        var failure: Exception? = null
        val google = try { parseGoogle(fetch(googleUrl(query))) } catch (e: Exception) { failure = e; emptyList() }
        if (google.isNotEmpty()) return google
        val ol = try { parseOpenLibrary(fetch(openLibraryUrl(query))) } catch (e: Exception) {
            throw failure ?: e
        }
        return ol
    }
}
