package ch.srgssr.pillarbox.monitoring.config

import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.net.URI
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class ConfigLoaderTest :
  ShouldSpec({
    should("load configuration") {
      val config = ConfigLoader.load("local")

      config.openSearch shouldNotBe null
    }

    should("load the default ASN configuration") {
      val config = ConfigLoader.load("local")

      config.asn.uri shouldBe URI("https://iptoasn.com/data/ip2asn-combined.tsv.gz")
      config.asn.timeout shouldBe 1.minutes
      config.asn.refreshInterval shouldBe 24.hours
      config.asn.retryInterval shouldBe 5.minutes
    }
  })
