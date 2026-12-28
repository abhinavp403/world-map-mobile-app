package dev.abhinav.worldmap.domain

enum class Rank(val from: Int, val title: String, val emoji: String) {
    NEWCOMER(0, "Newcomer", "🐣"),
    TRAVELLER(5, "Traveller", "🎒"),
    EXPLORER(20, "Explorer", "🧭"),
    NAVIGATOR(50, "Navigator", "⛵"),
    GLOBETROTTER(100, "Globetrotter", "✈️"),
    CARTOGRAPHER(150, "Cartographer", "🗺️"),
    WORLD_MASTER(199, "World master", "👑"),
}

data class LearningProgress(val learned: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else learned / total.toFloat()
    val rank: Rank get() = Rank.entries.last { learned >= it.from }

    /** What to aim for next. */
    val encouragement: String
        get() {
            val next = Rank.entries.getOrNull(rank.ordinal + 1)
                ?: return "You know every country in the world!"
            if (learned == 0) return "Learn your first country today!"
            val missing = next.from - learned
            return "$missing more to become ${if (next == Rank.EXPLORER) "an" else "a"} ${next.title}"
        }
}
