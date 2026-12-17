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
        /** Idioma da edição ("pt", "en"...; "" = não informado). */
        val language: String = "",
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

    fun googleUrl(query: String, lang: String? = null): String {
        val q = isbnOf(query)?.let { "isbn:$it" } ?: query.trim()
        return "https://www.googleapis.com/books/v1/volumes?q=${enc(q)}&maxResults=20&printType=books" +
            (lang?.let { "&langRestrict=$it" } ?: "")
    }

    private val noise = Regex(
        """\b(livro|vol\.?|volume|parte|tomo|book|n[ºo°]\.?)\s*(\d+|[ivx]+)\b|\b(o livro|livro|pdf|ebook|e-book)\b""",
        RegexOption.IGNORE_CASE,
    )

    /** Tira da busca o que atrapalha as bases ("livro 1", "volume 2", "pdf"): "a guerra dos tronos livro 1" -> "a guerra dos tronos". */
    fun cleanQuery(text: String): String =
        text.replace(noise, " ").replace(Regex("""\s+"""), " ").trim().ifEmpty { text.trim() }

    private val stop = setOf("a", "o", "as", "os", "de", "da", "do", "das", "dos", "e", "em", "um", "uma", "the", "of", "and")

    /** Sem acento, minúsculo, só letras e números. */
    fun norm(text: String): String =
        java.text.Normalizer.normalize(text.lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("""\p{M}+"""), "").replace(Regex("""[^a-z0-9]+"""), " ").trim()

    /** Pontua quanto o resultado combina com a busca: palavras no título valem mais, edição em português ganha bônus. */
    fun score(query: String, f: Found): Int {
        val q = norm(query)
        val words = q.split(" ").filter { it.isNotEmpty() && it !in stop }
        val title = norm(f.title)
        val all = "$title ${norm(f.author)}"
        val titleHits = words.count { w -> title.split(" ").any { it == w } }
        val anyHits = words.count { w -> all.contains(w) }
        var s = titleHits * 10 + (anyHits - titleHits) * 4
        if (words.isNotEmpty() && titleHits == words.size) s += 15
        if (q.isNotEmpty() && (title == q || title.startsWith("$q "))) s += 20
        if (f.language == "pt") s += 8
        if (f.cover.isNotEmpty()) s += 2
        if (f.pages > 0) s += 1
        return s
    }

    /** Junta resultados repetidos (mesmo título e autor) e ordena do mais parecido para o menos. */
    fun rank(query: String, found: List<Found>, limit: Int = 12): List<Found> =
        found.distinctBy { norm(it.title) + "|" + norm(it.author) + "|" + it.language }
            .withIndex()
            .sortedWith(compareByDescending<IndexedValue<Found>> { score(query, it.value) }.thenBy { it.index })
            .map { it.value }
            .take(limit)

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
        val fields = "title,subtitle,author_name,number_of_pages_median,cover_i,isbn,language"
        val isbn = isbnOf(query)
        return if (isbn != null) "https://openlibrary.org/search.json?isbn=$isbn&limit=12&fields=$fields"
        else "https://openlibrary.org/search.json?q=${enc(query.trim())}&limit=20&lang=pt&fields=$fields"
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
                language = v.optString("language").take(2),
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
                language = d.optJSONArray("language")?.let { l ->
                    val codes = (0 until l.length()).map { l.optString(it) }
                    if ("por" in codes) "pt" else codes.firstOrNull()?.take(2).orEmpty()
                }.orEmpty(),
            )
        }
    }

    private fun joinNames(arr: JSONArray?): String =
        if (arr == null) "" else (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotEmpty() }.take(3).joinToString(", ")

    /** Resposta HTTP de erro de uma base (429 = cota do dia esgotada, 403 = bloqueada). */
    class HttpError(val code: Int) : IllegalStateException("HTTP $code")

    /** Baixa o texto de [url]. O Open Library costuma demorar, então a leitura espera até 20 s. */
    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", "Desempenho-Android/1.0")
            c.setRequestProperty("Accept", "application/json")
            if (c.responseCode == 404) return "{}" // a base não conhece: é "nada encontrado", não falha
            if (c.responseCode !in 200..299) throw HttpError(c.responseCode)
            return c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            c.disconnect()
        }
    }

    /**
     * Buscas mais curtas para quando a busca inteira não acha nada: o texto lido da lombada costuma
     * trazer palavras a mais (editora, coleção, letras mal lidas) e o Open Library exige todas.
     * Tenta as 3 primeiras palavras e as 3 mais longas (na ordem em que aparecem).
     */
    fun shorter(query: String): List<String> {
        val words = query.split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.size <= 3) return emptyList()
        val content = words.filter { norm(it) !in stop }
        val first = content.take(3)
        val longest = content.withIndex().sortedByDescending { it.value.length }.take(3).sortedBy { it.index }.map { it.value }
        return listOf(first, longest).map { it.joinToString(" ") }
            .filter { it.isNotBlank() && it != query.trim() }.distinct()
    }

    /**
     * Busca (bloqueia: chame fora da thread principal). ISBN válido: BrasilAPI (livros brasileiros),
     * depois Google Books e Open Library. Título ou autor: limpa "livro 1" e afins, busca no Google Books
     * em português e em todos os idiomas, cai no Open Library se não achar e ordena pelo mais parecido.
     * Se o Google recusar (cota do dia esgotada, o que acontece sem chave), não insiste nele.
     * Se nada aparecer, tenta buscas mais curtas ([shorter]).
     * Lança exceção só se todas as fontes falharem; lista vazia = nada encontrado.
     */
    fun search(query: String, fetch: (String) -> String = ::get): List<Found> {
        if (query.isBlank()) return emptyList()
        var tries = 0
        var errors = 0
        var first: Exception? = null
        var googleDown = false
        fun attempt(block: () -> List<Found>): List<Found> {
            tries++
            return try { block() } catch (e: Exception) { errors++; if (first == null) first = e; emptyList() }
        }
        fun google(q: String, lang: String? = null): List<Found> {
            if (googleDown) return emptyList()
            return attempt {
                try {
                    parseGoogle(fetch(googleUrl(q, lang)))
                } catch (e: HttpError) {
                    googleDown = true // 429/403: as outras chamadas ao Google dariam o mesmo erro
                    throw e
                }
            }
        }
        val isbn = isbnOf(query)
        val result: List<Found> = if (isbn != null) {
            listOf<() -> List<Found>>(
                { attempt { parseBrasilApi(fetch(brasilApiUrl(isbn))) } },
                { google(isbn) },
                { attempt { parseOpenLibrary(fetch(openLibraryUrl(isbn))) } },
            ).asSequence().map { it() }.firstOrNull { it.isNotEmpty() } ?: emptyList()
        } else {
            val q = if (codeOf(query) == Code.Text) cleanQuery(query) else digitsOf(query)
            fun find(term: String): List<Found> {
                val g = google(term, "pt") + google(term)
                return g.ifEmpty { attempt { parseOpenLibrary(fetch(openLibraryUrl(term))) } }
            }
            var found = find(q)
            if (found.isEmpty() && codeOf(query) == Code.Text) {
                for (alt in shorter(q)) {
                    found = find(alt)
                    if (found.isNotEmpty()) break
                }
            }
            rank(q, found)
        }
        if (result.isEmpty()) first?.let { e -> if (errors == tries) throw e }
        return result
    }
}
