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

    /** Só os dígitos (e o X final do ISBN-10) de um código digitado como "ISBN 978-85-..." ou "978 85 ...". */
    fun digitsOf(text: String): String = text.uppercase().filter { it.isDigit() || it == 'X' }

    /** O texto é só um código (números, traços, espaços, "ISBN"), sem palavras de título. */
    fun looksLikeCode(text: String): Boolean {
        val rest = text.uppercase().replace("ISBN", "").filterNot { it.isDigit() || it in " -.:X" }
        return rest.isEmpty() && digitsOf(text).length >= 8
    }

    private fun isbn10Ok(c: String): Boolean {
        if (c.length != 10 || !c.take(9).all { it.isDigit() } || !(c.last().isDigit() || c.last() == 'X')) return false
        val sum = c.mapIndexed { i, ch -> (10 - i) * (if (ch == 'X') 10 else ch - '0') }.sum()
        return sum % 11 == 0
    }

    /** Dígito verificador de EAN-13 / ISBN-13 confere. */
    fun ean13Ok(c: String): Boolean {
        if (c.length != 13 || !c.all { it.isDigit() }) return false
        val sum = c.take(12).mapIndexed { i, ch -> (ch - '0') * (if (i % 2 == 0) 1 else 3) }.sum()
        return (10 - sum % 10) % 10 == c.last() - '0'
    }

    /** ISBN-10 ou ISBN-13 (978/979) válido, sem traços; null se o texto não for um ISBN. */
    fun isbnOf(text: String): String? {
        if (!looksLikeCode(text)) return null
        val c = digitsOf(text)
        return c.takeIf { (it.length == 13 && (it.startsWith("978") || it.startsWith("979")) && ean13Ok(it)) || isbn10Ok(it) }
    }

    /** O que o código digitado é, para a busca e para a mensagem quando nada aparece. */
    enum class Code { Isbn, BadIsbn, Product, Text }

    fun codeOf(text: String): Code {
        if (!looksLikeCode(text)) return Code.Text
        if (isbnOf(text) != null) return Code.Isbn
        val c = digitsOf(text)
        return when {
            c.length == 13 && (c.startsWith("978") || c.startsWith("979")) -> Code.BadIsbn
            c.length == 10 -> Code.BadIsbn
            else -> Code.Product
        }
    }

    /** Mensagem quando a busca não acha nada (sempre há uma resposta, nunca silêncio). */
    fun emptyMessage(query: String): String = when (codeOf(query)) {
        Code.Product ->
            "O número ${digitsOf(query)} é o código de barras do produto, não o ISBN, e não achei livro com ele. " +
                "O ISBN começa com 978 ou 979 e fica na página de créditos (no começo do livro) ou escrito acima do código de barras. " +
                "Busque por ele ou pelo título, ou preencha os dados abaixo."
        Code.BadIsbn -> "Esse ISBN tem algum número trocado (o último dígito não confere). Confira e tente de novo, ou busque pelo título."
        Code.Isbn -> "Nenhuma base conhece esse ISBN. Busque pelo título ou preencha os dados abaixo."
        Code.Text -> "Nada encontrado. Tente outro termo ou o ISBN, ou preencha os dados abaixo."
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    fun googleUrl(query: String): String {
        val q = isbnOf(query)?.let { "isbn:$it" } ?: query.trim()
        return "https://www.googleapis.com/books/v1/volumes?q=${enc(q)}&maxResults=12&printType=books"
    }

    /** BrasilAPI junta CBL (Câmara Brasileira do Livro), Mercado Editorial, Open Library e Google Books. */
    fun brasilApiUrl(isbn: String) = "https://brasilapi.com.br/api/isbn/v1/$isbn"

    fun parseBrasilApi(json: String): List<Found> {
        val o = JSONObject(json)
        val title = o.optString("title").trim()
        if (title.isEmpty()) return emptyList()
        val subtitle = o.optString("subtitle").trim().takeIf { it != "null" }.orEmpty()
        return listOf(
            Found(
                title = if (subtitle.isNotEmpty() && title.length + subtitle.length <= 80) "$title: $subtitle" else title,
                author = joinNames(o.optJSONArray("authors")),
                pages = o.optInt("page_count", 0).coerceAtLeast(0),
                isbn = o.optString("isbn"),
                cover = o.optString("cover_url").takeIf { it.startsWith("http") }?.replace("http://", "https://").orEmpty(),
                source = "BrasilAPI",
            ),
        )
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

    /** Baixa o texto de [url] (8 s de limite). */
    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8_000
            c.readTimeout = 8_000
            c.setRequestProperty("User-Agent", "Desempenho-Android/1.0")
            c.setRequestProperty("Accept", "application/json")
            if (c.responseCode == 404) return "{}" // a base não conhece: é "nada encontrado", não falha
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            c.disconnect()
        }
    }

    /**
     * Busca (bloqueia: chame fora da thread principal). ISBN válido: BrasilAPI (livros brasileiros),
     * depois Google Books e Open Library. Código de barras que não é ISBN: procura o número como texto.
     * Lança exceção só se todas as fontes falharem; lista vazia = nada encontrado.
     */
    fun search(query: String, fetch: (String) -> String = ::get): List<Found> {
        if (query.isBlank()) return emptyList()
        val code = codeOf(query)
        val q = if (code == Code.Text) query else digitsOf(query)
        var failures = 0
        var first: Exception? = null
        fun attempt(block: () -> List<Found>): List<Found> = try { block() } catch (e: Exception) {
            failures++; if (first == null) first = e; emptyList()
        }
        val sources = buildList<() -> List<Found>> {
            isbnOf(query)?.let { isbn -> add { parseBrasilApi(fetch(brasilApiUrl(isbn))) } }
            add { parseGoogle(fetch(googleUrl(q))) }
            add { parseOpenLibrary(fetch(openLibraryUrl(q))) }
        }
        for (s in sources) {
            val r = attempt(s)
            if (r.isNotEmpty()) return r
        }
        if (failures == sources.size) throw first!!
        return emptyList()
    }
}
