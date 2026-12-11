package ch.srgssr.pillarbox.monitoring

import ch.srgssr.pillarbox.monitoring.asn.AsnDatabaseRefresher
import ch.srgssr.pillarbox.monitoring.benchmark.BenchmarkScheduledLogger
import ch.srgssr.pillarbox.monitoring.benchmark.timed
import ch.srgssr.pillarbox.monitoring.dispatcher.EventDispatcherClient
import ch.srgssr.pillarbox.monitoring.health.HealthCheckServer
import ch.srgssr.pillarbox.monitoring.log.error
import ch.srgssr.pillarbox.monitoring.log.logger
import ch.srgssr.pillarbox.monitoring.opensearch.model.UserAgentProcessor
import ch.srgssr.pillarbox.monitoring.opensearch.setup.OpenSearchSetupService

/**
 * DataTransferApplicationRunner is responsible for initializing the OpenSearch setup and
 * starting the Event dispatcher client upon application start-up.
 *
 * If either the OpenSearch setup or the SSE connection fails irrecoverably, the function exits.
 *
 * @property openSearchSetupService Service responsible for initializing and validating the OpenSearch setup.
 * @property eventDispatcherClient The client responsible for establishing a connection to the event dispatcher.
 * @property healthCheckServer The HTTP server exposing the `/health` endpoint for ALB health checks.
 * @property asnDatabaseRefresher The refresher that loads the ASN database and keeps it up to date.
 */
class DataTransferApplicationRunner(
  private val openSearchSetupService: OpenSearchSetupService,
  private val eventDispatcherClient: EventDispatcherClient,
  private val healthCheckServer: HealthCheckServer,
  private val asnDatabaseRefresher: AsnDatabaseRefresher,
) {
  private companion object {
    val logger = logger()
  }

  /**
   * Starts the health check server, runs the OpenSearch setup, loads the ASN database, then starts
   * the SSE client.
   *
   * The health check server starts first so the ALB can begin probing immediately during startup.
   * A failure to load the ASN database does not prevent the SSE client from starting.
   */
  @Suppress("TooGenericExceptionCaught")
  suspend fun run() {
    healthCheckServer.start()

    openSearchSetupService.start()

    logger.info("Warming up the user agent analyzer...")
    timed("UserAgentProcessor.warmUp") { UserAgentProcessor.warmUp() }

    logger.info("Loading the ASN database...")
    asnDatabaseRefresher.load()

    val asnJob = asnDatabaseRefresher.start()
    val benchmarkJob = BenchmarkScheduledLogger.start()
    try {
      logger.info("All setup tasks are completed, starting SSE client...")
      eventDispatcherClient.start()
    } catch (e: Exception) {
      logger.error(e) { "Application runner failed during event processing" }
      throw e
    } finally {
      benchmarkJob.cancel()
      asnJob.cancel()
    }
  }
}
