package software.henrik.starwarsdemo.domain.util

import java.net.URI

object UrlIdParser {
    fun parse(url: String?): Int? {
        if (url == null) return null

        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        if (!uri.isAbsolute || uri.host == null) return null

        val lastSegment = uri.path
            ?.trimEnd('/')
            ?.substringAfterLast('/')
            ?: return null

        return lastSegment.toIntOrNull()?.takeIf { it > 0 }
    }
}