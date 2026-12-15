package io.github.draumaz.lexeme.ui

/** A search handed to the UI from outside the app. [id] distinguishes repeated identical text. */
data class SearchRequest(val id: Long, val text: String)

private val SharedWhitespace = Regex("\\s+")

/** Shared text flattened to the single search line the field accepts; null when nothing remains. */
internal fun sharedSearchQuery(raw: String): String? =
    raw.trim().replace(SharedWhitespace, " ").takeIf { it.isNotEmpty() }
