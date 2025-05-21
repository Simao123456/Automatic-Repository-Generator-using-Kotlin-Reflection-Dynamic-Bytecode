package pt.isel.chat.dao

import pt.isel.Queryable
import pt.isel.chat.Message
import java.sql.Connection
import java.sql.ResultSet

class MessageRepositoryJdbc(
    private val connection: Connection,
    private val userRepository: UserRepositoryJdbc,
    private val channelRepository: ChannelRepositoryJdbc,
) : MessageRepository {
    override fun getById(id: Long): Message? {
        val sql = "SELECT * FROM messages WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setLong(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) mapRowToMessage(rs) else null
        }
    }

    override fun getAll(): List<Message> {
        val sql = "SELECT * FROM messages"
        return connection.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs ->
                val messages = mutableListOf<Message>()
                while (rs.next()) {
                    messages.add(mapRowToMessage(rs))
                }
                messages
            }
        }
    }

    override fun update(entity: Message) {
        val sql =
            """
            UPDATE messages
            SET content = ?, timestamp = ?, user_id = ?, channel_name = ?
            WHERE id = ?
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, entity.content)
            stmt.setLong(2, entity.timestamp)
            stmt.setLong(3, entity.user.id)
            stmt.setString(4, entity.channel.name)
            stmt.setLong(5, entity.id)
            stmt.executeUpdate()
        }
    }

    override fun deleteById(id: Long) {
        val sql = "DELETE FROM messages WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setLong(1, id)
            stmt.executeUpdate()
        }
    }

    override fun findAll(): Queryable<Message> {
        TODO("Not yet implemented")
    }

    private fun mapRowToMessage(rs: ResultSet): Message {
        val userId = rs.getLong("user_id")
        val channelName = rs.getString("channel_name")
        val user = userRepository.getById(userId) ?: error("User $userId not found")
        val channel = channelRepository.getById(channelName) ?: error("Channel $channelName not found")

        return Message(
            id = rs.getLong("id"),
            content = rs.getString("content"),
            timestamp = rs.getLong("timestamp"),
            user = user,
            channel = channel,
        )
    }
}
