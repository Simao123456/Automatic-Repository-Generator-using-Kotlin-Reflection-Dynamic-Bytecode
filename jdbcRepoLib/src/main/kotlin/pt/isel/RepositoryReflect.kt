package pt.isel

import java.sql.Connection
import java.sql.ResultSet
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor

class RepositoryReflect<K : Any, T : Any>(
    private val connection: Connection,
    private val domainKlass: KClass<T>,
) : Repository<K, T> {
    override fun getById(id: K): T? {
        val tableName = getTableName() ?: return null
        val pkProperty = getPkProperty() ?: return null
        val pkColumnName = getColumnName(pkProperty.name, domainKlass)

        val joins = buildJoinClauses(domainKlass).joinToString(" ")

        val sql =
            """
            SELECT * 
            FROM $tableName m
            $joins
            WHERE m.$pkColumnName = ?
            """.trimIndent()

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
        TODO("Not yet implemented")
    }

    override fun update(entity: T) {
        TODO("Not yet implemented")
    }

    override fun deleteById(id: K) {
        val tableName = getTableName() ?: throw Exception("Table name not found")
        val pkProperty = getPkProperty() ?: throw Exception("Primary key property not found")
        val pkColumnName = getColumnName(pkProperty.name, domainKlass)
        val sql = "DELETE FROM $tableName WHERE $pkColumnName = ?"

        connection.prepareStatement(sql).use { stmt ->
            stmt.setObject(1, id)
            stmt.executeUpdate()
        }
    }

    private fun getTableName(): String? = domainKlass.findAnnotation<Table>()?.name

    private fun getPkProperty(): KProperty<*>? = domainKlass.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null }

    private fun getColumnName(
        name: String?,
        owner: KClass<*>,
    ): String {
        val constructor = owner.primaryConstructor ?: return name ?: "<unknown>"
        val param = constructor.parameters.firstOrNull { it.name == name } ?: return name ?: "<unknown>"

        val index = constructor.parameters.indexOf(param)
        val javaCtor = owner.java.declaredConstructors.firstOrNull() ?: return name ?: "<unknown>"
        val javaParam = javaCtor.parameters.getOrNull(index) ?: return name ?: "<unknown>"

        val column = javaParam.getAnnotation(Column::class.java)
        return column?.name ?: name ?: "<unknown>"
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

            type.isData -> mapFromResultSet(type, resultSet)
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
                val columnName = getColumnName(property.name, type)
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

    private fun buildJoinClauses(
        domainKlass: KClass<*>,
        rootAlias: String = "m",
    ): List<String> {
        val joins = mutableListOf<String>()
        val constructor = domainKlass.primaryConstructor ?: return emptyList()

        for (param in constructor.parameters) {
            val nestedType = param.type.classifier as? KClass<*> ?: continue
            if (!nestedType.isData || nestedType.java.isEnum) continue

            val fkColumn = getColumnName(param.name, domainKlass) ?: continue
            val nestedTable = nestedType.findAnnotation<Table>()?.name ?: continue
            val pkProp = nestedType.memberProperties.firstOrNull { it.findAnnotation<Pk>() != null } ?: continue
            val pkColumn = getColumnName(pkProp.name, nestedType)

            val joinAlias = param.name?.firstOrNull()?.toString() ?: continue
            joins += "JOIN $nestedTable $joinAlias ON $rootAlias.$fkColumn = $joinAlias.$pkColumn"
        }

        return joins
    }
}
