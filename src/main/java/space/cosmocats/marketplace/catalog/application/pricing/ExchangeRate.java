package space.cosmocats.marketplace.catalog.application.pricing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.Objects;

/** 1 unit of {@code from} costs {@code rate} units of {@code to}, as published on {@code date}. */
public record ExchangeRate(Currency from, Currency to, BigDecimal rate, LocalDate date) {

    public ExchangeRate {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(rate, "rate");
        Objects.requireNonNull(date, "date");
        if (rate.signum() <= 0) {
            throw new IllegalStateException("Exchange rate must be positive, got " + rate);
        }
    }
}
