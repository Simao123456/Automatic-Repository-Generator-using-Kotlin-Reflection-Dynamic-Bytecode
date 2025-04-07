package pt.isel.newdomain.dao

import pt.isel.newdomain.Property
import java.sql.Connection

class PropertyRepositoryJdbc(private val connection: Connection) {

    fun insert(property: Property) {
        val sql = "INSERT INTO properties (id, title, description, price, location, type, status, broker_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, property.id)
            stmt.setString(2, property.title)
            stmt.setString(3, property.description)
            stmt.setDouble(4, property.price)
            stmt.setString(5, property.location)
            stmt.setString(6, property.type.toString())
            stmt.setString(7, property.status.toString())
            stmt.setInt(8, property.brokerId)
            stmt.executeUpdate()
        }
    }

    fun update(property: Property) {
        val sql = "UPDATE properties SET title = ?, description = ?, price = ?, location = ?, type = ?, status = ?, broker_id = ? WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setString(1, property.title)
            stmt.setString(2, property.description)
            stmt.setDouble(3, property.price)
            stmt.setString(4, property.location)
            stmt.setString(5, property.type.toString())
            stmt.setString(6, property.status.toString())
            stmt.setInt(7, property.brokerId)
            stmt.setInt(8, property.id)
            stmt.executeUpdate()
        }
    }

    fun deleteById(id: Int) {
        val sql = "DELETE FROM properties WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            stmt.executeUpdate()
        }
    }

    fun getById(id: Int): Property? {
        val sql = "SELECT * FROM properties WHERE id = ?"
        connection.prepareStatement(sql).use { stmt ->
            stmt.setInt(1, id)
            val rs = stmt.executeQuery()
            return if (rs.next()) {
                Property(
                    id = rs.getInt("id"),
                    title = rs.getString("title"),
                    description = rs.getString("description"),
                    price = rs.getDouble("price"),
                    location = rs.getString("location"),
                    type = rs.getString("type"),
                    status = rs.getString("status"),
                    brokerId = rs.getInt("broker_id")
                )
            } else {
                null
            }
        }
    }

    fun getAll(): List<Property> {
        val sql = "SELECT * FROM properties"
        connection.prepareStatement(sql).use { stmt ->
            val rs = stmt.executeQuery()
            val properties = mutableListOf<Property>()
            while (rs.next()) {
                properties.add(
                    Property(
                        id = rs.getInt("id"),
                        title = rs.getString("title"),
                        description = rs.getString("description"),
                        price = rs.getDouble("price"),
                        location = rs.getString("location"),
                        type = rs.getString("type"),
                        status = rs.getString("status"),
                        brokerId = rs.getInt("broker_id")
                    )
                )
            }
            return properties
        }
    }
}