package ch.srgssr.pillarbox.monitoring.asn

import java.net.URI
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Configuration for the download of the ASN database.
 *
 * @property uri The URI of the gzipped database.
 * @property timeout The maximum time a download may take.
 * @property refreshInterval The time to wait before downloading the database again.
 * @property retryInterval The time to wait before trying again after a failed download.
 */
data class AsnConfig(
  val uri: URI = URI("https://iptoasn.com/data/ip2asn-combined.tsv.gz"),
  val timeout: Duration = 1.minutes,
  val refreshInterval: Duration = 24.hours,
  val retryInterval: Duration = 5.minutes,
)
