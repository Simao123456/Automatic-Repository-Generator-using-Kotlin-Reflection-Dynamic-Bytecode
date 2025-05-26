package pt.isel

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import pt.isel.chat.Channel
import pt.isel.chat.ChannelType
import pt.isel.chat.dao.ChannelRepositoryJdbc
import java.sql.Connection
import java.sql.DriverManager
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

val DB_URL = System.getenv("DB_URL") ?: throw Exception("Missing env var DB_URL")

class ChannelRepositoryTest {
    companion object {
        private val connection: Connection = DriverManager.getConnection(DB_URL)

        @JvmStatic
        fun repositories() =
            listOf<Repository<String, Channel>>(
                RepositoryReflect(connection, Channel::class),
                //   loadDynamicRepo(connection, Channel::class),
            )
    }

    private val channelRandom =
        Channel("Random", ChannelType.PRIVATE, System.currentTimeMillis(), false, 400, 50, false, 0L)

    @BeforeEach
    fun setup() {
        ChannelRepositoryJdbc(connection).run {
            deleteById("Random")
            insert(channelRandom)
        }
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `retrieve a channel`(repository: Repository<String, Channel>) {
        val retrieved = repository.getById("General")
        assertNotNull(retrieved)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `update a channel`(repository: Repository<String, Channel>) {
        val updatedChannel = channelRandom.copy(maxMembers = 200, isReadOnly = true)
        repository.update(updatedChannel)

        val retrieved = repository.getById(channelRandom.name)
        assertNotNull(retrieved)
        assertEquals(200, retrieved.maxMembers)
        assertEquals(true, retrieved.isReadOnly)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `delete a channel`(repository: Repository<String, Channel>) {
        repository.deleteById(channelRandom.name)
        val retrieved = repository.getById(channelRandom.name)
        assertNull(retrieved)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `getAll should return all channels`(repository: Repository<String, Channel>) {
        val channels: List<Channel> = repository.getAll()
        assertEquals(6, channels.size)
        assertTrue(channelRandom in channels)
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `findAll should be lazy and reflect inserted elements`(repository: Repository<String, Channel>) {
        val iterator =
            repository
                .findAll()
                .whereEquals(Channel::type, ChannelType.PUBLIC)
                .whereEquals(Channel::isReadOnly, true)
                .iterator()

        val surfChannel =
            Channel("Surf", ChannelType.PUBLIC, System.currentTimeMillis(), false, 400, 50, true, 0L)
        ChannelRepositoryJdbc(connection).insert(surfChannel)

        val names = iterator.asSequence().map { it.name }.toList()

        assertTrue("Support" in names, "Should contain 'Support'")
        assertTrue("Surf" in names, "Should contain 'Surf'")
        assertEquals(2, names.size, "Should contain exactly 2 channels")
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `findAll with filter should return matching channels`(repository: Repository<String, Channel>) {
        val result =
            repository
                .findAll()
                .whereEquals(Channel::type, ChannelType.PUBLIC)
                .toList()

        assertTrue(result.all { it.type == ChannelType.PUBLIC })
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `findAll with orderBy should return sorted results`(repository: Repository<String, Channel>) {
        val result =
            repository
                .findAll()
                .orderBy(Channel::name)
                .toList()

        assertTrue(result.zipWithNext { a, b -> a.name <= b.name }.all { it })
    }

    @ParameterizedTest
    @MethodSource("repositories")
    fun `findAll should reflect database changes when iterated`(repository: Repository<String, Channel>) {
        val query = repository.findAll().whereEquals(Channel::type, ChannelType.PRIVATE)

        val newChannel =
            Channel(
                "NewPrivate",
                ChannelType.PRIVATE,
                System.currentTimeMillis(),
                false,
                100,
                10,
                false,
                0L,
            )
        ChannelRepositoryJdbc(connection).insert(newChannel)

        val result = query.toList()
        assertTrue(result.any { it.name == "NewPrivate" })
    }
}
