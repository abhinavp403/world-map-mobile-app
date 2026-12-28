package dev.abhinav.worldmap.domain

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

private val combiningMarks = Regex("\\p{Mn}+")

/** Lower-cases and strips accents, so "Sao Tome" and "São Tomé" compare equal. */
fun searchKey(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace('’', '\'')
        .lowercase(Locale.ROOT)

/** Countries whose name or capital contains [query]; all of them when it is blank. */
fun List<Country>.search(query: String): List<Country> {
    val key = searchKey(query.trim())
    if (key.isEmpty()) return this
    return filter { key in searchKey(it.name) || key in searchKey(it.capital) }
}

fun List<Country>.sortedByName(): List<Country> =
    sortedWith(compareBy(Collator.getInstance(Locale.ENGLISH)) { it.name })
