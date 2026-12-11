package ch.srgssr.pillarbox.monitoring.asn

/**
 * Parses the `ip2asn-combined.tsv` database published by [iptoasn.com](https://iptoasn.com).
 */
object Ip2AsnParser {
  /**
   * Parses the lines of the database, skipping blank lines and the ranges that are not routed.
   *
   * The ranges of an ASN share one record.
   *
   * @param lines The lines of the database.
   *
   * @return The routed ranges, in the order of the lines.
   * @throws IllegalArgumentException if a line is malformed, see [Ip2AsnRow].
   */
  fun parse(lines: Sequence<String>): Sequence<AsnRange> {
    val records = HashMap<Long, AsnRecord>()

    return lines
      .withIndex()
      .filter { (_, line) -> line.isNotBlank() }
      .map { (index, line) -> parseRow(line, index + 1) }
      .filter { it.isRouted }
      .map { AsnRange(it.start, it.end, records.getOrPut(it.number, it::toRecord)) }
  }

  private fun parseRow(
    line: String,
    lineNumber: Int,
  ): Ip2AsnRow =
    try {
      Ip2AsnRow(line)
    } catch (e: IllegalArgumentException) {
      throw IllegalArgumentException("Malformed ASN range at line $lineNumber: $line", e)
    }
}

/**
 * A row of the `ip2asn-combined.tsv` database, valid by construction.
 *
 * @param line The line of the database holding the row.
 *
 * @throws IllegalArgumentException if a column is missing, if an ip or the ASN number cannot be
 *   parsed, or if the two ips are not of the same family.
 */
private class Ip2AsnRow(
  line: String,
) {
  /**
   * The columns of the database, in order.
   */
  private enum class Column { START, END, NUMBER, COUNTRY, DESCRIPTION }

  private val fields = line.split('\t', limit = Column.entries.size)

  init {
    require(fields.size == Column.entries.size) { "Expected the columns ${Column.entries}" }
  }

  val start: IpAddress = ip(Column.START)
  val end: IpAddress = ip(Column.END)
  val number: Long = this[Column.NUMBER].toLong()
  val isRouted: Boolean get() = number != NOT_ROUTED

  init {
    require(start.isIpv4 == end.isIpv4) { "The bounds are not of the same ip family" }
  }

  /**
   * Creates the record of the autonomous system that announces this row.
   */
  fun toRecord(): AsnRecord = AsnRecord(number, this[Column.COUNTRY], this[Column.DESCRIPTION])

  private operator fun get(column: Column): String = fields[column.ordinal]

  private fun ip(column: Column): IpAddress =
    requireNotNull(IpAddress.parse(this[column])) { "The column $column is not an ip" }

  private companion object {
    /**
     * The ASN number given by iptoasn.com to the ranges that are not announced.
     */
    const val NOT_ROUTED = 0L
  }
}
