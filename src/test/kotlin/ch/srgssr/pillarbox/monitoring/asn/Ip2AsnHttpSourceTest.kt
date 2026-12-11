package ch.srgssr.pillarbox.monitoring.asn

import ch.srgssr.pillarbox.monitoring.exception.HttpClientException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.ShouldSpec
import io.kotest.matchers.shouldBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.util.zip.GZIPOutputStream

class Ip2AsnHttpSourceTest :
  ShouldSpec({
    val hetzner = AsnRecord(24940, "DE", "HETZNER-AS Hetzner Online GmbH")
    val database =
      """
      1.0.1.0	1.0.3.255	0	None	Not routed
      5.9.0.0	5.9.255.255	24940	DE	HETZNER-AS Hetzner Online GmbH
      2a01:4f8::	2a01:4f8:ffff:ffff:ffff:ffff:ffff:ffff	24940	DE	HETZNER-AS Hetzner Online GmbH
      """.trimIndent()

    val httpClient = HttpClient(CIO)
    var mockWebServer = MockWebServer()
    var source = Ip2AsnHttpSource(httpClient, AsnConfig())

    beforeTest {
      mockWebServer = MockWebServer()
      mockWebServer.start()
      source = Ip2AsnHttpSource(httpClient, AsnConfig(uri = URI(mockWebServer.url("/ip2asn.tsv.gz").toString())))
    }

    afterTest {
      mockWebServer.shutdown()
    }

    afterSpec {
      httpClient.close()
    }

    should("download and parse the database") {
      mockWebServer.enqueue(MockResponse().setBody(gzip(database)))

      val fetched = source.fetch()

      fetched?.size shouldBe 2
      fetched?.lookup("5.9.42.1") shouldBe hetzner
      fetched?.lookup("2a01:4f8:c0c:1234::1") shouldBe hetzner
      mockWebServer.takeRequest().apply {
        method shouldBe "GET"
        path shouldBe "/ip2asn.tsv.gz"
        getHeader("If-None-Match") shouldBe null
      }
    }

    should("send the etag of the last database and return null if it has not changed") {
      mockWebServer.enqueue(MockResponse().setBody(gzip(database)).setHeader("ETag", "\"v1\""))
      mockWebServer.enqueue(MockResponse().setResponseCode(304))

      source.fetch()
      val fetched = source.fetch()

      fetched shouldBe null
      mockWebServer.takeRequest()
      mockWebServer.takeRequest().getHeader("If-None-Match") shouldBe "\"v1\""
    }

    should("keep the etag of the last database when it has not changed") {
      mockWebServer.enqueue(MockResponse().setBody(gzip(database)).setHeader("ETag", "\"v1\""))
      mockWebServer.enqueue(MockResponse().setResponseCode(304))
      mockWebServer.enqueue(MockResponse().setResponseCode(304))

      repeat(3) { source.fetch() }

      repeat(2) { mockWebServer.takeRequest() }
      mockWebServer.takeRequest().getHeader("If-None-Match") shouldBe "\"v1\""
    }

    should("not remember the etag of a database that cannot be parsed") {
      mockWebServer.enqueue(MockResponse().setBody(gzip("not a database")).setHeader("ETag", "\"v1\""))
      mockWebServer.enqueue(MockResponse().setBody(gzip(database)))

      shouldThrow<IllegalArgumentException> { source.fetch() }
      source.fetch()

      mockWebServer.takeRequest()
      mockWebServer.takeRequest().getHeader("If-None-Match") shouldBe null
    }

    should("reject an empty database and not remember its etag") {
      mockWebServer.enqueue(MockResponse().setBody(gzip("\n  \n")).setHeader("ETag", "\"v1\""))
      mockWebServer.enqueue(MockResponse().setBody(gzip(database)))

      shouldThrow<IllegalArgumentException> { source.fetch() }
      source.fetch()

      mockWebServer.takeRequest()
      mockWebServer.takeRequest().getHeader("If-None-Match") shouldBe null
    }

    should("fail if the server answers with an error") {
      mockWebServer.enqueue(MockResponse().setResponseCode(500))

      shouldThrow<HttpClientException> { source.fetch() }
    }

    should("fail if the content is not gzipped") {
      mockWebServer.enqueue(MockResponse().setBody(database))

      shouldThrow<IOException> { source.fetch() }
    }
  })

private fun gzip(text: String): Buffer {
  val bytes = ByteArrayOutputStream()
  GZIPOutputStream(bytes).bufferedWriter().use { it.write(text) }

  return Buffer().write(bytes.toByteArray())
}
