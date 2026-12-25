package space.cosmocats.marketplace.ordering.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.Money;

class OrderTest {

    private static final String NUMBER = "CC-000042";
    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final Instant PLACED_AT = Instant.parse("2026-12-01T10:00:00Z");

    private static OrderLine line(String price, String currency, int quantity) {
        return new OrderLine(UUID.randomUUID(), "Star Bowl", Money.of(price, currency), quantity);
    }

    private static Order order() {
        return Order.place(NUMBER, CUSTOMER, List.of(line("4.50", "USD", 2), line("10.00", "USD", 1)), PLACED_AT);
    }

    @Test
    void newOrderStartsAsNew() {
        Order order = order();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(order.getNumber()).isEqualTo(NUMBER);
        assertThat(order.getLines()).hasSize(2);
    }

    @Test
    void totalIsTheSumOfLines() {
        assertThat(order().getTotal()).isEqualTo(Money.of("19.00", "USD"));
    }

    @Test
    void orderNeedsAtLeastOneLine() {
        assertViolates(BusinessRule.ORDER_HAS_LINES, () -> Order.place(NUMBER, CUSTOMER, List.of(), PLACED_AT));
    }

    @Test
    void linesMustUseOneCurrency() {
        assertViolates(BusinessRule.SAME_CURRENCY,
                () -> Order.place(NUMBER, CUSTOMER, List.of(line("1", "USD", 1), line("1", "EUR", 1)), PLACED_AT));
    }

    @Test
    void lineQuantityMustBePositive() {
        assertViolates(BusinessRule.LINE_QUANTITY_POSITIVE, () -> line("1", "USD", 0));
    }

    @Test
    void followsTheHappyLifecycle() {
        Order order = order();

        order.moveTo(OrderStatus.PAID);
        order.moveTo(OrderStatus.SHIPPED);
        order.moveTo(OrderStatus.DELIVERED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void restoreKeepsTheStoredStatus() {
        Order order = Order.restore(NUMBER, CUSTOMER, List.of(line("1", "USD", 1)), PLACED_AT, OrderStatus.SHIPPED);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.SHIPPED);
        order.moveTo(OrderStatus.DELIVERED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DELIVERED);
    }

    @ParameterizedTest
    @CsvSource({
            "NEW, PAID, true", "NEW, CANCELLED, true", "NEW, SHIPPED, false", "NEW, DELIVERED, false",
            "PAID, SHIPPED, true", "PAID, CANCELLED, true", "PAID, NEW, false",
            "SHIPPED, DELIVERED, true", "SHIPPED, CANCELLED, false",
            "DELIVERED, CANCELLED, false", "CANCELLED, PAID, false"
    })
    void allowedTransitions(OrderStatus from, OrderStatus to, boolean allowed) {
        assertThat(from.canMoveTo(to)).isEqualTo(allowed);
    }
}
