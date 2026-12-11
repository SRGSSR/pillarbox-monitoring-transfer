package ch.srgssr.pillarbox.monitoring.opensearch.model

import ch.srgssr.pillarbox.monitoring.log.logger
import ch.srgssr.pillarbox.monitoring.log.warn
import tools.jackson.databind.util.StdConverter

/**
 * Custom converter for [EventRequest].
 *
 * This converter enriches the incoming event request and applies transformations using
 * registered processors before deserializing it into the appropriate format.
 *
 * If no transformation is needed, the converter returns the event unmodified.
 *
 * @see [EventProcessor]
 */
internal class EventRequestDataConverter : StdConverter<EventRequest, EventRequest>() {
  private companion object {
    val logger = logger()
  }

  private val processors =
    listOf(
      DeviceNameProcessor(),
      UserAgentProcessor(),
      AsnProcessor(),
      OriginProcessor(),
      MediaIdProcessor(),
      ContentRestrictionProcessor(),
      ErrorProcessor(),
      ClampingNumberDataProcessor(),
      CapabilitiesProcessor(),
    )

  @Suppress("TooGenericExceptionCaught")
  override fun convert(value: EventRequest): EventRequest {
    if (value.dataMap == null) {
      logger.warn {
        "Event '${value.eventName}' (session=${value.sessionId}) has unexpected data type — skipping processors"
      }
      return value
    }

    processors.forEach { processor ->
      if (processor.shouldProcess(value)) {
        try {
          processor.process(value)
        } catch (e: Exception) {
          logger.warn(e) {
            "Processor ${processor::class.simpleName} failed on event '${value.eventName}' (session=${value.sessionId})"
          }
        }
      }
    }

    return value
  }
}
