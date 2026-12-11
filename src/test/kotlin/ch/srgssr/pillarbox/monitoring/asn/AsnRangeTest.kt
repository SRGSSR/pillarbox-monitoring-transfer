package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

class AsnRangeTest :
  ShouldSpec({
    val record = AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")

    listOf(
      Triple("5.8.255.255", 1, "the range is after the ip"),
      Triple("5.9.0.0", 0, "the ip is the start of the range"),
      Triple("5.9.42.1", 0, "the range contains the ip"),
      Triple("5.9.255.255", 0, "the ip is the end of the range"),
      Triple("5.10.0.0", -1, "the range is before the ip"),
    ).forEach { (address, expected, reason) ->
      should("compare to '$address' as $expected because $reason") {
        AsnRange(ip("5.9.0.0"), ip("5.9.255.255"), record).compareTo(ip(address)) shouldBe expected
      }
    }

    listOf(
      Triple("2a01:4f7:ffff:ffff:ffff:ffff:ffff:ffff", 1, "the range is after the ip"),
      Triple("2a01:4f8::", 0, "the ip is the start of the range"),
      Triple("2a01:4f8:c0c:1234::1", 0, "the range contains the ip"),
      Triple("2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff", 0, "the ip is the end of the range"),
      Triple("2a01:4f9::", -1, "the range is before the ip"),
    ).forEach { (address, expected, reason) ->
      should("compare to '$address' as $expected because $reason") {
        val range = AsnRange(ip("2a01:4f8::"), ip("2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff"), record)

        range.compareTo(ip(address)) shouldBe expected
      }
    }
  })

private fun ip(text: String) = checkNotNull(IpAddress.parse(text))
