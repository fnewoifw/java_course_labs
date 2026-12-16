package space.cosmocats.marketplace.catalog.infrastructure.rates;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code cosmo.exchange-rates.*}. The base URL points at the WireMock stub locally
 * and at the real Frankfurter API ({@code https://api.frankfurter.dev/v1}) elsewhere.
 */
@ConfigurationProperties("cosmo.exchange-rates")
public record ExchangeRatesProperties(
        URI baseUrl,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("3s") Duration readTimeout
) {
}
