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
        //sabe o que chamar
        val sql = "SELECT * FROM $tableName WHERE $pkColumnName = ?"

        connection
            .prepareStatement(sql)
            .use { preparedStatement ->
                // Aqui so para estabelecer conexao e passar o identificador que queremos no -> target (?)
                preparedStatement.setObject(1, id)
                val resultSet = preparedStatement.executeQuery()
                if (resultSet.next()) {
                    return mapFromResultSet(domainKlass, resultSet)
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
        val tableName = getTableName() ?: throw Exception("Table name not found")
        val pkProperty = getPkProperty() ?: throw Exception("Primary key property not found")
        val pkColumnName = getColumnName(pkProperty)
        val sql = "DELETE FROM $tableName WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, id)
            stmt.executeUpdate()
        }
    }

    private fun getTableName(): String? = domainKlass.findAnnotation<Table>()?.name

    private fun getPkProperty(): KProperty<*>? = domainKlass.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null }

    private fun getColumnName(property: KProperty<*>): String {
        val constructor = domainKlass.constructors.firstOrNull() ?: return property.name

        val param = constructor.parameters.firstOrNull { it.name == property.name } ?: return property.name

        val column = param.findAnnotation<Column>()
        return column?.name ?: property.name
    }

    private fun mapColumnToValue(resultSet: ResultSet, property: KProperty<*>,columnName: String,): Any? {
        val type = property.returnType.classifier as? KClass<*> ?: return resultSet.getObject(columnName)

        return when {
            type == String::class -> resultSet.getString(columnName)
            type == Int::class -> resultSet.getInt(columnName)
            type == Long::class -> resultSet.getLong(columnName)
            type == Boolean::class -> resultSet.getBoolean(columnName)
            type.java.isEnum ->
                type.java.enumConstants.firstOrNull {
                    (it as Enum<*>).name ==
                        resultSet.getString(
                            columnName,
                        )
                }
            type.isData -> mapFromResultSet(type, resultSet)
            else -> resultSet.getObject(columnName)
        }
    }

    private fun <T : Any> mapFromResultSet(type: KClass<T>, resultSet: ResultSet): T? {
        // set all properties with their values
        val properties =
            type.memberProperties.associate { property ->
                val columnName = getColumnName(property)
                val value = mapColumnToValue(resultSet, property, columnName)
                property.name to value
            }
        // check if all the constructor parameters match
        val constructor =
            type.constructors.firstOrNull { ctor ->
                ctor.parameters.all { param -> properties.containsKey(param.name) }
            } ?: return null

        val args = constructor.parameters.associateWith { param -> properties[param.name] }
        return constructor.callBy(args)
    }
}
