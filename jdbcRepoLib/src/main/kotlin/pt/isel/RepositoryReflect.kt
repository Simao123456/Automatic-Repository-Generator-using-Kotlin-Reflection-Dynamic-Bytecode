package pt.isel

import java.sql.Connection
import java.sql.ResultSet
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties

class RepositoryReflect<K : Any, T : Any>(
    private val connection: Connection,
    private val domainKlass: KClass<T>,
) : Repository<K, T> {
    override fun getById(id: K): T? {
        val tableName = getTableName() ?: return null
        val pkProperty = getPkProperty() ?: return null
        val pkColumnName = getColumnName(pkProperty) ?: return null
        val sql = "SELECT * FROM $tableName WHERE $pkColumnName = ?"

        connection
            .prepareStatement(sql)
            .use { stmt ->
                // Aqui so para estabelecer conexao e passar o identificador que queremos no -> target (?)
                stmt.setObject(1, id)
                val resultSet = stmt.executeQuery()

                if (resultSet.next()) {
                    // set all properties with their values
                    val properties =
                        domainKlass.memberProperties.associate { property ->
                            val columnName = getColumnName(property)
                            val value = mapColumnValue(resultSet, property, columnName)// Talvez fazer o que o stor tem na função mapRowToChannel do ficheiro ChannelRepositoryJdbc
                            property.name to value
                        }
                    // check if all the constructor parameters match
                    val constructor =
                        domainKlass.constructors.firstOrNull { constructor ->
                            constructor.parameters.all { param ->
                                properties.containsKey(param.name)
                            }
                        } ?: return null
                    val constructorArgs = constructor.parameters.associateWith { param -> properties[param.name] }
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

    private fun getTableName(): String? = domainKlass.findAnnotation<Table>()?.name

    private fun getPkProperty(): KProperty<*>? = domainKlass.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null }

    private fun getColumnName(property: KProperty<*>): String {
        val constructor = domainKlass.constructors.firstOrNull() ?: return property.name

        val param = constructor.parameters.firstOrNull { it.name == property.name } ?: return property.name

        val column = param.findAnnotation<Column>()
        return column?.name ?: property.name
    }

    private fun mapColumnValue(resultSet: ResultSet, property: KProperty<*>, columnName: String): Any? {
        return when (property.returnType.classifier) {
            String::class -> resultSet.getString(columnName)
            Int::class -> resultSet.getInt(columnName)
            Long::class -> resultSet.getLong(columnName)
            Boolean::class -> resultSet.getBoolean(columnName)
            else -> null
        }
    }
}
