package software.henrik.starwarsdemo.domain.util

object StringNormalizer {
    fun normalizeText(value: String?): String? = value
        ?.trim()
        ?.takeUnless { it.isEmpty() || it.equals("unknown", ignoreCase = true) || it.equals("n/a", ignoreCase = true) }

    fun parseInt(value: String?): Int? = normalizeText(value)?.toIntOrNull()

    fun parseLong(value: String?): Long? = normalizeText(value)?.toLongOrNull()

    fun parseDouble(value: String?): Double? = normalizeText(value)?.toDoubleOrNull()
}