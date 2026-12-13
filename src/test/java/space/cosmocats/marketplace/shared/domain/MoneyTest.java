package space.cosmocats.marketplace.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

class MoneyTest {

    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Currency JPY = Currency.getInstance("JPY");

    @Test
    void keepsExactlyTheMinorUnitsOfTheCurrency() {
        assertThat(Money.of("12", "USD").amount()).isEqualByComparingTo("12.00").hasScaleOf(2);
        assertThat(Money.of("150", "JPY").amount()).hasScaleOf(0);
    }

    @Test
    void sameSumWithDifferentScaleIsEqual() {
        assertThat(Money.of("12", "USD")).isEqualTo(Money.of("12.00", "USD"));
    }

    @Test
    void rejectsNegativeAmount() {
        assertViolates(BusinessRule.AMOUNT_NOT_NEGATIVE, () -> Money.of("-0.01", "USD"));
    }

    @Test
    void rejectsMoreDecimalsThanTheCurrencyHas() {
        assertViolates(BusinessRule.AMOUNT_FITS_CURRENCY, () -> Money.of("1.5", "JPY"));
        assertViolates(BusinessRule.AMOUNT_FITS_CURRENCY, () -> Money.of("1.999", "USD"));
    }

    @Test
    void trailingZerosDoNotCountAsDecimals() {
        assertThat(Money.of("100.000", "JPY").amount()).isEqualByComparingTo("100");
    }

    @Test
    void addsMoneyInTheSameCurrency() {
        assertThat(Money.of("1.10", "USD").plus(Money.of("2.25", "USD"))).isEqualTo(Money.of("3.35", "USD"));
    }

    @Test
    void multipliesByQuantity() {
        assertThat(Money.of("4.50", "USD").times(3)).isEqualTo(Money.of("13.50", "USD"));
    }

    @Test
    void convertsWithBankersRoundingToTheTargetCurrency() {
        Money price = Money.of("19.99", "USD");

        assertThat(price.convertTo(EUR, new BigDecimal("0.9234"))).isEqualTo(Money.of("18.46", "EUR"));
        assertThat(price.convertTo(JPY, new BigDecimal("151.37"))).isEqualTo(Money.of("3026", "JPY"));
        assertThat(Money.of("0.05", "USD").convertTo(EUR, new BigDecimal("0.5"))).isEqualTo(Money.of("0.02", "EUR"));
    }
}
