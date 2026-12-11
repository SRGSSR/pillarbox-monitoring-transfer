package ch.srgssr.pillarbox.monitoring

import ch.srgssr.pillarbox.monitoring.asn.AsnDatabaseRefresher
import ch.srgssr.pillarbox.monitoring.benchmark.BenchmarkScheduledLogger
import ch.srgssr.pillarbox.monitoring.dispatcher.EventDispatcherClient
import ch.srgssr.pillarbox.monitoring.health.HealthCheckConfig
import ch.srgssr.pillarbox.monitoring.health.HealthCheckServer
import ch.srgssr.pillarbox.monitoring.opensearch.setup.OpenSearchSetupService
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.mockk.Runs
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.runTest

class DataTransferApplicationRunnerTest :
  ShouldSpec({

    val mockOpenSearchSetup = mockk<OpenSearchSetupService>()
    val mockDispatcherClient = mockk<EventDispatcherClient>()
    val mockHealthCheckServer = mockk<HealthCheckServer>()
    val mockAsnRefresher = mockk<AsnDatabaseRefresher>()
    val asnJob = mockk<Job>()

    val runner =
      DataTransferApplicationRunner(
        mockOpenSearchSetup,
        mockDispatcherClient,
        mockHealthCheckServer,
        mockAsnRefresher,
      )

    beforeTest {
      clearAllMocks()
      every { mockHealthCheckServer.start() } just Runs
      coEvery { mockAsnRefresher.load() } just Runs
      every { mockAsnRefresher.start(any()) } returns asnJob
      every { asnJob.cancel() } just Runs
    }

    should("start the health check server, run the setup tasks, then start the event dispatcher client") {
      coEvery { mockOpenSearchSetup.start() } just Runs
      coEvery { mockDispatcherClient.start() } just Runs
      mockkObject(BenchmarkScheduledLogger)

      val benchmarkJob = mockk<Job>()
      every { BenchmarkScheduledLogger.start() } returns benchmarkJob
      every { benchmarkJob.cancel() } just Runs

      runTest {
        runner.run()
      }

      coVerifyOrder {
        mockHealthCheckServer.start()
        mockOpenSearchSetup.start()
        mockAsnRefresher.load()
        mockAsnRefresher.start(any())
        mockDispatcherClient.start()
        benchmarkJob.cancel()
        asnJob.cancel()
      }
    }

    should("not start the event dispatcher client if OpenSearch setup fails") {
      coEvery { mockOpenSearchSetup.start() } throws RuntimeException("fail")
      mockkObject(BenchmarkScheduledLogger)

      runTest {
        shouldThrow<RuntimeException> {
          runner.run()
        }
      }

      coVerify(exactly = 0) {
        mockDispatcherClient.start()
        mockAsnRefresher.load()
        mockAsnRefresher.start(any())
        BenchmarkScheduledLogger.start()
      }
    }

    should("cancel the benchmark and ASN jobs if the event dispatcher client fails") {
      coEvery { mockOpenSearchSetup.start() } just Runs
      coEvery { mockDispatcherClient.start() } throws RuntimeException("fail")
      mockkObject(BenchmarkScheduledLogger)

      val benchmarkJob = mockk<Job>()
      every { BenchmarkScheduledLogger.start() } returns benchmarkJob
      every { benchmarkJob.cancel() } just Runs

      runTest {
        shouldThrow<RuntimeException> {
          runner.run()
        }
      }

      coVerifyOrder {
        mockOpenSearchSetup.start()
        mockDispatcherClient.start()
        benchmarkJob.cancel()
        asnJob.cancel()
      }
    }
  })
