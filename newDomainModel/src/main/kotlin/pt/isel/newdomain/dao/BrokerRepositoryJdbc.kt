package pt.isel.newdomain.dao

import pt.isel.newdomain.Broker
import java.sql.Connection

class BrokerRepositoryJdbc(private val connection: Connection) {

    fun insert(broker: Broker) {
        val sql = "INSERT INTO brokers (id, name, email, company) VALUES (?, ?, ?, ?)"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, broker.id)
            stmt.setString(2, broker.name)
            stmt.setString(3, broker.email)
            stmt.setString(4, broker.company)
            stmt.executeUpdate()
        }
    }

    fun update(broker: Broker) {
        val sql = "UPDATE brokers SET name = ?, email = ?, company = ? WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, broker.name)
            stmt.setString(2, broker.email)
            stmt.setString(3, broker.company.toString())
            stmt.setInt(4, broker.id)
            stmt.executeUpdate()
        }
    }

    fun deleteById(id: Int) {
        val sql = "DELETE FROM brokers WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            stmt.executeUpdate()
        }
    }

    fun getById(id: Int): Broker? {
        val sql = "SELECT * FROM brokers WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) {
                Broker(
                    id = rs.getInt("id"),
                    name = rs.getString("name"),
                    email = rs.getString("email"),
                    company = rs.getString("company")
                )
            } else {
                null
            }
        }
    }

    fun getAll(): List<Broker> {
        val sql = "SELECT * FROM brokers"
        connection.prepareStatement(sql).use { stmt ->
            val rs = stmt.executeQuery()
            val brokers = mutableListOf<Broker>()
            while (rs.next()) {
                brokers.add(
                    Broker(
                        id = rs.getInt("id"),
                        name = rs.getString("name"),
                        email = rs.getString("email"),
                        company = rs.getString("company"),

                    )
                )
            }
            return brokers
        }
    }
}