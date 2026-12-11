package ch.srgssr.pillarbox.monitoring.asn

import ch.srgssr.pillarbox.monitoring.benchmark.timed
import ch.srgssr.pillarbox.monitoring.log.error
import ch.srgssr.pillarbox.monitoring.log.info
import ch.srgssr.pillarbox.monitoring.log.logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext

/**
 * Keeps the database of the [AsnRegistry] up to date.
 *
 * @property source The source the database is fetched from.
 * @property config The configuration holding the refresh and retry intervals.
 */
class AsnDatabaseRefresher(
  private val source: AsnDatabaseSource,
  private val config: AsnConfig,
) {
  private companion object {
    val logger = logger()
  }

  private var loaded = false

  /**
   * Starts a coroutine that loads the database periodically.
   *
   * The coroutine waits for the refresh interval after a load that succeeded and for the retry
   * interval after one that failed, or if [load] was never called.
   *
   * @param context The coroutine context to run the periodic load in.
   *
   * @return The job of the periodic load, to cancel on shutdown.
   */
  fun start(context: CoroutineContext = Dispatchers.Default): Job =
    CoroutineScope(context).launch {
      while (isActive) {
        delay(if (loaded) config.refreshInterval else config.retryInterval)
        load()
      }
    }

  /**
   * Fetches the database and puts it in the [AsnRegistry], returning once it is done.
   *
   * A failure is logged and leaves the database of the registry untouched.
   */
  @Suppress("TooGenericExceptionCaught")
  suspend fun load() {
    loaded =
      try {
        val database = timed("AsnDatabaseSource.fetch") { source.fetch() }
        if (database == null) {
          logger.info { "The ASN database has not changed" }
        } else {
          AsnRegistry.update(database)
          logger.info { "Loaded the ASN database: ${database.size} ranges" }
        }
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        logger.error(e) { "Failed to load the ASN database: ${e.message}" }
        false
      }
  }
}
