package space.cosmocats.marketplace.catalog.application.pricing;

import java.util.Currency;
import java.util.Optional;

/**
 * Port to whoever knows exchange rates. The application depends only on this interface;
 * the HTTP client for the real provider lives in {@code catalog.infrastructure.rates}.
 */
public interface ExchangeRates {

    /**
     * @return the latest rate, or empty if the provider does not support this pair of currencies
     * @throws space.cosmocats.marketplace.shared.integration.ExternalServiceException if the provider cannot be reached
     *         or answers with something unexpected
     */
    Optional<ExchangeRate> latest(Currency from, Currency to);
}
