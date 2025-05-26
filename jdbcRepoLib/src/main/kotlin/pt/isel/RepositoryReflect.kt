package pt.isel

import QueryableBuilder
import java.sql.Connection
import java.sql.ResultSet
import java.sql.Types
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties

open class RepositoryReflect<K : Any, T : Any>(
    protected val connection: Connection,
    private val domainKlass: KClass<T>,
) : Repository<K, T> {
    private val nestedRepoCache = mutableMapOf<KClass<*>, Repository<Any, Any>>()
    private val propertyCache = domainKlass.memberProperties
    private val constructorCache = domainKlass.constructors

    override fun getById(id: K): T? {
        val tableName = getTableName() ?: return null
        val pkProperty = getPkProperty(domainKlass) ?: return null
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
        val pkProperty = getPkProperty(domainKlass) ?: return
        val pkColumnName = getColumnName(pkProperty)
        val pkValue = pkProperty.getter.call(entity)

        val columns =
            propertyCache
                .filter { it != pkProperty }
                .joinToString(", ") { "${getColumnName(it)} = ?" }

        val sql = "UPDATE $tableName SET $columns WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            var index = 1
            propertyCache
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
                            val nestedType = getPkProperty(type) ?: return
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
        val pkProperty = getPkProperty(domainKlass) ?: return
        val pkColumnName = getColumnName(pkProperty)
        val sql = "DELETE FROM $tableName WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, id)
            stmt.executeUpdate()
        }
    }

    override fun findAll(): Queryable<T> {
        val tableName = getTableName() ?: throw IllegalStateException("Table name not found")
        return QueryableBuilder(
            connection = connection,
            baseQuery = "SELECT * FROM $tableName",
            domainKlass = domainKlass,
            mapper = ::mapFromResultSet,
            getColumnName = ::getColumnName,
        )
    }

    private fun getTableName(): String? = domainKlass.findAnnotation<Table>()?.name

    private fun getPkProperty(type: KClass<*>): KProperty<*>? = type.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null }

    private fun getColumnName(property: KProperty<*>): String {
        val constructor = constructorCache.firstOrNull() ?: return property.name
        val param = constructor.parameters.firstOrNull { it.name == property.name } ?: return property.name
        val column = param.findAnnotation<Column>()
        return column?.name ?: property.name
    }

    open fun mapColumnToValue(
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
                val fk = resultSet.getObject(columnName) ?: return null
                val nestedRepo =
                    nestedRepoCache.getOrPut(type) {
                        RepositoryReflect(connection, type as KClass<Any>)
                    }
                nestedRepo.getById(fk)
            }

            else -> resultSet.getObject(columnName)
        }
    }

    protected open fun <T : Any> mapFromResultSet(
        type: KClass<T>,
        resultSet: ResultSet,
    ): T? {
        val properties =
            propertyCache.associate { property ->
                val columnName = getColumnName(property)
                val value = mapColumnToValue(resultSet, property, columnName)
                property.name to value
            }
        val constructor =
            type.constructors.firstOrNull { ctor ->
                ctor.parameters.all { param -> properties.containsKey(param.name) }
            } ?: return null

        val args = constructor.parameters.associateWith { param -> properties[param.name] }

        return if (args.size == constructor.parameters.size) {
            // uses * spread operator to pass each argument individually
            constructor.call(*constructor.parameters.map { args[it] }.toTypedArray())
        } else {
            constructor.callBy(args)
        }
    }
}
