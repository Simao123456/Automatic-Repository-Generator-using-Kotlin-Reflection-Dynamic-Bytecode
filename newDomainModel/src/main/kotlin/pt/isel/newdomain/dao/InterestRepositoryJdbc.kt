package pt.isel.newdomain.dao

import pt.isel.newdomain.Interest
import java.sql.Connection

class InterestRepositoryJdbc(private val connection: Connection) {

    fun insert(interest: Interest) {
        val sql = "INSERT INTO interests (client_id, property_id) VALUES (?, ?)"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, interest.clientId)
            stmt.setInt(2, interest.propertyId)
            stmt.executeUpdate()
        }
    }

    fun deleteById(clientId: Int, propertyId: Int) {
        val sql = "DELETE FROM interests WHERE client_id = ? AND property_id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, clientId)
            stmt.setInt(2, propertyId)
            stmt.executeUpdate()
        }
    }

    fun getById(clientId: Int, propertyId: Int): Interest? {
        val sql = "SELECT * FROM interests WHERE client_id = ? AND property_id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, clientId)
            stmt.setInt(2, propertyId)
            val rs = stmt.executeQuery()
            return if (rs.next()) {
                Interest(
                    clientId = rs.getInt("client_id"),
                    propertyId = rs.getInt("property_id")
                )
            } else {
                null
            }
        }
    }

    fun getAll(): List<Interest> {
        val sql = "SELECT * FROM interests"
        connection.prepareStatement(sql).use { stmt ->
            val rs = stmt.executeQuery()
            val interests = mutableListOf<Interest>()
            while (rs.next()) {
                interests.add(
                    Interest(
                        clientId = rs.getInt("client_id"),
                        propertyId = rs.getInt("property_id")
                    )
                )
            }
            return interests
        }
    }
}
