package space.cosmocats.marketplace.catalog.infrastructure.rates;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Map;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import space.cosmocats.marketplace.catalog.application.pricing.ExchangeRate;
import space.cosmocats.marketplace.catalog.application.pricing.ExchangeRates;
import space.cosmocats.marketplace.shared.integration.ExternalServiceException;

/**
 * {@link ExchangeRates} backed by the Frankfurter API (ECB reference rates).
 * <pre>
 * GET {base-url}/latest?base=USD&symbols=EUR
 * 200 {"amount":1.0,"base":"USD","date":"2026-12-04","rates":{"EUR":0.9234}}
 * 404 {"message":"not found"}   - unknown or unsupported currency
 * </pre>
 * Everything the provider's wire format looks like stays in this class.
 */
@Slf4j
@Component
public class FrankfurterExchangeRates implements ExchangeRates {

    static final String SERVICE = "exchange-rates";

    private final RestClient http;

    public FrankfurterExchangeRates(ExchangeRatesProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        this.http = RestClient.builder()
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public Optional<ExchangeRate> latest(Currency from, Currency to) {
        try {
            return http.get()
                    .uri(uri -> uri.path("/latest")
                            .queryParam("base", from.getCurrencyCode())
                            .queryParam("symbols", to.getCurrencyCode())
                            .build())
                    .exchange((request, response) -> {
                        HttpStatusCode status = response.getStatusCode();
                        if (status.isSameCodeAs(HttpStatus.NOT_FOUND) || status.isSameCodeAs(HttpStatus.UNPROCESSABLE_CONTENT)) {
                            log.info("Exchange rate provider does not support {} -> {}", from, to);
                            return Optional.empty();
                        }
                        if (!status.is2xxSuccessful()) {
                            throw new ExternalServiceException(SERVICE, "Provider answered with HTTP " + status.value());
                        }
                        return Optional.of(toRate(response.bodyTo(LatestRates.class), from, to));
                    });
        } catch (RestClientException e) {
            throw new ExternalServiceException(SERVICE, "Provider is unreachable or sent an unreadable answer", e);
        }
    }

    private static ExchangeRate toRate(LatestRates body, Currency from, Currency to) {
        BigDecimal rate = body == null || body.rates() == null ? null : body.rates().get(to.getCurrencyCode());
        if (rate == null || rate.signum() <= 0 || body.date() == null) {
            throw new ExternalServiceException(SERVICE, "Provider sent no usable rate for %s -> %s".formatted(from, to));
        }
        return new ExchangeRate(from, to, rate, body.date());
    }

    /** Provider's response body. Only what we need; other fields are ignored. */
    record LatestRates(String base, LocalDate date, Map<String, BigDecimal> rates) {
    }
}
