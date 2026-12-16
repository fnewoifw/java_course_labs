package space.cosmocats.marketplace.shared.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.AMOUNT_FITS_CURRENCY;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.AMOUNT_NOT_NEGATIVE;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.SAME_CURRENCY;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * A non-negative amount in one currency. The amount always carries exactly the currency's minor units
 * (12 USD is stored as 12.00, JPY has none), so equal sums are equal records.
 */
public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currency, "currency");
        AMOUNT_NOT_NEGATIVE.require(amount.signum() >= 0, "Amount must not be negative, got %s.".formatted(amount));
        int minorUnits = minorUnits(currency);
        AMOUNT_FITS_CURRENCY.require(amount.stripTrailingZeros().scale() <= minorUnits,
                "%s allows at most %d decimal places, got %s."
                        .formatted(currency.getCurrencyCode(), minorUnits, amount.toPlainString()));
        amount = amount.setScale(minorUnits, RoundingMode.UNNECESSARY);
    }

    public static Money of(String amount, String currencyCode) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currencyCode));
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money plus(Money other) {
        SAME_CURRENCY.require(currency.equals(other.currency),
                "Cannot add %s to %s.".formatted(other.currency, currency));
        return new Money(amount.add(other.amount), currency);
    }

    public Money times(int factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)), currency);
    }

    /** Converts with the given rate (1 unit of this currency = {@code rate} units of {@code target}), banker's rounding. */
    public Money convertTo(Currency target, BigDecimal rate) {
        BigDecimal converted = amount.multiply(rate).setScale(minorUnits(target), RoundingMode.HALF_EVEN);
        return new Money(converted, target);
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    private static int minorUnits(Currency currency) {
        return Math.max(currency.getDefaultFractionDigits(), 0);
    }
}
