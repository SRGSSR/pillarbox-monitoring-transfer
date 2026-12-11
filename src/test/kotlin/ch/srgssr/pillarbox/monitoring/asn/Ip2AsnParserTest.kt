package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs

class Ip2AsnParserTest :
  ShouldSpec({
    val lines =
      """
      1.0.0.0	1.0.0.255	13335	US	CLOUDFLARENET - Cloudflare, Inc.
      1.0.1.0	1.0.3.255	0	None	Not routed

      5.9.0.0	5.9.255.255	24940	DE	HETZNER-AS Hetzner Online GmbH
      45.113.200.0	45.113.202.255	137697	Unknown	CHINATELECOM-JiangSu-YangZhou-IDC
      2a01:4f8::	2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff	24940	DE	HETZNER-AS Hetzner Online GmbH
      2a01:4f9::	2a01:4f9:0:ffff:ffff:ffff:ffff:fffe	0	None	Not routed
      """.trimIndent().lineSequence()
    val ranges = Ip2AsnParser.parse(lines).toList()

    should("parse the routed ranges in the order of the lines") {
      ranges.map { it.record.number } shouldContainExactly listOf(13335L, 24940L, 137697L, 24940L)
    }

    should("parse the bounds of a range") {
      val range = ranges.first()

      range.compareTo(ip("0.255.255.255")) shouldBe 1
      range.compareTo(ip("1.0.0.0")) shouldBe 0
      range.compareTo(ip("1.0.0.255")) shouldBe 0
      range.compareTo(ip("1.0.1.0")) shouldBe -1
    }

    should("keep the country and the description as they are") {
      ranges[1].record shouldBe AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")
      ranges[2].record shouldBe AsnRecord(137697, "Unknown", "CHINATELECOM-JiangSu-YangZhou-IDC")
    }

    should("share one record between the ranges of an ASN") {
      ranges[1].record shouldBeSameInstanceAs ranges[3].record
    }

    listOf(
      "5.9.0.0\t5.9.255.255\t24940\tDE" to "a column is missing",
      "5.9.0.0\t5.9.255.255\tAS24940\tDE\tHETZNER" to "the ASN number is not numeric",
      "5.9.0\t5.9.255.255.1\t24940\tDE\tHETZNER" to "an ip is malformed",
      "5.9.0.0\t2a01:4f8::\t24940\tDE\tHETZNER" to "the ips are not of the same family",
      "<html><body>Service unavailable</body></html>" to "it is not a database",
    ).forEach { (line, reason) ->
      should("fail to parse '$line' because $reason") {
        shouldThrow<IllegalArgumentException> {
          Ip2AsnParser.parse(sequenceOf("1.0.0.0\t1.0.0.255\t13335\tUS\tCLOUDFLARENET", line)).toList()
        }.message shouldContain "Malformed ASN range at line 2"
      }
    }
  })

private fun ip(text: String) = checkNotNull(IpAddress.parse(text))
