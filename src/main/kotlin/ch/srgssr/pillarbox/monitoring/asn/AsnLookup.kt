package ch.srgssr.pillarbox.monitoring.asn

/**
 * Resolves an ip address to the autonomous system that announces it.
 */
fun interface AsnLookup {
  /**
   * Looks up the autonomous system that announces the given ip.
   *
   * @param ip An IPv4 or IPv6 literal.
   *
   * @return The matching record, or `null` if the ip is malformed, not routed or unknown.
   */
  fun lookup(ip: String): AsnRecord?
}
