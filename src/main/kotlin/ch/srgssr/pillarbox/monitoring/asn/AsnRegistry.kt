package ch.srgssr.pillarbox.monitoring.asn

/**
 * Holds the ASN database in use, so that it can be read from outside the Koin context.
 *
 * It is empty until the first call to [update].
 */
object AsnRegistry : AsnLookup {
  @Volatile
  private var current: AsnLookup = AsnDatabase(emptyList())

  /**
   * Replaces the database in use.
   *
   * @param lookup The database to use from now on.
   */
  fun update(lookup: AsnLookup) {
    current = lookup
  }

  /**
   * Looks up the autonomous system that announces the given ip in the database in use.
   *
   * @param ip An IPv4 or IPv6 literal.
   *
   * @return The matching record, or `null` if the ip is malformed, not routed or unknown.
   */
  override fun lookup(ip: String): AsnRecord? = current.lookup(ip)
}
