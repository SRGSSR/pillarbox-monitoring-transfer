package ch.srgssr.pillarbox.monitoring.asn

import ch.srgssr.pillarbox.monitoring.log.debug
import ch.srgssr.pillarbox.monitoring.log.logger
import java.net.InetAddress
import java.util.Arrays

/**
 * An IPv4 or IPv6 address.
 */
@JvmInline
value class IpAddress private constructor(
  private val bytes: ByteArray,
) {
  val isIpv4: Boolean get() = bytes.size == IPV4_LENGTH

  /**
   * Compares this address to another one of the same ip family.
   *
   * @param other The address to compare to.
   *
   * @return A negative number if this address is before the other, a positive number if it is
   *   after, zero if they are equal.
   */
  internal operator fun compareTo(other: IpAddress): Int = Arrays.compareUnsigned(bytes, other.bytes)

  companion object {
    private const val IPV4_LENGTH = 4
    private val logger = logger()

    /**
     * Parses an ip literal, without resolving host names.
     *
     * @param text The text to parse.
     *
     * @return The address, or `null` if the text is not an ip literal.
     */
    fun parse(text: String): IpAddress? =
      try {
        IpAddress(InetAddress.ofLiteral(text.trim()).address)
      } catch (_: IllegalArgumentException) {
        logger.debug { "Not an ip literal: '$text'" }
        null
      }
  }
}
