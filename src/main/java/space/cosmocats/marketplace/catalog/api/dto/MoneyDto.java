package space.cosmocats.marketplace.catalog.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import space.cosmocats.marketplace.catalog.api.validation.IsoCurrency;

/** {@code {"amount": 19.99, "currency": "USD"}} — the same shape in requests and responses. */
public record MoneyDto(
        @NotNull(message = "is required")
        @DecimalMin(value = "0", inclusive = false, message = "must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "must have at most 10 integer and 2 fraction digits")
        BigDecimal amount,

        @NotBlank(message = "is required")
        @IsoCurrency
        String currency
) {
}
