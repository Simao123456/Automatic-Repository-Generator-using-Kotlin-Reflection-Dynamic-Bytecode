import pt.isel.Queryable
import java.sql.Connection
import java.sql.ResultSet
import kotlin.reflect.KClass
import kotlin.reflect.KProperty
import kotlin.reflect.KProperty1

class QueryableBuilder<T : Any>(
    private val connection: Connection,
    private val baseQuery: String,
    private val domainKlass: KClass<T>,
    private val mapper: (KClass<T>, ResultSet) -> T?,
    private val getColumnName: (KProperty<*>) -> String,
) : Queryable<T> {
    private val filters = mutableListOf<Pair<String, *>>()
    private val orderings = mutableListOf<String>()

    override fun <V> whereEquals(
        prop: KProperty1<T, V>,
        value: V,
    ): Queryable<T> {
        val newBuilder =
            QueryableBuilder(this.connection, this.baseQuery, this.domainKlass, this.mapper, this.getColumnName)

        newBuilder.filters.addAll(this.filters)
        newBuilder.orderings.addAll(this.orderings)
        newBuilder.filters.add(getColumnName(prop) to value)

        return newBuilder
    }

    override fun <V> orderBy(prop: KProperty1<T, V>): Queryable<T> {
        val newBuilder =
            QueryableBuilder(this.connection, this.baseQuery, this.domainKlass, this.mapper, this.getColumnName)

        newBuilder.filters.addAll(this.filters)
        newBuilder.orderings.addAll(this.orderings)
        newBuilder.orderings.add(prop.name)

        return newBuilder
    }

    override fun iterator(): Iterator<T> =
        sequence {
            val queryBuilder = StringBuilder(baseQuery)
            if (filters.isNotEmpty()) {
                queryBuilder.append(" WHERE ")
                queryBuilder.append(filters.joinToString(" AND ") { "${it.first} = ?" })
            }
            if (orderings.isNotEmpty()) {
                queryBuilder.append(" ORDER BY ")
                queryBuilder.append(orderings.joinToString(", "))
            }

            val stmt = connection.prepareStatement(queryBuilder.toString())
            filters.forEachIndexed { i, (_, value) ->
                when (value) {
                    is Enum<*> -> stmt.setObject(i + 1, value.name, java.sql.Types.OTHER)
                    is Boolean -> stmt.setBoolean(i + 1, value)
                    is Int -> stmt.setInt(i + 1, value)
                    is Long -> stmt.setLong(i + 1, value)
                    is String -> stmt.setString(i + 1, value)
                    else -> stmt.setObject(i + 1, value)
                }
            }
            val rs = stmt.executeQuery()
            while (rs.next()) {
                yield(mapper(domainKlass, rs) as T)
            }

            rs.close()
            stmt.close()
        }.iterator()
}
