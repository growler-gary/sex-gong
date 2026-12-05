package com.shaun.sexgong

data class PositionOption(
    val id: String,
    val label: String,
    val blurb: String,
    /** Simple emoji / glyph stand-in for outline art in v1 */
    val glyph: String,
)

object Positions {
    val all: List<PositionOption> = listOf(
        PositionOption("none", "Just the gong", "No commentary. Pure ceremony.", "🔔"),
        PositionOption("classic", "Classic", "The standards never die.", "🧍"),
        PositionOption("the_fold", "The Fold", "Origami, but make it romantic.", "📐"),
        PositionOption("vertical_diplomacy", "Vertical Diplomacy", "Standing negotiations.", "🚪"),
        PositionOption("morning_briefing", "Morning Briefing", "Agenda item one.", "☀️"),
        PositionOption("interrupted_by_cat", "Interrupted by Cat", "The true final boss.", "🐈"),
        PositionOption("encore", "Encore", "The crowd demanded it.", "♻️"),
        PositionOption("the_diplomat", "The Diplomat", "Careful, considered, effective.", "🤝"),
        PositionOption("missionary_impossible", "Missionary Impossible", "Should you choose to accept it.", "🕵️"),
        PositionOption("couch_congress", "Couch Congress", "Bipartisan seating arrangement.", "🛋️"),
    )

    fun byId(id: String?): PositionOption =
        all.firstOrNull { it.id == id } ?: all.first()
}
