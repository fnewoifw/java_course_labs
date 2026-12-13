package space.cosmocats.marketplace.catalog.application.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import space.cosmocats.marketplace.shared.domain.Money;

/** A product price shown in another currency, with the rate that was used. */
public record PriceQuote(UUID productId, Money original, Money converted, BigDecimal rate, LocalDate rateDate) {
}
