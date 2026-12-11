package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AsnDatabaseRefresherTest :
  ShouldSpec({
    val hetzner = AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")
    val amazon = AsnRecord(16509, "US", "AMAZON-02 - Amazon.com, Inc.")
    val config = AsnConfig(refreshInterval = 24.hours, retryInterval = 5.minutes)

    beforeTest {
      AsnRegistry.update(AsnDatabase(emptyList()))
    }

    afterSpec {
      AsnRegistry.update(AsnDatabase(emptyList()))
    }

    context("load") {
      should("put the database in the registry") {
        val refresher = AsnDatabaseRefresher({ database("5.9.0.0", "5.9.255.255", hetzner) }, config)

        refresher.load()

        AsnRegistry.lookup("5.9.42.1") shouldBe hetzner
      }

      should("keep the database of the registry if it has not changed") {
        AsnRegistry.update { hetzner }
        val refresher = AsnDatabaseRefresher({ null }, config)

        refresher.load()

        AsnRegistry.lookup("5.9.42.1") shouldBe hetzner
      }

      should("keep the database of the registry if the fetch fails") {
        AsnRegistry.update { hetzner }
        val refresher = AsnDatabaseRefresher({ throw IOException("unreachable") }, config)

        refresher.load()

        AsnRegistry.lookup("5.9.42.1") shouldBe hetzner
      }

      should("let a cancellation through") {
        val refresher = AsnDatabaseRefresher({ throw CancellationException("cancelled") }, config)

        shouldThrow<CancellationException> { refresher.load() }
      }
    }

    context("start") {
      should("load the database again after the refresh interval if the last load succeeded") {
        val databases =
          mutableListOf(
            database("5.9.0.0", "5.9.255.255", hetzner),
            database("5.9.0.0", "5.9.255.255", amazon),
          )
        val refresher = AsnDatabaseRefresher({ databases.removeFirst() }, config)

        runTest {
          refresher.load()
          val job = refresher.start(StandardTestDispatcher(testScheduler))

          advanceTimeBy(24.hours - 1.seconds)
          runCurrent()
          AsnRegistry.lookup("5.9.42.1") shouldBe hetzner

          advanceTimeBy(1.seconds)
          runCurrent()
          AsnRegistry.lookup("5.9.42.1") shouldBe amazon

          job.cancel()
        }
      }

      should("load the database again after the retry interval if the last load failed") {
        var fetches = 0
        val refresher =
          AsnDatabaseRefresher(
            {
              fetches++
              if (fetches == 1) throw IOException("unreachable")
              database("5.9.0.0", "5.9.255.255", hetzner)
            },
            config,
          )

        runTest {
          refresher.load()
          val job = refresher.start(StandardTestDispatcher(testScheduler))

          advanceTimeBy(5.minutes - 1.seconds)
          runCurrent()
          AsnRegistry.lookup("5.9.42.1") shouldBe null

          advanceTimeBy(1.seconds)
          runCurrent()
          AsnRegistry.lookup("5.9.42.1") shouldBe hetzner

          job.cancel()
        }
      }

      should("keep loading the database after a failure") {
        var fetches = 0
        val refresher =
          AsnDatabaseRefresher(
            {
              fetches++
              throw IOException("unreachable")
            },
            config,
          )

        runTest {
          val job = refresher.start(StandardTestDispatcher(testScheduler))

          advanceTimeBy(15.minutes)
          runCurrent()

          job.cancel()
        }

        fetches shouldBe 3
      }

      should("stop loading the database once the job is cancelled") {
        var fetches = 0
        val refresher =
          AsnDatabaseRefresher(
            {
              fetches++
              null
            },
            config,
          )

        runTest {
          val job = refresher.start(StandardTestDispatcher(testScheduler))
          job.cancel()

          advanceTimeBy(48.hours)
          runCurrent()
        }

        fetches shouldBe 0
      }
    }
  })

private fun database(
  start: String,
  end: String,
  record: AsnRecord,
) = AsnDatabase(listOf(AsnRange(checkNotNull(IpAddress.parse(start)), checkNotNull(IpAddress.parse(end)), record)))
