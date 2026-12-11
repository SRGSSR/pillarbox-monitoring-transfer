package ch.srgssr.pillarbox.monitoring.asn

/**
 * The autonomous system that announces an ip range.
 *
 * @property number The autonomous system number.
 * @property countryCode The country where the ASN is registered.
 * @property description The name of the autonomous system.
 */
data class AsnRecord(
  val number: Long,
  val countryCode: String,
  val description: String,
)
