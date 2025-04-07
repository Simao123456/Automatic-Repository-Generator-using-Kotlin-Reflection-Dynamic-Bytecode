package pt.isel.newdomain

import pt.isel.Column
import pt.isel.Pk
import pt.isel.Table

@Table("properties")
data class Property(
    @Pk val id: Int,
    val title: String,
    val description: String,
    val price: Double,
    val location: String,
    val type: String,
    val status: String,
    @Column("broker_id") val brokerId: Int
)