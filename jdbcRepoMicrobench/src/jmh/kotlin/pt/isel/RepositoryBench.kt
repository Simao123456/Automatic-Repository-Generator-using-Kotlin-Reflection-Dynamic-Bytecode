@file:Suppress("ktlint:standard:no-wildcard-imports")

package pt.isel

import Event
import org.openjdk.jmh.annotations.*
import pt.isel.chat.Channel
import pt.isel.chat.dao.ChannelRepositoryJdbc
import pt.isel.chat.dao.EventRepositoryJdbc
import java.util.concurrent.TimeUnit

@BenchmarkMode(Mode.AverageTime) // Measure execution time per operation
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Benchmark)
open class RepositoryBench {
    //  private val connection = FakeConnection()
    private val channelConnection = FakeConnection { FakeChannelResultSet() }
    private val eventConnection = FakeConnection { FakeEventResultSet() }

    // Channel Repositories
    private val channelRepoJdbc = ChannelRepositoryJdbc(channelConnection)
    private val channelRepositoryReflect = RepositoryReflect<String, Channel>(channelConnection, Channel::class)
    private val channelRepositoryDynamic = loadDynamicRepo<String, Channel>(channelConnection, Channel::class)

    // Event Repositories
    private val eventRepoJdbc = EventRepositoryJdbc(eventConnection)
    private val eventRepositoryReflect = RepositoryReflect<String, Event>(eventConnection, Event::class)
    private val eventRepositoryDynamic = loadDynamicRepo<String, Event>(eventConnection, Event::class)

    // Channel Benchmarks
    @Benchmark
    fun benchRepositoryJdbcGetAllChannels(): List<Channel> = channelRepoJdbc.getAll()

    @Benchmark
    fun benchRepositoryReflectGetAllChannels(): List<Channel> = channelRepositoryReflect.getAll()

    @Benchmark
    fun benchRepositoryDynamicGetAllChannels(): List<Channel> = channelRepositoryDynamic.getAll()

    // Event Benchmarks
    @Benchmark
    fun benchRepositoryJdbcGetAllEvents(): List<Event> = eventRepoJdbc.getAll()

    @Benchmark
    fun benchRepositoryReflectGetAllEvents(): List<Event> = eventRepositoryReflect.getAll()

    @Benchmark
    fun benchRepositoryDynamicGetAllEvents(): List<Event> = eventRepositoryDynamic.getAll()
}
