package com.example.aiapp

import kotlinx.coroutines.CancellationException

/** How many characters of a reply are held back, while the model may still turn out to say "I don't know". */
internal const val HOLD_CHARS = 110

/**
 * Lets any model look things up on the web (see WebSearchLogic.kt). It wraps the backend the person chose (on-device,
 * their own server, a shared relay), so all of them can search the same way:
 *
 *  1. The person asks for a search, a link, music or something current ("weather in Rome today"): the app searches
 *     right away and the model answers from the results.
 *  2. Otherwise a question goes to the model first, with a note that it may ask for a search. If it asks (`SEARCH: ...`) or
 *     says it doesn't know, the app searches and the model answers again, this time from the results.
 *  3. Everything else (writing, code, chatting, a picture) goes straight to the model, as if this class wasn't there.
 *
 * The model reads the results as text. The links shown under the answer ([lastSources]) are the search results themselves:
 * the model can't add a link of its own. At most two replies are written per message, so it can't loop.
 */
class SearchingBackend(
    private val inner: ModelBackend,
    private val searcher: WebSearcher,
) : ModelBackend {

    @Volatile
    private var stopped = false

    @Volatile
    private var found: List<WebSource> = emptyList()

    /** The links the last chat() call found, to show under its answer. Empty when nothing was searched. */
    fun lastSources(): List<WebSource> = found

    override fun usedTokens(): Int = inner.usedTokens()

    override fun interrupt() = inner.interrupt()

    override fun stop() {
        stopped = true
        inner.stop()
    }

    override suspend fun chat(history: List<Msg>, onPartial: (String) -> Unit): String {
        found = emptyList()
        val at = history.indexOfLast { it.role == "user" }
        val question = history.getOrNull(at)
        if (question == null || question.image != null || question.content.isBlank()) return inner.chat(history, onPartial)
        val text = question.content
        val previous = history.subList(0, at).lastOrNull { it.role == "user" && it.image == null }?.content

        // 1. A search is asked for, or the question can't be answered without one.
        directSearchQuery(text, previous)?.let { return searchAndAnswer(history, at, text, it, onPartial) }

        // 2. It might be a lookup: the model decides.
        if (text.length > MAX_AUTO_CHARS || isTaskRequest(text) || !mightBeLookup(text)) return inner.chat(history, onPartial)
        val gate = Gate(onPartial) { inner.interrupt() }
        val first = inner.chat(withSearchHint(history, at)) { gate.piece(it) }
        if (stopped) return first
        val query = gate.wanted
            ?: (if (gate.unsure) queryFromQuestion(text).takeIf { it.length >= 2 } else null)
            ?: searchWantedBy(first, text)
            ?: return first
        return searchAndAnswer(history, at, text, query, onPartial)
    }

    /** Searches for [rawQuery], then lets the model answer [question] from what was found. */
    private suspend fun searchAndAnswer(
        history: List<Msg>,
        at: Int,
        question: String,
        rawQuery: String,
        onPartial: (String) -> Unit,
    ): String {
        val query = cleanQuery(rawQuery)
        onPartial("") // whatever the model had written before it was clear that a search was needed
        val prompt: String
        if (!queryIsSafeToSend(query)) {
            onPartial("${STATUS_MARK}Not searching: that looks like private information")
            prompt = buildNoResultsPrompt(question, "You did not search the web, because the search words looked like private information.")
        } else {
            onPartial("${STATUS_MARK}Searching the web for “$query”…")
            val result = try {
                searcher.search(query, looksLikeMusicRequest(question))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchResult(query, emptyList())
            }
            if (stopped) return ""
            found = (result.hits + result.links).distinctBy { it.url }.take(MAX_SHOWN_LINKS)
            prompt = if (result.hits.isEmpty()) {
                buildNoResultsPrompt(question, "You searched the web but got no results (the phone may be offline).")
            } else {
                buildAnswerPrompt(question, result.query, result.hits, result.links)
            }
            onPartial("${STATUS_MARK}Reading what it found…")
        }
        val reply = inner.chat(withAnswerPrompt(history, at, prompt), onPartial)
        if (stopped) return reply
        // A model that asks for a search again gets none: it has had its one search.
        return stripSearchLine(reply).ifBlank { "I couldn't put an answer together from the search. The links below may help." }
    }

    /**
     * Sits between the model and the screen on the model's first try. A reply that starts like `SEARCH: ...` is never shown,
     * and the first words of a reply are held back a moment: if they say the model doesn't know, the reply is cut short
     * and the search starts instead of the person reading an apology first.
     */
    private class Gate(private val out: (String) -> Unit, private val interrupt: () -> Unit) {
        @Volatile
        var wanted: String? = null

        @Volatile
        var unsure = false

        private var released = false

        fun piece(p: String) {
            if (p.isNotEmpty() && p[0] == STATUS_MARK) {
                out(p)
                return
            }
            if (released) {
                out(p)
                return
            }
            if (wanted != null || unsure) return
            if (startsWithSearchTag(p)) {
                // A search request: it is not shown. Once its line is finished the model has said what it wanted.
                if (searchRequestIsComplete(p)) {
                    wanted = parseSearchRequest(p)
                    interrupt()
                }
                return
            }
            if (mightBeSearchRequest(p)) return // the first letters of "SEARCH:" so far
            if (p.length < HOLD_CHARS && '\n' !in p) return
            if (admitsNotKnowing(p)) {
                unsure = true
                interrupt()
                return
            }
            released = true
            out(p)
        }
    }
}
