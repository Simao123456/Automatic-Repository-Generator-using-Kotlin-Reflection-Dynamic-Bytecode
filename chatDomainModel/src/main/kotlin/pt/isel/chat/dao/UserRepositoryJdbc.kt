package pt.isel.chat.dao

import pt.isel.Queryable
import pt.isel.chat.User
import java.sql.Connection
import java.sql.Date
import java.sql.ResultSet

class UserRepositoryJdbc(
    private val connection: Connection,
) : UserRepository {
    fun insert(
        name: String,
        email: String,
        birthdate: Date,
    ) {
        val sql =
            """
            INSERT INTO users (name, email, birthdate)
            VALUES (?, ?, ?)
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, name)
            stmt.setString(2, email)
            stmt.setDate(3, birthdate)
            stmt.executeUpdate()
        }
    }

    override fun getById(id: Long): User? {
        val sql = "SELECT * FROM users WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setLong(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) mapRowToUser(rs) else null
        }
    }

    override fun getAll(): List<User> {
        val sql = "SELECT * FROM users"
        return connection.prepareStatement(sql).use { stmt ->
            stmt.executeQuery().use { rs ->
                val users = mutableListOf<User>()
                while (rs.next()) {
                    users.add(mapRowToUser(rs))
                }
                users
            }
        }
    }

    override fun update(entity: User) {
        val sql =
            """
            UPDATE users
            SET name = ?, email = ?, birthdate = ?
            WHERE id = ?
            """.trimIndent()

        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, entity.name)
            stmt.setString(2, entity.email)
            stmt.setDate(3, entity.birthdate)
            stmt.setLong(4, entity.id)
            stmt.executeUpdate()
        }
    }

    override fun deleteById(id: Long) {
        val sql = "DELETE FROM users WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setLong(1, id)
            stmt.executeUpdate()
        }
    }

    override fun findAll(): Queryable<User> {
        TODO("Not yet implemented")
    }

    private fun mapRowToUser(rs: ResultSet): User =
        User(
            id = rs.getLong("id"),
            name = rs.getString("name"),
            email = rs.getString("email"),
            birthdate = rs.getDate("birthdate"),
        )
}
