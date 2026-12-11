package ch.srgssr.pillarbox.monitoring.asn

import ch.srgssr.pillarbox.monitoring.exception.HttpClientException
import ch.srgssr.pillarbox.monitoring.io.throwOnNotSuccess
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import java.util.zip.GZIPInputStream

/**
 * Downloads the gzipped `ip2asn-combined.tsv` database over HTTP.
 *
 * The `ETag` of the last database is sent back to the server, so that an unchanged database is
 * not downloaded again.
 *
 * @property httpClient The client used to download the database.
 * @property config The configuration holding the URI of the database.
 */
class Ip2AsnHttpSource(
  private val httpClient: HttpClient,
  private val config: AsnConfig,
) : AsnDatabaseSource {
  private var etag: String? = null

  /**
   * Downloads and parses the database.
   *
   * @return The database, or `null` if it has not changed since the last successful fetch.
   * @throws HttpClientException if the server does not answer with a success or a not modified status.
   * @throws java.io.IOException if the download fails or if the content is not gzipped.
   * @throws IllegalArgumentException if a line of the database is malformed or if the database holds no
   *   routed range.
   */
  override suspend fun fetch(): AsnDatabase? {
    val response = httpClient.get(config.uri.toString()) { header(HttpHeaders.IfNoneMatch, etag) }
    if (response.status == HttpStatusCode.NotModified) return null
    response.throwOnNotSuccess { "Failed to download the ASN database" }

    val ranges =
      GZIPInputStream(response.bodyAsBytes().inputStream()).bufferedReader().useLines { lines ->
        Ip2AsnParser.parse(lines).toList()
      }
    require(ranges.isNotEmpty()) { "The ASN database holds no routed range" }
    etag = response.headers[HttpHeaders.ETag]

    return AsnDatabase(ranges)
  }
}
