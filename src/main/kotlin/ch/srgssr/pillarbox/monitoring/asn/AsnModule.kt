package ch.srgssr.pillarbox.monitoring.asn

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * Koin module providing the components that download the ASN database and keep it up to date.
 *
 * Provides:
 * - A configured [HttpClient] for the download.
 * - The [AsnDatabaseSource] the database is fetched from.
 * - The [AsnDatabaseRefresher] that puts the database in the [AsnRegistry].
 *
 * @see AsnDatabaseSource
 * @see AsnDatabaseRefresher
 */
fun asnModule() =
  module {
    single<HttpClient>(named("asnHttpClient")) {
      val config: AsnConfig = get()

      HttpClient(CIO) {
        engine {
          requestTimeout = config.timeout.inWholeMilliseconds
        }

        install(HttpTimeout) {
          requestTimeoutMillis = config.timeout.inWholeMilliseconds
        }
      }
    }

    single<AsnDatabaseSource> { Ip2AsnHttpSource(get(named("asnHttpClient")), get()) }

    single { AsnDatabaseRefresher(get(), get()) }
  }
