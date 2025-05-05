package pt.isel

import Event
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EventRepositoryTest {
    companion object {
        private val connection: Connection = DriverManager.getConnection(DB_URL)

        @JvmStatic
        fun repositories() =
            listOf<Repository<String, Event>>(
                RepositoryReflect(connection, Event::class),
                loadDynamicRepo(connection, Event::class),
            )
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `getAll should return all events`(repository: Repository<String, Event>) {
        val events = repository.getAll()
        assertEquals(2, events.size)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `getById should retrieve specific event`(repository: Repository<String, Event>) {
        val event = repository.getById("e1")
        assertNotNull(event)
        assertEquals("Summer Festival", event.name)
        assertEquals("Party Mix", event.playlist.name)
        assertEquals("Bohemian Rhapsody", event.music.title)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `update should modify the event`(repository: Repository<String, Event>) {
        val original = repository.getById("e1")!!
        val updated = original.copy(location = "Algarve")
        repository.update(updated)

        val retrieved = repository.getById("e1")
        assertNotNull(retrieved)
        assertEquals("Algarve", retrieved.location)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `delete should remove an event`(repository: Repository<String, Event>) {
        val uniqueId = "e_new_${System.currentTimeMillis()}"
        val insertSql =
            """
            INSERT INTO events (id, name, location, playlist_id, music_id)
            VALUES (?, 'Test Event', 'Test Location', 'p1', 'm2')
            """.trimIndent()

        connection.prepareStatement(insertSql).use { stmt ->
            stmt.setString(1, uniqueId)
            stmt.executeUpdate()
        }

        val initialSize = repository.getAll().size
        repository.deleteById(uniqueId)
        val afterDelete = repository.getAll().size
        assertEquals(initialSize - 1, afterDelete)
        assertNull(repository.getById(uniqueId))
    }
}
