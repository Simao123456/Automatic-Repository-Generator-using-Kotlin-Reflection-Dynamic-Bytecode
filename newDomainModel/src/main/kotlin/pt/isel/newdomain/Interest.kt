package pt.isel.newdomain

import pt.isel.Column
import pt.isel.Pk
import pt.isel.Table

@Table("interests")
data class Interest(
    @Pk val clientId: Int,
    @Pk val propertyId: Int
)