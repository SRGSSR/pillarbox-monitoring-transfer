package ch.srgssr.pillarbox.monitoring.asn

/**
 * An immutable, in-memory index of ip ranges that resolves an ip to its autonomous system.
 *
 * @param ranges The ranges to index, in any order. They must not overlap.
 *
 * @property size The number of ranges held by this database.
 */
class AsnDatabase(
  ranges: List<AsnRange>,
) : AsnLookup {
  private val ipv4 = ranges.filter { it.start.isIpv4 }.sortedWith(byStart)
  private val ipv6 = ranges.filterNot { it.start.isIpv4 }.sortedWith(byStart)

  val size: Int get() = ipv4.size + ipv6.size

  /**
   * Looks up the autonomous system that announces the given ip.
   *
   * @param ip An IPv4 or IPv6 literal.
   *
   * @return The matching record, or `null` if the ip is malformed or if no range contains it.
   */
  override fun lookup(ip: String): AsnRecord? {
    val address = IpAddress.parse(ip) ?: return null
    val ranges = if (address.isIpv4) ipv4 else ipv6
    val index = ranges.binarySearch { it.compareTo(address) }

    return ranges.getOrNull(index)?.record
  }

  private companion object {
    val byStart = Comparator<AsnRange> { range, other -> range.start.compareTo(other.start) }
  }
}
