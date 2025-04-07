package pt.isel.newdomain

import pt.isel.Pk
import pt.isel.Table

@Table("brokers")
data class Broker(
    @Pk val id: Int,
    val name: String,
    val email: String,
    val company: String
)