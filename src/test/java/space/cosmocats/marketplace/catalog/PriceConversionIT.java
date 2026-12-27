package space.cosmocats.marketplace.catalog;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import space.cosmocats.marketplace.support.PostgresContainerConfig;

/** Whole application, with the external exchange-rate API replaced by a WireMock stub. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
@WithMockUser(roles = "ADMIN")
class PriceConversionIT {

    private static final String YARN_PRICE = "/api/products/a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01/price";

    @RegisterExtension
    static WireMockExtension rates = WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void exchangeRatesUrl(DynamicPropertyRegistry registry) {
        registry.add("cosmo.exchange-rates.base-url", () -> rates.baseUrl() + "/v1");
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void convertsPriceWithStubbedRate() throws Exception {
        rates.stubFor(get(urlPathEqualTo("/v1/latest"))
                .withQueryParam("base", equalTo("USD"))
                .withQueryParam("symbols", equalTo("EUR"))
                .willReturn(okJson("{\"amount\": 1.0, \"base\": \"USD\", \"date\": \"2026-12-04\", \"rates\": {\"EUR\": 0.9234}}")));

        mvc.perform(MockMvcRequestBuilders.get(YARN_PRICE).param("currency", "EUR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.original.amount").value(19.99))
                .andExpect(jsonPath("$.converted.amount").value(18.46))
                .andExpect(jsonPath("$.converted.currency").value("EUR"))
                .andExpect(jsonPath("$.rate").value(0.9234));
    }

    @Test
    void unsupportedCurrencyIs422() throws Exception {
        rates.stubFor(get(urlPathEqualTo("/v1/latest")).willReturn(aResponse().withStatus(404)));

        mvc.perform(MockMvcRequestBuilders.get(YARN_PRICE).param("currency", "BRL"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.rule").value("currency-convertible"));
    }

    @Test
    void providerOutageIs502() throws Exception {
        rates.stubFor(get(urlPathEqualTo("/v1/latest")).willReturn(aResponse().withStatus(503)));

        mvc.perform(MockMvcRequestBuilders.get(YARN_PRICE).param("currency", "CHF"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.service").value("exchange-rates"));
    }
}
