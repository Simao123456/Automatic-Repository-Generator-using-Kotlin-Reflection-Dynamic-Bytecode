package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import pt.isel.newdomain.dao.ClientRepositoryJdbc
import pt.isel.newdomain.Client
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertNotNull
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue



class ClientRepositoryTest {
    private val connection: Connection = DriverManager.getConnection(NEW_DB_URL)
    private val repository: ClientRepositoryJdbc = ClientRepositoryJdbc(connection)
    private val clientCarlos = Client(1, "Carlos Pinto", "carlos.pinto@gmail.com", "912345678", 44)

    @BeforeEach
    fun setup() {
        repository.deleteById(1)
        repository.insert(clientCarlos)
    }

    @Test
    fun `retrieve a client`() {
        val retrieved = repository.getById(1)
        assertNotNull(retrieved)
    }

    @Test
    fun `update a client`() {
        val updatedClient = clientCarlos.copy(email = "carlos.new@gmail.com")
        repository.update(updatedClient)

        val retrieved = repository.getById(clientCarlos.id)
        assertNotNull(retrieved)
        assertEquals("carlos.new@gmail.com", retrieved?.email)
    }

    @Test
    fun `delete a client`() {
        repository.deleteById(clientCarlos.id)
        val retrieved = repository.getById(clientCarlos.id)
        assertNull(retrieved)
    }

    @Test
    fun `getAll should return all clients`() {
        val clients = repository.getAll()
        assertTrue(clients.isNotEmpty())
        assertTrue(clientCarlos in clients)
    }
}