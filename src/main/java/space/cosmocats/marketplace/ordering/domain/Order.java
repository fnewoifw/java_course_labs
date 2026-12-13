package space.cosmocats.marketplace.ordering.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.ORDER_HAS_LINES;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.ORDER_TRANSITION_ALLOWED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.SAME_CURRENCY;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import space.cosmocats.marketplace.shared.domain.Money;

/**
 * An order, identified by its human-readable number (e.g. CC-000042).
 * New orders are created only through {@link #place}, which always starts in {@link OrderStatus#NEW};
 * afterwards the status changes only through {@link #moveTo}, which follows {@link OrderStatus#canMoveTo}.
 * The total is derived from the lines and is never stored separately.
 */
public final class Order {

    private final String number;
    private final UUID customerId;
    private final List<OrderLine> lines;
    private final Instant placedAt;
    private OrderStatus status;

    private Order(String number, UUID customerId, List<OrderLine> lines, Instant placedAt, OrderStatus status) {
        this.number = Objects.requireNonNull(number, "number");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.placedAt = Objects.requireNonNull(placedAt, "placedAt");
        this.lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        this.status = Objects.requireNonNull(status, "status");

        ORDER_HAS_LINES.require(!this.lines.isEmpty(), "An order needs at least one line.");
        SAME_CURRENCY.require(this.lines.stream().map(line -> line.unitPrice().currency()).distinct().count() == 1,
                "All lines of an order must be priced in one currency.");
    }

    public static Order place(String number, UUID customerId, List<OrderLine> lines, Instant placedAt) {
        return new Order(number, customerId, lines, placedAt, OrderStatus.NEW);
    }

    /** Rebuilds an order that already exists in storage, with the status it has there. Not for new orders. */
    public static Order restore(String number, UUID customerId, List<OrderLine> lines, Instant placedAt,
                                OrderStatus status) {
        return new Order(number, customerId, lines, placedAt, status);
    }

    public void moveTo(OrderStatus next) {
        Objects.requireNonNull(next, "next");
        ORDER_TRANSITION_ALLOWED.require(status.canMoveTo(next),
                "Order '%s' cannot go from %s to %s.".formatted(number, status, next));
        status = next;
    }

    public Money getTotal() {
        return lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(Money::plus)
                .orElseThrow();
    }

    public String getNumber() {
        return number;
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public List<OrderLine> getLines() {
        return lines;
    }

    public Instant getPlacedAt() {
        return placedAt;
    }

    public OrderStatus getStatus() {
        return status;
    }
}
