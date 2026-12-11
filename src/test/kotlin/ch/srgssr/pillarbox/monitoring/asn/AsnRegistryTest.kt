package ch.srgssr.pillarbox.monitoring.asn

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe

class AsnRegistryTest :
  ShouldSpec({
    val hetzner = AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")
    val amazon = AsnRecord(16509, "US", "AMAZON-02 - Amazon.com, Inc.")

    beforeTest {
      AsnRegistry.update(AsnDatabase(emptyList()))
    }

    afterSpec {
      AsnRegistry.update(AsnDatabase(emptyList()))
    }

    should("resolve nothing while it is empty") {
      AsnRegistry.lookup("5.9.42.1") shouldBe null
    }

    should("resolve an ip with the database in use") {
      AsnRegistry.update { hetzner }

      AsnRegistry.lookup("5.9.42.1") shouldBe hetzner
    }

    should("replace the database in use") {
      AsnRegistry.update { hetzner }
      AsnRegistry.update { amazon }

      AsnRegistry.lookup("5.9.42.1") shouldBe amazon
    }
  })
