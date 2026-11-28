package com.example.aiapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.Locale

// The network side of web search: where the app looks things up (see WebSearchLogic.kt for what is done with the answers).
// What comes back is never trusted: answers are size-limited, redirects are never followed, every address is checked
// (https only, a real host name), text is cleaned, and no key or login of the person is ever sent anywhere.
// Three services are asked, none of them needs an account: DuckDuckGo (the whole web), Wikipedia (when DuckDuckGo gives nothing)
// and Apple's iTunes search (songs). Only the search words are sent, directly from the phone: nothing goes through a relay.

private const val MAX_SEARCH_BYTES = 256 * 1024
private const val SEARCH_CONNECT_MS = 4000
private const val SEARCH_READ_MS = 7000

// DuckDuckGo's page of results is bigger than the other answers, and a bit slower.
private const val MAX_WEB_PAGE_BYTES = 384 * 1024
private const val WEB_READ_MS = 6000

// How long DuckDuckGo is left alone after it went wrong (doubled each time it goes wrong again, up to the longest).
private const val WEB_REST_MS = 2 * 60_000L
private const val WEB_REST_ODD_PAGE_MS = 5 * 60_000L
private const val WEB_REST_LONGEST_MS = 30 * 60_000L

// DuckDuckGo's plain page is made for phone and desktop browsers, so the app introduces itself the way browsers do, and then by name.
private const val WEB_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 Zonk-Core/$APP_VERSION"

private fun urlEncode(s: String): String = URLEncoder.encode(s, "UTF-8")

/**
 * DuckDuckGo's plain results page (html.duckduckgo.com): web pages of every kind, news, weather, prices, how-tos. No account or key
 * is needed, but DuckDuckGo offers this page for people's browsers, not as an official interface for apps: it can change, or
 * say "not now" to an app that asks too often. When that happens (an error, a robot check, a page this code doesn't know) the
 * provider leaves DuckDuckGo alone for a while, longer each time, and the next provider answers meanwhile.
 * Safe search is on. Links in the results go through DuckDuckGo's own redirect; the app uses the real address and never opens that.
 */
class DuckDuckGoProvider(
    private val get: (String) -> String? = {
        httpGetText(it, MAX_WEB_PAGE_BYTES, SEARCH_CONNECT_MS, WEB_READ_MS, WEB_USER_AGENT, "text/html,application/xhtml+xml")
    },
    private val now: () -> Long = { System.currentTimeMillis() },
) : SearchProvider {
    override val fullWeb: Boolean get() = true

    @Volatile private var restUntil = 0L
    @Volatile private var troubles = 0

    private fun rest(ms: Long) {
        val n = (troubles + 1).coerceAtMost(6)
        troubles = n
        restUntil = now() + minOf(ms shl (n - 1), WEB_REST_LONGEST_MS)
    }

    override suspend fun search(query: String, limit: Int): List<WebSource> = withContext(Dispatchers.IO) {
        if (now() < restUntil) return@withContext emptyList()
        val text = get("https://html.duckduckgo.com/html/?q=${urlEncode(query)}&kp=1")
        if (text == null) {
            rest(WEB_REST_MS)
            return@withContext emptyList()
        }
        val page = parseDuckDuckGo(text)
        if (!page.usable) {
            rest(WEB_REST_ODD_PAGE_MS)
            return@withContext emptyList()
        }
        troubles = 0
        page.hits.take(limit.coerceIn(1, MAX_HITS))
    }
}

/** The Wikipedia of [language] (a two or three letter code such as "en" or "pl"): articles with a short summary. No account needed. */
class WikipediaProvider(
    language: String = "en",
    private val get: (String) -> String? = {
        httpGetText(it, MAX_SEARCH_BYTES, SEARCH_CONNECT_MS, SEARCH_READ_MS, "Zonk-Core/$APP_VERSION ($REPO_URL)")
    },
) : SearchProvider {
    private val host = "${wikiLanguage(language)}.wikipedia.org"

    override suspend fun search(query: String, limit: Int): List<WebSource> = withContext(Dispatchers.IO) {
        val n = limit.coerceIn(1, 5)
        val url = "https://$host/w/api.php?action=query&generator=search&gsrsearch=${urlEncode(query)}&gsrlimit=$n" +
            "&prop=extracts%7Cinfo&exintro=1&explaintext=1&exsentences=3&exlimit=max&inprop=url&format=json&formatversion=2"
        get(url)?.let { parseWikipediaSearch(it) }.orEmpty()
    }
}

/** Apple's iTunes Search: finds songs and gives the link that opens them on Apple Music. No account needed. */
class ItunesProvider(
    private val get: (String) -> String? = { httpGetText(it, MAX_SEARCH_BYTES, SEARCH_CONNECT_MS, SEARCH_READ_MS) },
) : SearchProvider {
    override suspend fun search(query: String, limit: Int): List<WebSource> = withContext(Dispatchers.IO) {
        val url = "https://itunes.apple.com/search?term=${urlEncode(query)}&media=music&entity=song&limit=${limit.coerceIn(1, 5)}"
        get(url)?.let { parseItunesSearch(it) }.orEmpty()
    }
}

/** A language code that can be put in front of ".wikipedia.org": two or three lower-case letters, else English. */
fun wikiLanguage(code: String): String {
    val c = code.trim().lowercase(Locale.ROOT)
    return if (c.length in 2..3 && c.all { it in 'a'..'z' }) c else "en"
}

/**
 * The searcher the app uses: DuckDuckGo for anything on the web; if it gives nothing (or is resting), Wikipedia in the phone's
 * language and then in English; plus Apple's iTunes search for songs. No account or key is needed. When DuckDuckGo
 * didn't answer, the app also offers a link to a web search under the answer.
 */
fun defaultWebSearcher(language: String = Locale.getDefault().language): WebSearcher {
    val lang = wikiLanguage(language)
    val general = ArrayList<SearchProvider>()
    general.add(DuckDuckGoProvider())
    general.add(WikipediaProvider(lang))
    if (lang != "en") general.add(WikipediaProvider("en"))
    return WebSearcher(general, ItunesProvider())
}
