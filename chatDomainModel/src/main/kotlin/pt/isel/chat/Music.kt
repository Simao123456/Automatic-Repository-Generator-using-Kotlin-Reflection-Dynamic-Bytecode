package pt.isel.model

import pt.isel.Pk
import pt.isel.Table
import pt.isel.chat.MusicGenre

@Table("music")
data class Music(
    @Pk val id: String,
    val title: String,
    val artist: String,
    val genre: MusicGenre
)