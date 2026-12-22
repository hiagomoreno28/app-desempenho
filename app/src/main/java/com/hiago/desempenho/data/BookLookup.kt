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
        /** Título original da obra, quando a edição mostrada tem outro ("A Game of Thrones"). */
        val original: String = "",
        val publisher: String = "",
        /** Obra no Open Library com edição em português ("/works/OL1W"; "" = não tem ou não se sabe). */
        val work: String = "",
        val editions: Int = 0,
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
        """\b(livro|vol\.?|volume|parte|tomo|book|n[ºo°]\.?)\s*(\d+|[ivx]+|um|dois|tr[eê]s|quatro|cinco)\b|\b(o livro|livro|pdf|ebook|e-book)\b""",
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
        // conta o título da edição ou o original, o que combinar mais
        fun hits(t: String) = norm(t).split(" ").let { l -> words.count { it in l } }
        val title = norm(if (hits(f.original) > hits(f.title)) f.original else f.title)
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

    /** Achou o título inteiro? Então tira o que só tem metade das palavras e é de outro autor ("Guerra Espiritual"). */
    private fun trim(query: String, ranked: List<Found>): List<Found> {
        val words = norm(query).split(" ").filter { it.isNotEmpty() && it !in stop }
        val top = ranked.firstOrNull() ?: return ranked
        fun hits(f: Found) = norm("${f.title} ${f.original} ${f.author}").split(" ").let { l -> words.count { it in l } }
        if (words.size < 2 || hits(top) < words.size) return ranked
        return ranked.filter { hits(it) * 2 > words.size || (it.author.isNotEmpty() && norm(it.author) == norm(top.author)) }
    }

    /** Sobrenome lido com até 2 letras erradas ("lartii" e "martin"): só vale para conferir um autor já achado. */
    fun nearName(a: String, b: String): Boolean {
        if (near(a, b)) return true
        if (minOf(a.length, b.length) < 6) return false
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1).also { it[0] = i }
            for (j in 1..b.length) cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + (if (a[i - 1] == b[j - 1]) 0 else 1))
            prev = cur
        }
        return prev[b.length] <= 2
    }

    /** Palavras iguais ou com uma letra trocada, sobrando ou faltando ("lartin" e "martin"), a partir de 5 letras. */
    fun near(a: String, b: String): Boolean {
        if (a == b) return true
        if (minOf(a.length, b.length) < 5 || kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        while (i < a.length && i < b.length && a[i] == b[i]) i++
        return a.drop(i + 1) == b.drop(i + 1) || a.drop(i + 1) == b.drop(i) || a.drop(i) == b.drop(i + 1)
    }

    /** Quanto o resultado combina com as palavras lidas na lombada. [sure] = título inteiro e autor aparecem nela. */
    data class Match(val points: Int, val sure: Boolean)

    fun matchSpine(seen: List<String>, f: Found, raw: String = ""): Match {
        val words = seen.flatMap { norm(it).split(" ") }.filter { it.isNotEmpty() && it !in stop }.distinct()
        val publisher = norm(f.publisher).split(" ").firstOrNull { it.length >= 4 && it != "editora" }
        val samePublisher = publisher != null && publisher in norm(raw).split(" ")
        fun of(title: String): Match {
            // sem o subtítulo: a lombada raramente traz ele inteiro
            val t = norm(title.substringBefore(":")).split(" ").filter { it.isNotEmpty() && it !in stop }.distinct()
            val hit = t.count { w -> words.any { near(it, w) } }
            val left = words.filter { w -> t.none { near(it, w) } }
            val author = norm(f.author).split(" ").filter { it.length >= 3 }.count { a -> left.any { nearName(it, a) } }
            val whole = t.isNotEmpty() && hit == t.size
            val points = hit * 10 - (t.size - hit) * 4 + minOf(author, 2) * 12 + (if (whole) 10 else 0) +
                (if (f.language == "pt") 4 else 0) + (if (samePublisher) 8 else 0) + (if (f.cover.isNotEmpty()) 2 else 0) + (if (f.pages > 0) 1 else 0)
            return Match(points, whole && author > 0)
        }
        val a = of(f.title)
        val b = if (f.original.isEmpty()) a else of(f.original)
        return if (b.points > a.points) b else a
    }

    /** Resultado da foto da lombada: [sure] diz se o primeiro da lista é mesmo o livro. */
    data class SpineResult(val found: List<Found>, val sure: Boolean, val guess: Found? = null)

    /** O livro só com o que foi lido na lombada; o autor é corrigido pelo de um resultado parecido. */
    fun guessOf(spine: SpineText.Reading, found: List<Found> = emptyList()): Found? {
        if (spine.title.isBlank()) return null
        val seen = spine.words.map { norm(it) }
        val known = found.firstOrNull { f ->
            val names = norm(f.author).split(" ").filter { it.length >= 5 }
            names.isNotEmpty() && names.last().let { last -> seen.any { nearName(it, last) } }
        }
        return Found(spine.title, known?.author ?: spine.author, 0, "", "", "lombada", "pt")
    }

    /**
     * Busca pela foto da lombada: tenta as buscas de [spine] em ordem, junta tudo e ordena pelo que
     * combina com todas as palavras lidas. Para na primeira busca que traz o livro com certeza.
     */
    fun searchSpine(spine: SpineText.Reading, fetch: (String) -> String = ::get): SpineResult {
        var googleDown = false
        val once: (String) -> String = { url ->
            val google = "googleapis.com" in url
            if (google && googleDown) throw HttpError(429)
            try { fetch(url) } catch (e: HttpError) { if (google) googleDown = true; throw e }
        }
        val all = mutableListOf<Found>()
        var answered = false
        var error: Exception? = null
        for (q in spine.queries) {
            try {
                all += run(q, short = false, once)
                answered = true
            } catch (e: Exception) {
                error = e
            }
            if (all.any { matchSpine(spine.words, it).sure }) break
        }
        if (!answered) error?.let { throw it }
        val ranked = all.distinctBy { keyOf(it) }
            .map { it to matchSpine(spine.words, it, spine.raw) }
            .filter { it.second.points > 0 }
            .sortedByDescending { it.second.points }
        return SpineResult(ranked.take(8).map { it.first }, ranked.firstOrNull()?.second?.sure == true, guessOf(spine, all))
    }

    /** Junta resultados repetidos (mesmo título e autor) e ordena do mais parecido para o menos. */
    fun rank(query: String, found: List<Found>, limit: Int = 12): List<Found> =
        found.distinctBy { keyOf(it) }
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
        val fields = "key,edition_count,title,subtitle,author_name,number_of_pages_median,cover_i,isbn,language," +
            "editions,editions.title,editions.subtitle,editions.cover_i,editions.isbn,editions.language,editions.publisher"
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
            // a obra vem com o título original; a edição que combina com a busca traz o título em português
            val ed = d.optJSONObject("editions")?.optJSONArray("docs")?.optJSONObject(0)
            val edTitle = ed?.optString("title").orEmpty().trim()
            val edCover = ed?.optLong("cover_i", 0) ?: 0
            val isbns = ed?.optJSONArray("isbn")?.takeIf { it.length() > 0 } ?: d.optJSONArray("isbn") ?: JSONArray()
            val all = (0 until isbns.length()).map { isbns.optString(it) }
            val coverId = if (edCover > 0) edCover else d.optLong("cover_i", 0)
            Found(
                title = edTitle.ifEmpty { title },
                original = if (edTitle.isNotEmpty() && norm(edTitle) != norm(title)) title else "",
                author = joinNames(d.optJSONArray("author_name")),
                pages = d.optInt("number_of_pages_median", 0).coerceAtLeast(0),
                isbn = all.firstOrNull { it.length == 13 } ?: all.firstOrNull().orEmpty(),
                cover = if (coverId > 0) "https://covers.openlibrary.org/b/id/$coverId-M.jpg" else "",
                source = "Open Library",
                publisher = ed?.optJSONArray("publisher")?.optString(0).orEmpty(),
                work = d.optString("key").takeIf { it.startsWith("/works/") && hasPortuguese(d.optJSONArray("language")) }.orEmpty(),
                editions = d.optInt("edition_count", 0),
                language = (ed?.optJSONArray("language")?.takeIf { it.length() > 0 } ?: d.optJSONArray("language"))?.let { l ->
                    val codes = (0 until l.length()).map { l.optString(it) }
                    if ("por" in codes) "pt" else codes.firstOrNull()?.take(2).orEmpty()
                }.orEmpty(),
            )
        }
    }

    private fun hasPortuguese(langs: JSONArray?): Boolean =
        langs != null && (0 until langs.length()).any { langs.optString(it) == "por" }

    fun editionsUrl(work: String) = "https://openlibrary.org$work/editions.json?limit=300"

    /**
     * Edições em português de uma obra. A busca do Open Library escolhe uma edição só, muitas vezes
     * em inglês ou de outra tradução; aqui vêm todas, com editora e páginas, as mais completas antes.
     */
    fun parseEditions(json: String, work: Found): List<Found> {
        val entries = JSONObject(json).optJSONArray("entries") ?: return emptyList()
        return (0 until entries.length()).mapNotNull { i ->
            val e = entries.optJSONObject(i) ?: return@mapNotNull null
            val langs = e.optJSONArray("languages") ?: return@mapNotNull null
            if ((0 until langs.length()).none { langs.optJSONObject(it)?.optString("key") == "/languages/por" }) return@mapNotNull null
            val title = e.optString("title").trim()
            if (title.isEmpty()) return@mapNotNull null
            val coverId = e.optJSONArray("covers")?.let { c -> (0 until c.length()).map { c.optLong(it) }.firstOrNull { it > 0 } } ?: 0
            Found(
                title = title,
                original = work.original.ifEmpty { work.title }.takeIf { norm(it) != norm(title) }.orEmpty(),
                author = work.author,
                pages = e.optInt("number_of_pages", 0).coerceAtLeast(0),
                isbn = e.optJSONArray("isbn_13")?.optString(0)?.takeIf { it.isNotEmpty() } ?: e.optJSONArray("isbn_10")?.optString(0).orEmpty(),
                cover = if (coverId > 0) "https://covers.openlibrary.org/b/id/$coverId-M.jpg" else "",
                source = "Open Library",
                language = "pt",
                publisher = e.optJSONArray("publishers")?.optString(0).orEmpty(),
            )
        }.sortedByDescending { (if (it.cover.isNotEmpty()) 2 else 0) + (if (it.pages > 0) 1 else 0) }
    }

    /** Põe na frente as edições em português das obras com mais edições (até 2 consultas; falha não atrapalha). */
    private fun withPortuguese(found: List<Found>, fetch: (String) -> String): List<Found> =
        found.filter { it.work.isNotEmpty() && it.editions > 1 }.sortedByDescending { it.editions }.take(2)
            .flatMap { w -> try { parseEditions(fetch(editionsUrl(w.work)), w) } catch (e: Exception) { emptyList() } } + found

    /** Repetido = mesmo título, autor, idioma e editora. */
    private fun keyOf(f: Found) = listOf(norm(f.title), norm(f.author), f.language, norm(f.publisher)).joinToString("|")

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
    fun search(query: String, fetch: (String) -> String = ::get): List<Found> = run(query, short = true, fetch)

    private fun run(query: String, short: Boolean, fetch: (String) -> String): List<Found> {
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
                return g.ifEmpty { withPortuguese(attempt { parseOpenLibrary(fetch(openLibraryUrl(term))) }, fetch) }
            }
            var found = find(q)
            if (short && found.isEmpty() && codeOf(query) == Code.Text) {
                for (alt in shorter(q)) {
                    found = find(alt)
                    if (found.isNotEmpty()) break
                }
            }
            trim(q, rank(q, found))
        }
        if (result.isEmpty()) first?.let { e -> if (errors == tries) throw e }
        return result
    }
}
