import pt.isel.Column
import pt.isel.Pk
import pt.isel.Table
import pt.isel.model.Music
import pt.isel.model.Playlist

@Table("events")
data class Event(
    @Pk val id: String,
    val name: String,
    val location: String,
    @Column("playlist_id") val playlist: Playlist,
    @Column("music_id") val music: Music
)
