package ch.srgssr.pillarbox.monitoring.opensearch.model

import ch.srgssr.pillarbox.monitoring.log.logger
import ch.srgssr.pillarbox.monitoring.log.warn
import ch.srgssr.pillarbox.monitoring.opensearch.model.OriginProcessor.Companion.pattern
import java.net.MalformedURLException
import java.net.URI
import java.net.URISyntaxException

/**
 * A processor that enriches media event data with origin-related metadata:
 *
 * - Determines whether the event originated from an embedded player.
 * - Provides a shortened representation of the media origin (host + first path segment).
 */
internal class OriginProcessor : EventProcessor {
  private companion object {
    /**
     * The pattern to detect embedded origins
     */
    val pattern = Regex(".*/play/embed(?:[?]|/).*")

    /**
     * Logger instance for logging within this processor.
     */
    val logger = logger()
  }

  /**
   * Process only on START events.
   */
  override fun shouldProcess(event: EventRequest): Boolean = event.eventName == "START"

  /**
   * Processes the data node of the given event:
   * - Adds a shortened origin string under the key `short_origin`
   *   if the `origin` field contains a valid absolute HTTP/HTTPS URL.
   * - Flags the event with `embed = true` if the origin matches [pattern].
   *
   * @param event The event to process (its data must contain a `media` node).
   */
  @Suppress("UNCHECKED_CAST")
  override fun process(event: EventRequest) {
    val data = event.dataMap ?: return
    val mediaNode = data["media"] as? MutableMap<String, Any?>
    val origin = (mediaNode?.get("origin") as? String) ?: return

    shortenOrigin(origin)?.let { mediaNode["short_origin"] = it }
    data["embed"] = isEmbeddedOrigin(origin)
  }

  private fun isEmbeddedOrigin(origin: String): Boolean = pattern.matches(origin)

  private fun shortenOrigin(origin: String): String? =
    runCatching {
      URI(origin)
        .toURL()
        .let { url ->
          listOf(
            url.host,
            url.path.split('/').firstOrNull { it.isNotBlank() },
          )
        }.filterNotNull()
        .joinToString("/")
    }.onFailure { e ->
      when (e) {
        is URISyntaxException,
        is MalformedURLException,
        is IllegalArgumentException,
        -> logger.warn(e) { "Not an absolute URL: $origin" }

        else -> throw e
      }
    }.getOrNull()
}
