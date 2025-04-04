package pt.isel

import java.sql.Connection
import java.sql.ResultSet
import java.sql.Types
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
        val pkColumnName = getColumnName(pkProperty)

        val sql = "SELECT * FROM $tableName WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, id)
            val resultSet = stmt.executeQuery()
            if (resultSet.next()) {
                return mapFromResultSet(domainKlass, resultSet)
            }
        }

        return null
    }

    override fun getAll(): List<T> {
        val tableName = getTableName()
        val sql = "SELECT * FROM $tableName"
        val list = mutableListOf<T>()

        connection.prepareStatement(sql).use { stmt ->
            val resultSet = stmt.executeQuery()
            while (resultSet.next()) {
                mapFromResultSet(domainKlass, resultSet)?.let { it ->
                    list.add(it)
                }
            }
        }
        return list
    }

    override fun update(entity: T) {
        val tableName = getTableName() ?: return
        val pkProperty = getPkProperty() ?: return
        val pkColumnName = getColumnName(pkProperty)
        val pkValue = pkProperty.getter.call(entity)

        val columns =
            domainKlass.memberProperties
                .filter { it != pkProperty }
                .joinToString(", ") { "${getColumnName(it)} = ?" }

        val sql = "UPDATE $tableName SET $columns WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            var index = 1
            domainKlass.memberProperties
                .filter { it != pkProperty }
                .forEach { property ->
                    val value = property.getter.call(entity)
                    val type = property.returnType.classifier
                    when {
                        type == null -> return
                        type is KClass<*> && type.java.isEnum ->
                            stmt.setObject(
                                index++,
                                (value as Enum<*>).name,
                                Types.OTHER,
                            )

                        type is KClass<*> && type.isData -> {
                            val nestedType =
                                type.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null }
                                    ?: return
                            stmt.setObject(index++, nestedType.getter.call(value))
                        }

                        else -> stmt.setObject(index++, value)
                    }
                }

            stmt.setObject(index, pkValue)
            stmt.executeUpdate()
        }
    }

    override fun deleteById(id: K) {
        val tableName = getTableName() ?: return
        val pkProperty = getPkProperty() ?: return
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

    private fun mapColumnToValue(
        resultSet: ResultSet,
        property: KProperty<*>,
        columnName: String,
    ): Any? {
        val type = property.returnType.classifier as? KClass<*> ?: return resultSet.getObject(columnName)

        return when {
            type == String::class -> resultSet.getString(columnName)
            type == Int::class -> resultSet.getInt(columnName)
            type == Long::class -> resultSet.getLong(columnName)
            type == Boolean::class -> resultSet.getBoolean(columnName)
            type.java.isEnum ->
                type.java.enumConstants.firstOrNull {
                    (it as Enum<*>).name == resultSet.getString(columnName)
                }

            type.isData -> {
                // ir buscar a chave estrangeira
                val fk = resultSet.getObject(columnName) ?: return null
                val nestedRepo = RepositoryReflect<Any, T>(connection, type as KClass<T>)
                nestedRepo.getById(fk)
            }

            else -> resultSet.getObject(columnName)
        }
    }

    private fun <T : Any> mapFromResultSet(
        type: KClass<T>,
        resultSet: ResultSet,
    ): T? {
        // set all properties with their values
        val properties =
            type.memberProperties.associate { property ->
                val columnName = getColumnName(property)
                val value = mapColumnToValue(resultSet, property, columnName)
                property.name to value
            }

        val constructor =
            type.constructors.firstOrNull { ctor ->
                ctor.parameters.all { param -> properties.containsKey(param.name) }
            } ?: return null

        val args = constructor.parameters.associateWith { param -> properties[param.name] }
        return constructor.callBy(args)
    }
}
