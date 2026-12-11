package ch.srgssr.pillarbox.monitoring.asn

/**
 * Provides the ASN database.
 */
fun interface AsnDatabaseSource {
  /**
   * Fetches the database.
   *
   * @return The database, or `null` if it has not changed since the last successful fetch.
   */
  suspend fun fetch(): AsnDatabase?
}
