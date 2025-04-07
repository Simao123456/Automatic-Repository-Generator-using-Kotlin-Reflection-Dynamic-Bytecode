package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import pt.isel.newdomain.dao.InterestRepositoryJdbc
import pt.isel.newdomain.Interest
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

val NEW_DB_URL = System.getenv("DB_URL") ?: throw Exception("Missing env var DB_URL")

class InterestRepositoryTest {
    private val connection: Connection = DriverManager.getConnection(NEW_DB_URL)
    private val repository: InterestRepositoryJdbc = InterestRepositoryJdbc(connection)
    private val interest = Interest(1, 1)

    @BeforeEach
    fun setup() {
        repository.deleteById(1, 1)
        repository.insert(interest)
    }

    @Test
    fun `retrieve an interest`() {
        val retrieved = repository.getById(1, 1)
        assertNotNull(retrieved)
    }

    @Test
    fun `delete an interest`() {
        repository.deleteById(interest.clientId, interest.propertyId)
        val retrieved = repository.getById(interest.clientId, interest.propertyId)
        assertNull(retrieved)
    }

    @Test
    fun `getAll should return all interests`() {
        val interests = repository.getAll()
        assertTrue(interests.isNotEmpty())
        assertTrue(interest in interests)
    }
}