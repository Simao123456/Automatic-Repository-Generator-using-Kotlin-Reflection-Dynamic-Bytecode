package pt.isel.chat.dao

import Event
import pt.isel.Queryable
import pt.isel.Repository
import pt.isel.chat.MusicGenre
import pt.isel.chat.PlaylistVisibility
import pt.isel.model.Music
import pt.isel.model.Playlist
import java.sql.Connection
import java.sql.ResultSet

class EventRepositoryJdbc(
    private val connection: Connection,
) : Repository<String, Event> {
    override fun getAll(): List<Event> {
        val sql =
            """
            SELECT 
                e.id as as id, e.name, e.location,
                p.id as playlist_id, p.name as name, p.visibility as playlist_visibility,
                m.id as music_id, m.title as title, m.artist, m.genre
            FROM events e
            JOIN playlists p ON e.playlist_id = p.id
            JOIN music m ON e.music_id = m.id
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs ->
                val events = mutableListOf<Event>()
                while (rs.next()) {
                    events.add(mapRowToEvent(rs))
                }
                return events
            }
        }
    }

    override fun findAll(): Queryable<Event> {
        TODO("Not yet implemented")
    }

    override fun getById(id: String): Event? {
        val sql =
            """
            SELECT 
                e.id as "event.id", e.name as "event.name", e.location as "event.location",
                p.id as "playlist.id", p.name as "playlist.name", p.visibility as "playlist.visibility",
                m.id as "music.id", m.title as "music.title", m.artist as "music.artist", m.genre as "music.genre"
            FROM events e
            JOIN playlists p ON e.playlist_id = p.id
            JOIN music m ON e.music_id = m.id
            WHERE e.id = ?
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) mapRowToEvent(rs) else null
        }
    }

    override fun update(entity: Event) {
        val sql =
            """
            UPDATE events 
            SET name = ?, location = ?, playlist_id = ?, music_id = ?
            WHERE id = ?
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, entity.name)
            stmt.setString(2, entity.location)
            stmt.setString(3, entity.playlist.id)
            stmt.setString(4, entity.music.id)
            stmt.setString(5, entity.id)
            stmt.executeUpdate()
        }
    }

    override fun deleteById(id: String) {
        val sql = "DELETE FROM events WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, id)
            stmt.executeUpdate()
        }
    }

    private fun mapRowToEvent(rs: ResultSet): Event =
        Event(
            id = rs.getString("id"),
            name = rs.getString("name"),
            location = rs.getString("location"),
            playlist =
                Playlist(
                    id = rs.getString("playlist_id"),
                    name = rs.getString("name"),
                    visibility = PlaylistVisibility.valueOf(rs.getString("visibility")),
                ),
            music =
                Music(
                    id = rs.getString("music_id"),
                    title = rs.getString("title"),
                    artist = rs.getString("artist"),
                    genre = MusicGenre.valueOf(rs.getString("genre")),
                ),
        )
}
