package pt.isel

import java.sql.Connection
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.full.*

class RepositoryReflect<K : Any, T : Any>(
    private val connection: Connection,
    private val domainKlass: KClass<T>,
) : Repository<K, T> {

    override fun getById(id: K): T? {
        val tableName = getTableName()
        val pkProperty = getPkProperty()
        val pkColumnName = getColumnName(pkProperty)
        val sql = "SELECT * FROM $tableName WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt -> // Aqui so para estabelecer conexao e passar o identificador que queremos no -> target (?)
            stmt.setObject(1, id)
            val resultSet = stmt.executeQuery()

            if (resultSet.next()) {
                val properties = domainKlass.memberProperties.associate { property ->
                    val columnName = getColumnName(property)
                    val value =  // resultSet.getObject(columnName)  // Talvez fazer o que o stor tem na função mapRowToChannel do ficheiro ChannelRepositoryJdbc
                    property.name to value
                }
                val constructor = domainKlass.constructors.firstOrNull { constructor ->
                    constructor.parameters.all { param ->
                        properties.containsKey(param.name)
                    }
                } ?: throw Exception("qalquer cs")
                val constructorArgs = constructor.parameters.associate { param ->
                    param to properties[param.name]
                }
                return constructor.callBy(constructorArgs)
            }
        }
        return null
    }

    override fun getAll(): List<T> {
        TODO("Not yet implemented")
    }

    override fun update(entity: T) {
        TODO("Not yet implemented")
    }

    override fun deleteById(id: K) {
        TODO("Not yet implemented")
    }
    
    private fun getTableName(): String {
        val tableAnnotation = domainKlass.findAnnotation<Table>()
        return tableAnnotation?.name
            ?: throw Exception("TODO()")
    }

    private fun getPkProperty(): KProperty<*> {
        return domainKlass.memberProperties
            .firstOrNull { it.findAnnotation<Pk>() != null }
            ?: throw Exception("TODO()")
    }

    private fun getColumnName(property: KProperty<*>): String {
        val columnAnnotation = property.findAnnotations(::class).firstOrNull()
        return columnAnnotation?.name ?: property.name
    }

}


