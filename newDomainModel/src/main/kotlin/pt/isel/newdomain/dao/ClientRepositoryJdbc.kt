package pt.isel.newdomain.dao

import pt.isel.newdomain.Client
import java.sql.Connection

class ClientRepositoryJdbc(private val connection: Connection) {

    fun insert(client: Client) {
        val sql = "INSERT INTO clients (id, name, email, phone, age) VALUES (?, ?, ?, ?, ?)"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, client.id)
            stmt.setString(2, client.name)
            stmt.setString(3, client.email)
            stmt.setString(4, client.phone)
            stmt.setInt(5, client.age)
            stmt.executeUpdate()
        }
    }

    fun update(client: Client) {
        val sql = "UPDATE clients SET name = ?, email = ?, phone = ?, age = ? WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, client.name)
            stmt.setString(2, client.email)
            stmt.setString(3, client.phone)
            stmt.setInt(4, client.age)
            stmt.setInt(5, client.id)
            stmt.executeUpdate()
        }
    }

    fun deleteById(id: Int) {
        val sql = "DELETE FROM clients WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            stmt.executeUpdate()
        }
    }

    fun getById(id: Int): Client? {
        val sql = "SELECT * FROM clients WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) {
                Client(
                    id = rs.getInt("id"),
                    name = rs.getString("name"),
                    email = rs.getString("email"),
                    phone = rs.getString("phone"),
                    age = rs.getInt("age")
                )
            } else {
                null
            }
        }
    }

    fun getAll(): List<Client> {
        val sql = "SELECT * FROM clients"
        connection.prepareStatement(sql).use { stmt ->
            val rs = stmt.executeQuery()
            val clients = mutableListOf<Client>()
            while (rs.next()) {
                clients.add(
                    Client(
                        id = rs.getInt("id"),
                        name = rs.getString("name"),
                        email = rs.getString("email"),
                        phone = rs.getString("phone"),
                        age = rs.getInt("age")
                    )
                )
            }
            return clients
        }
    }
}
