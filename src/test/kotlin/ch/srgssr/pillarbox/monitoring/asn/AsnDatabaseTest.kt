package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

class AsnDatabaseTest :
  ShouldSpec({
    val cloudflare = AsnRecord(13335, "US", "CLOUDFLARENET - Cloudflare, Inc.")
    val hetzner = AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")
    val amazon = AsnRecord(16509, "US", "AMAZON-02 - Amazon.com, Inc.")

    val ranges =
      listOf(
        range("1.0.0.0", "1.0.0.255", cloudflare),
        range("5.9.0.0", "5.9.255.255", hetzner),
        range("2a01:4f8::", "2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff", hetzner),
        range("2a01:4f9:1::", "2a01:4f9:1::ffff", amazon),
      )
    val database = AsnDatabase(ranges)

    should("hold every range") {
      database.size shouldBe 4
    }

    listOf(
      "1.0.0.0" to cloudflare,
      "1.0.0.255" to cloudflare,
      "5.9.42.1" to hetzner,
      " 5.9.42.1 " to hetzner,
      "::ffff:5.9.42.1" to hetzner,
      "2a01:4f8::" to hetzner,
      "2a01:4f8:c0c:1234::1" to hetzner,
      "2A01:04F8:FFFF:FFFF:FFFF:FFFF:FFFF:FFFF" to hetzner,
      "2a01:4f9:1::" to amazon,
      "2a01:4f9:1::ffff" to amazon,
    ).forEach { (ip, record) ->
      should("resolve '$ip' to AS${record.number}") {
        database.lookup(ip) shouldBe record
      }
    }

    listOf(
      "0.255.255.255" to "it is before the first range",
      "1.0.1.0" to "it is in a gap between two ranges",
      "5.10.0.0" to "it is just after a range",
      "255.255.255.255" to "it is after the last range",
      "::1" to "it is before the first range",
      "2a01:4f7:ffff:ffff:ffff:ffff:ffff:ffff" to "it is just before a range",
      "2a01:4f9:1::1:0" to "it is just after a range",
      "" to "it is empty",
      "1.0.0.256" to "it is malformed",
      "example.com" to "it is a host name",
    ).forEach { (ip, reason) ->
      should("not resolve '$ip' because $reason") {
        database.lookup(ip) shouldBe null
      }
    }

    should("resolve ips whatever the order of the ranges") {
      val unsorted = AsnDatabase(ranges.reversed())

      unsorted.lookup("1.0.0.1") shouldBe cloudflare
      unsorted.lookup("5.9.42.1") shouldBe hetzner
      unsorted.lookup("2a01:4f9:1::1") shouldBe amazon
    }

    should("not resolve anything when empty") {
      val empty = AsnDatabase(emptyList())

      empty.size shouldBe 0
      empty.lookup("5.9.42.1") shouldBe null
      empty.lookup("2a01:4f8::1") shouldBe null
    }
  })

private fun range(
  start: String,
  end: String,
  record: AsnRecord,
) = AsnRange(checkNotNull(IpAddress.parse(start)), checkNotNull(IpAddress.parse(end)), record)
