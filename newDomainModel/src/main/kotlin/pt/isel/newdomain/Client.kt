package pt.isel.newdomain

import pt.isel.Column
import pt.isel.Pk
import pt.isel.Table

@Table("clients")
data class Client(
    @Pk val id: Int,
    val name: String,
    val email: String,
    val phone: String,
    val age: Int
)