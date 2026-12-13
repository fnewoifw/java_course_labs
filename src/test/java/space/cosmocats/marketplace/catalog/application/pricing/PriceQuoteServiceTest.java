package space.cosmocats.marketplace.catalog.application.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class PriceQuoteServiceTest {

    private static final UUID ID = UUID.randomUUID();
    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC);
    private static final Product PRODUCT = new Product(ID, "Cosmic Milk", "Milk from the Andromeda galaxy",
            Money.of("19.99", "USD"), UUID.randomUUID(), 10, "a@b.space");

    @Mock
    private ProductService productService;

    @Mock
    private ExchangeRates exchangeRates;

    private PriceQuoteService service;

    @BeforeEach
    void setUp() {
        service = new PriceQuoteService(productService, exchangeRates, CLOCK);
    }

    @Test
    void convertsPriceWithTheLatestRate() {
        when(productService.get(ID)).thenReturn(PRODUCT);
        LocalDate rateDate = LocalDate.of(2026, 12, 4);
        when(exchangeRates.latest(USD, EUR))
                .thenReturn(Optional.of(new ExchangeRate(USD, EUR, new BigDecimal("0.9234"), rateDate)));

        PriceQuote quote = service.quote(ID, EUR);

        assertThat(quote).isEqualTo(new PriceQuote(ID, Money.of("19.99", "USD"), Money.of("18.46", "EUR"),
                new BigDecimal("0.9234"), rateDate));
    }

    @Test
    void unsupportedCurrencyBreaksBusinessRule() {
        when(productService.get(ID)).thenReturn(PRODUCT);
        when(exchangeRates.latest(USD, EUR)).thenReturn(Optional.empty());

        assertViolates(BusinessRule.CURRENCY_CONVERTIBLE, () -> service.quote(ID, EUR));
    }

    @Test
    void unknownProductIsNotFound() {
        when(productService.get(ID)).thenThrow(new ResourceNotFoundException("Product", ID));

        assertThatThrownBy(() -> service.quote(ID, EUR)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(exchangeRates);
    }

    @Test
    void exchangeRateMustBePositive() {
        LocalDate date = LocalDate.of(2026, 12, 4);

        assertThatThrownBy(() -> new ExchangeRate(USD, EUR, BigDecimal.ZERO, date))
                .isInstanceOf(IllegalStateException.class);
    }
}
