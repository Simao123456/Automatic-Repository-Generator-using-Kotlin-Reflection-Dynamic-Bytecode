package pt.isel

import org.openjdk.jmh.annotations.*
import pt.isel.chat.Channel
import pt.isel.chat.dao.ChannelRepositoryJdbc
import java.util.concurrent.TimeUnit

@BenchmarkMode(Mode.AverageTime) // Measure execution time per operation
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
open class RepositoryBench {
    private val connection = FakeConnection()

    private val repoJdbc = ChannelRepositoryJdbc(connection)

    private val repoReflect = RepositoryReflect<String, Channel>(connection, Channel::class)

    private var repoDyn: Repository<String, Channel> = loadDynamicRepo<String, Channel>(connection, Channel::class)

    @Benchmark
    fun benchRepositoryJdbcGetAllChannels(): List<Channel> = repoJdbc.getAll()

    @Benchmark
    fun benchRepositoryReflectGetAllChannels(): List<Channel> = repoReflect.getAll()

    @Benchmark
    fun benchRepositoryDynamicGetAllChannels(): List<Channel> = repoDyn.getAll()
}
