package space.cosmocats.marketplace.catalog.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PriceQuoteResponse(
        UUID productId,
        MoneyDto original,
        MoneyDto converted,
        BigDecimal rate,
        LocalDate rateDate
) {
}
