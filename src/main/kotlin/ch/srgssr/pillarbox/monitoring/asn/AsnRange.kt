package ch.srgssr.pillarbox.monitoring.asn

/**
 * A range of ips announced by an autonomous system, bounds included.
 */
class AsnRange(
  val start: IpAddress,
  val end: IpAddress,
  val record: AsnRecord,
) {
  /**
   * Compares this range to an ip.
   *
   * @param address The ip to compare to.
   *
   * @return A negative number if the range is before the ip, a positive number if it is after,
   *   zero if it contains the ip.
   */
  operator fun compareTo(address: IpAddress): Int =
    when {
      address < start -> 1
      address > end -> -1
      else -> 0
    }
}
