package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe

class IpAddressTest :
  ShouldSpec({
    listOf(
      "1.0.0.1" to true,
      " 1.0.0.1 " to true,
      "::ffff:1.0.0.1" to true,
      "2a01:4f8::1" to false,
      "2A01:04F8:0000:0000:0000:0000:0000:0001" to false,
      "::1" to false,
    ).forEach { (text, isIpv4) ->
      should("parse '$text' as an ${if (isIpv4) "IPv4" else "IPv6"} address") {
        IpAddress.parse(text)?.isIpv4 shouldBe isIpv4
      }
    }

    listOf(
      "" to "it is empty",
      "1.0.0.256" to "a part is out of range",
      "1.0.0.1.2" to "it has too many parts",
      "1.0.0.1:443" to "it holds a port",
      "2a01:4f8::1::2" to "it is compressed twice",
      "example.com" to "it is a host name",
    ).forEach { (text, reason) ->
      should("not parse '$text' because $reason") {
        IpAddress.parse(text) shouldBe null
      }
    }

    listOf(
      Triple("1.0.0.1", "1.0.0.2", "IPv4"),
      Triple("9.255.255.255", "10.0.0.0", "IPv4"),
      Triple("127.0.0.1", "128.0.0.1", "IPv4"),
      Triple("2a01:4f8::1", "2a01:4f8::2", "IPv6"),
      Triple("2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff", "2a01:4f9::", "IPv6"),
      Triple("7fff::", "8000::", "IPv6"),
    ).forEach { (lower, higher, family) ->
      should("order the $family address '$lower' before '$higher'") {
        ip(lower).compareTo(ip(higher)) shouldBeLessThan 0
        ip(higher).compareTo(ip(lower)) shouldBeGreaterThan 0
      }
    }

    should("consider two spellings of an address equal when comparing") {
      ip("2a01:4f8::1").compareTo(ip("2A01:04F8:0000:0000:0000:0000:0000:0001")) shouldBe 0
      ip("1.0.0.1").compareTo(ip("::ffff:1.0.0.1")) shouldBe 0
    }
  })

private fun ip(text: String) = checkNotNull(IpAddress.parse(text))
