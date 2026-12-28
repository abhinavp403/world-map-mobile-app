package dev.abhinav.worldmap.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val REGIONAL_INDICATOR_A = 0x1F1E6

/** Declared in the order the Countries screen lists them. */
@Serializable
enum class Continent(val label: String) {
    @SerialName("Africa") AFRICA("Africa"),
    @SerialName("Asia") ASIA("Asia"),
    @SerialName("Europe") EUROPE("Europe"),
    @SerialName("North America") NORTH_AMERICA("North America"),
    @SerialName("Oceania") OCEANIA("Oceania"),
    @SerialName("South America") SOUTH_AMERICA("South America"),
}

@Serializable
data class Country(
    val id: Int,
    val iso2: String,
    val name: String,
    val capital: String,
    val continent: Continent,
) {
    /** Regional-indicator letters, which fonts draw as the country's flag. */
    val flag: String
        get() = iso2.uppercase().map { String(Character.toChars(REGIONAL_INDICATOR_A + (it - 'A'))) }
            .joinToString("")
}
