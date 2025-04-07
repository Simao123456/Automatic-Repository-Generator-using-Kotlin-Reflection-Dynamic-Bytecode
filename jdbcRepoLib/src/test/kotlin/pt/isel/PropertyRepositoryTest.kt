package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import pt.isel.newdomain.dao.PropertyRepositoryJdbc
import pt.isel.newdomain.Property
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertNotNull
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

val NEW_DB_URL = System.getenv("DB_URL") ?: throw Exception("Missing env var DB_URL")

class PropertyRepositoryTest {
    private val connection: Connection = DriverManager.getConnection(NEW_DB_URL)
    private val repository: PropertyRepositoryJdbc = PropertyRepositoryJdbc(connection)
    private val propertyT2 = Property(1, "Apartamento T2 com vista mar", "Apartamento moderno a 5 minutos da praia.", 250000.00, "Porto", "APARTMENT", "FOR_SALE", 1)

    @BeforeEach
    fun setup() {
        repository.deleteById(1)
        repository.insert(propertyT2)
    }

    @Test
    fun `retrieve a property`() {
        val retrieved = repository.getById(1)
        assertNotNull(retrieved)
    }

    @Test
    fun `update a property`() {
        val updatedProperty = propertyT2.copy(price = 260000.00)
        repository.update(updatedProperty)

        val retrieved = repository.getById(propertyT2.id)
        assertNotNull(retrieved)
        assertEquals(260000.00, retrieved?.price)
    }

    @Test
    fun `delete a property`() {
        repository.deleteById(propertyT2.id)
        val retrieved = repository.getById(propertyT2.id)
        assertNull(retrieved)
    }

    @Test
    fun `getAll should return all properties`() {
        val properties = repository.getAll()
        assertTrue(properties.isNotEmpty())
        assertTrue(propertyT2 in properties)
    }
}