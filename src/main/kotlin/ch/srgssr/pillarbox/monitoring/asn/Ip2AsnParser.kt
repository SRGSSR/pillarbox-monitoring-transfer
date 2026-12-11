package ch.srgssr.pillarbox.monitoring.asn

/**
 * Parses the `ip2asn-combined.tsv` database published by [iptoasn.com](https://iptoasn.com).
 */
object Ip2AsnParser {
  private const val COLUMNS = 5
  private const val NOT_ROUTED = 0L

  /**
   * Parses the lines of the database, skipping blank lines and the ranges that are not routed.
   *
   * @param lines The lines of the database.
   *
   * @return The routed ranges, in the order of the lines.
   * @throws IllegalArgumentException if a line is malformed, see [parseLine].
   */
  fun parse(lines: Sequence<String>): Sequence<AsnRange> {
    val records = HashMap<Long, AsnRecord>()

    return lines.mapIndexedNotNull { index, line ->
      line.takeUnless { it.isBlank() }?.let { parseLine(it, index + 1, records) }
    }
  }

  /**
   * Parses one line of the database.
   *
   * @param line The line to parse.
   * @param lineNumber The number of the line in the database, used to report a malformed line.
   * @param records The records parsed so far, so that the ranges of an ASN share one.
   *
   * @return The range, or `null` if it is not routed.
   * @throws IllegalArgumentException if the line does not hold five columns, if an ip or the ASN
   *   number cannot be parsed, or if the two ips are not of the same family.
   */
  private fun parseLine(
    line: String,
    lineNumber: Int,
    records: MutableMap<Long, AsnRecord>,
  ): AsnRange? {
    val columns = line.split('\t', limit = COLUMNS)
    val start = columns.getOrNull(0)?.let { IpAddress.parse(it) }
    val end = columns.getOrNull(1)?.let { IpAddress.parse(it) }
    val number = columns.getOrNull(2)?.toLongOrNull()
    require(columns.size == COLUMNS && start != null && end != null && start.isIpv4 == end.isIpv4 && number != null) {
      "Malformed ASN range at line $lineNumber: $line"
    }
    if (number == NOT_ROUTED) return null

    val record = records.getOrPut(number) { AsnRecord(number, columns[3], columns[4]) }

    return AsnRange(start, end, record)
  }
}
