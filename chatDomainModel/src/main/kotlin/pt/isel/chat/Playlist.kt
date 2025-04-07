package pt.isel.model


import pt.isel.Pk
import pt.isel.Table
import pt.isel.chat.PlaylistVisibility


@Table("playlists")
data class Playlist(
    @Pk val id: String,
    val name: String,
    val visibility: PlaylistVisibility
)