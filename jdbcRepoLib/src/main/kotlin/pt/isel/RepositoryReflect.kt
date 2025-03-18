package pt.isel

import java.sql.Connection
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.memberProperties

class RepositoryReflect<K : Any, T : Any>(
    private val connection: Connection,
    private val domainKlass: KClass<T>,
) : Repository<K, T> {
    override fun getById(id: K): T? {
       val tableName = getTableName()
       val pkProperty = getPkProperty()
       val pkColumnName = getColumnName(pkProperty)

       val sqlQuery = "SELECT * FROM $tableName WHERE $pkColumnName = ?"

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
            ?: throw IllegalArgumentException("TODO()")
    }

    private fun getPkProperty(): KProperty<*> {
        return domainKlass.memberProperties
            .firstOrNull { it.findAnnotation<Pk>() != null }

            ?: throw IllegalArgumentException("TODO()")
    }

    private fun getColumnName(property: KProperty<*>): String {
        val columnAnnotation = property.findAnnotation<Column>()
        return columnAnnotation?.name ?: property.name
    }
}


