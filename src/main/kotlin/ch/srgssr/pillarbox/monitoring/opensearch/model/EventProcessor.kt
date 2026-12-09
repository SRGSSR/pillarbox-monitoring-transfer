package ch.srgssr.pillarbox.monitoring.opensearch.model

/**
 * An interface defining a contract for processing and enriching an [EventRequest] post deserialization.
 */
internal interface EventProcessor {
  /**
   * Processes and potentially enriches the given event post deserialization.
   *
   * Implementations modify the event in place to add metadata, validate data, or transform fields
   * based on custom logic. The data node of the event can be accessed through [dataMap].
   *
   * @param event The event to process.
   */
  fun process(event: EventRequest)

  /**
   * Determines whether this processor should be executed for the given event.
   *
   * Implementations can override this method to specify which events they should handle.
   *
   * @param event The event being processed, as enriched by the previous processors.
   *
   * @return `true` if the processor should handle this event, `false` otherwise.
   */
  fun shouldProcess(event: EventRequest): Boolean = true
}
