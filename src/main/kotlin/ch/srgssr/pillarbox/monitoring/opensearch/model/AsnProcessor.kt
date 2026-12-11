package ch.srgssr.pillarbox.monitoring.opensearch.model

import ch.srgssr.pillarbox.monitoring.asn.AsnLookup
import ch.srgssr.pillarbox.monitoring.asn.AsnRegistry
import ch.srgssr.pillarbox.monitoring.io.ResourceLoader
import ch.srgssr.pillarbox.monitoring.io.useLines

/**
 * A processor that flags the events coming from a datacenter or hosting network.
 *
 * The autonomous system of the ip of the event is looked up, and the event is flagged if that
 * autonomous system is listed in `classpath:mappings/datacenter-asns.txt`.
 *
 * @property asnLookup The lookup that resolves an ip to its autonomous system.
 */
internal class AsnProcessor(
  private val asnLookup: AsnLookup = AsnRegistry,
) : EventProcessor {
  private companion object {
    /**
     * The numbers of the autonomous systems considered datacenter or hosting networks.
     */
    val datacenterAsns: Set<Long> =
      ResourceLoader.getResource("mappings/datacenter-asns.txt").useLines { lines ->
        lines.mapNotNull { it.substringBefore(':').trim().toLongOrNull() }.toSet()
      }
  }

  /**
   * Process only on START events.
   *
   * @param event The event being processed.
   *
   * @return `true` if the event is a START event, `false` otherwise.
   */
  override fun shouldProcess(event: EventRequest): Boolean = event.eventName == "START"

  /**
   * Sets the `datacenter` field of the data node of the given event.
   *
   * The field is `true` if the ip of the event belongs to a datacenter autonomous system, `false`
   * if it does not, or if the event has no ip or no autonomous system is found for it.
   *
   * @param event The event to process.
   */
  override fun process(event: EventRequest) {
    val asn = event.ip?.let { asnLookup.lookup(it) }

    event.dataMap?.set("datacenter", asn?.number in datacenterAsns)
  }
}
