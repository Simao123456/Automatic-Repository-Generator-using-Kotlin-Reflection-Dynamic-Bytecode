package pt.isel

import Event
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EventRepositoryTest {
    private val connection: Connection = DriverManager.getConnection(DB_URL)
    private val repository: Repository<String, Event> =
        RepositoryReflect(connection, Event::class)

    @Test
    fun `getAll should return all events`() {
        val events = repository.getAll()
        assertEquals(2, events.size)
    }

    @Test
    fun `getById should retrieve specific event`() {
        val event = repository.getById("e1")
        assertNotNull(event)
        assertEquals("Summer Festival", event.name)
        assertEquals("Lisbon", event.location)
        assertEquals("Party Mix", event.playlist.name)
        assertEquals("Bohemian Rhapsody", event.music.title)
    }

    @Test
    fun `update should modify the event`() {
        val original = repository.getById("e1")!!
        val updated = original.copy(location = "Algarve")
        repository.update(updated)

        val retrieved = repository.getById("e1")
        assertNotNull(retrieved)
        assertEquals("Algarve", retrieved.location)
    }

    @Test
    fun `delete should remove an event`() {
        val insertSql =
            """
            INSERT INTO events (id, name, location, playlist_id, music_id)
            VALUES ('e_new', 'Test Event', 'Test Location', 'p1', 'm2')
            """.trimIndent()

        connection.prepareStatement(insertSql).use { stmt ->
            stmt.executeUpdate()
        }

        val initialSize = repository.getAll().size
        repository.deleteById("e2")
        val afterDelete = repository.getAll().size

        assertEquals(initialSize - 1, afterDelete)
        assertNull(repository.getById("e2"))
    }
}
