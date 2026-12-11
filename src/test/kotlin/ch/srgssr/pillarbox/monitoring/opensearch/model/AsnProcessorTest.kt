package ch.srgssr.pillarbox.monitoring.opensearch.model

import ch.srgssr.pillarbox.monitoring.asn.AsnDatabase
import ch.srgssr.pillarbox.monitoring.asn.AsnRecord
import ch.srgssr.pillarbox.monitoring.asn.AsnRegistry
import ch.srgssr.pillarbox.monitoring.test.eventRequest
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import org.koin.test.KoinTest
import org.koin.test.inject
import tools.jackson.databind.json.JsonMapper

class AsnProcessorTest :
  ShouldSpec(),
  KoinTest {
  private val jsonMapper by inject<JsonMapper>()

  init {
    val records =
      mapOf(
        "3.5.140.2" to AsnRecord(16509, "US", "AMAZON-02 - Amazon.com, Inc."),
        "5.9.42.1" to AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH"),
        "2a01:4f8:c0c:1234::1" to AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH"),
        "85.1.2.3" to AsnRecord(3303, "CH", "SWISSCOM Swisscom (Schweiz) AG - Bluewin"),
        "8.8.8.8" to AsnRecord(15169, "US", "GOOGLE - Google LLC"),
      )
    val processor = AsnProcessor { ip -> records[ip] }

    afterSpec {
      AsnRegistry.update(AsnDatabase(emptyList()))
    }

    context("datacenter flag") {
      listOf(
        "3.5.140.2" to true,
        "5.9.42.1" to true,
        "2a01:4f8:c0c:1234::1" to true,
        "85.1.2.3" to false,
        "8.8.8.8" to false,
        "192.0.2.1" to false,
        "not an ip" to false,
        null to false,
      ).forEach { (ip, expected) ->
        should("be $expected for the ip '$ip'") {
          val event =
            eventRequest {
              this.ip = ip
              data = mutableMapOf<String, Any?>()
            }

          processor.process(event)

          event.dataMap?.get("datacenter") shouldBe expected
        }
      }

      should("leave the other fields of the event untouched") {
        val event =
          eventRequest {
            ip = "5.9.42.1"
            data = mutableMapOf<String, Any?>("robot" to false, "embed" to true)
          }

        processor.process(event)

        event.dataMap shouldBe mapOf("robot" to false, "embed" to true, "datacenter" to true)
      }
    }

    context("processed events") {
      listOf(
        "START" to true,
        "ERROR" to false,
        "HEARTBEAT" to false,
        "STOP" to false,
      ).forEach { (name, expected) ->
        should("be $expected for a $name event") {
          processor.shouldProcess(eventRequest { eventName = name }) shouldBe expected
        }
      }
    }

    context("deserialization") {
      fun deserialize(eventName: String): Map<*, *> {
        val jsonInput =
          """
          {
            "session_id": "12345",
            "event_name": "$eventName",
            "timestamp": 1630000000000,
            "user_ip": "5.9.42.1",
            "version": 1,
            "data": {}
          }
          """.trimIndent()

        return jsonMapper.readValue(jsonInput, EventRequest::class.java).data as Map<*, *>
      }

      should("flag a START event with the database of the registry") {
        AsnRegistry.update { ip -> records[ip] }

        deserialize("START")["datacenter"] shouldBe true
      }

      should("not flag a START event while the registry is empty") {
        AsnRegistry.update(AsnDatabase(emptyList()))

        deserialize("START")["datacenter"] shouldBe false
      }

      should("not set the flag on another event") {
        AsnRegistry.update { ip -> records[ip] }

        deserialize("ERROR").containsKey("datacenter") shouldBe false
      }
    }
  }
}
