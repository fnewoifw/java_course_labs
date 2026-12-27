package space.cosmocats.marketplace.catalog.application.pricing;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.CURRENCY_CONVERTIBLE;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Currency;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.security.Access;

/** Shows a product's price in the currency the buyer asks for. Separate from CRUD: it has its own dependency. */
@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize(Access.USER)
public class PriceQuoteService {

    private final ProductService productService;
    private final ExchangeRates exchangeRates;
    private final Clock clock;

    public PriceQuote quote(UUID productId, Currency target) {
        Product product = productService.get(productId);
        Money price = product.price();
        if (price.currency().equals(target)) {
            return new PriceQuote(productId, price, price, BigDecimal.ONE, LocalDate.now(clock));
        }

        ExchangeRate rate = exchangeRates.latest(price.currency(), target)
                .orElseThrow(() -> new BusinessRuleViolationException(CURRENCY_CONVERTIBLE,
                        "Prices cannot be converted from %s to %s."
                                .formatted(price.currency().getCurrencyCode(), target.getCurrencyCode())));
        Money converted = price.convertTo(target, rate.rate());
        log.debug("Quoted product id={} {} -> {} at rate {} ({})",
                productId, price, converted, rate.rate(), rate.date());
        return new PriceQuote(productId, price, converted, rate.rate(), rate.date());
    }
}
