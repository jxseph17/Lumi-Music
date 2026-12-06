package com.lumi.music.ui

import androidx.compose.ui.graphics.Color

data class GenreCard(val label: String, val apiGenre: String, val query: String, val colors: List<Color>)

/** Curated genres mapped to Audius genre names and a search fallback. */
val GENRES = listOf(
    GenreCard("Reguetón", "Latin", "reggaeton", listOf(Color(0xFFFF4E8B), Color(0xFF7A2FFF))),
    GenreCard("Trap latino", "Trap", "trap latino", listOf(Color(0xFF232526), Color(0xFF7F00FF))),
    GenreCard("Urbana", "Latin", "musica urbana", listOf(Color(0xFF11998E), Color(0xFF38EF7D))),
    GenreCard("Pop", "Pop", "pop", listOf(Color(0xFFFF2D87), Color(0xFFFF8A3D))),
    GenreCard("Electrónica", "Electronic", "electronic", listOf(Color(0xFF00D2FF), Color(0xFF3A7BD5))),
    GenreCard("Rap", "Hip-Hop/Rap", "rap", listOf(Color(0xFFFF8008), Color(0xFF232526))),
    GenreCard("Hip-hop", "Hip-Hop/Rap", "hip hop", listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))),
    GenreCard("Bachata", "Latin", "bachata", listOf(Color(0xFF4776E6), Color(0xFF8E54E9))),
    GenreCard("Salsa", "Latin", "salsa", listOf(Color(0xFFFF512F), Color(0xFFDD2476))),
    GenreCard("Internacional", "Pop", "top hits", listOf(Color(0xFF36D1DC), Color(0xFF5B86E5))),
    GenreCard("Lanzamientos", "", "new releases", listOf(Color(0xFFEB3349), Color(0xFF1B1B2F))),
    GenreCard("Romántica", "R&B/Soul", "romantic", listOf(Color(0xFF9D50BB), Color(0xFFE94057)))
)
