package software.henrik.starwarsdemo.domain.util

import java.util.Locale

object SearchQueryNormalizer {
    private val whitespace = Regex("\\s+")

    fun normalize(query: String): String = query
        .trim()
        .replace(whitespace, " ")
        .lowercase(Locale.ROOT)
}