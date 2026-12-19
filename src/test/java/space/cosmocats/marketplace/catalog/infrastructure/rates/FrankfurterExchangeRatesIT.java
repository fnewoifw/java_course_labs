package space.cosmocats.marketplace.catalog.infrastructure.rates;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import space.cosmocats.marketplace.catalog.application.pricing.ExchangeRate;
import space.cosmocats.marketplace.shared.integration.ExternalServiceException;

class FrankfurterExchangeRatesIT {

    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");

    @RegisterExtension
    static WireMockExtension rates = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    private FrankfurterExchangeRates client;

    @BeforeEach
    void setUp() {
        client = new FrankfurterExchangeRates(new ExchangeRatesProperties(
                URI.create(rates.baseUrl() + "/v1"), Duration.ofSeconds(2), Duration.ofSeconds(2)));
    }

    private static void stubLatest(com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder response) {
        rates.stubFor(get(urlPathEqualTo("/v1/latest")).willReturn(response));
    }

    @Test
    void readsTheRateFromTheProvider() {
        stubLatest(okJson("""
                {"amount": 1.0, "base": "USD", "date": "2026-12-04", "rates": {"EUR": 0.9234}}
                """));

        assertThat(client.latest(USD, EUR))
                .contains(new ExchangeRate(USD, EUR, new BigDecimal("0.9234"), LocalDate.of(2026, 12, 4)));

        rates.verify(getRequestedFor(urlPathEqualTo("/v1/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .withHeader("Accept", equalTo("application/json")));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 500, 503})
    void providerErrorIsExternalServiceFailure(int status) {
        stubLatest(aResponse().withStatus(status));

        assertThatThrownBy(() -> client.latest(USD, EUR))
                .isInstanceOfSatisfying(ExternalServiceException.class,
                        e -> assertThat(e.service()).isEqualTo("exchange-rates"))
                .hasMessageContaining("HTTP " + status);
    }
}
