package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import pt.isel.newdomain.dao.BrokerRepositoryJdbc
import pt.isel.newdomain.Broker
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertNotNull
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

val NEW_DB_URL = System.getenv("DB_URL") ?: throw Exception("Missing env var DB_URL")

class BrokerRepositoryTest {
    private val connection: Connection = DriverManager.getConnection(NEW_DB_URL)
    private val repository: BrokerRepositoryJdbc = BrokerRepositoryJdbc(connection)
    private val brokerAna = Broker(1, "Ana Marques", "ana@realbrokers.com", "ERA")

    @BeforeEach
    fun setup() {
        repository.deleteById(1)
        repository.insert(brokerAna)
    }

    @Test
    fun `retrieve a broker`() {
        val retrieved = repository.getById(1)
        assertNotNull(retrieved)
    }

    @Test
    fun `update a broker`() {
        val updatedBroker = brokerAna.copy(email = "ana.new@realbrokers.com")
        repository.update(updatedBroker)

        val retrieved = repository.getById(brokerAna.id)
        assertNotNull(retrieved)
        assertEquals("ana.new@realbrokers.com", retrieved?.email)
    }

    @Test
    fun `delete a broker`() {
        repository.deleteById(brokerAna.id)
        val retrieved = repository.getById(brokerAna.id)
        assertNull(retrieved)
    }

    @Test
    fun `getAll should return all brokers`() {
        val brokers = repository.getAll()
        assertTrue(brokers.isNotEmpty())
        assertTrue(brokerAna in brokers)
    }
}