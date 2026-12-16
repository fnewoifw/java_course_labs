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
 * An order. It can only be created through {@link #place}, which always starts in {@link OrderStatus#NEW};
 * afterwards the status changes only through {@link #moveTo}, which follows {@link OrderStatus#canMoveTo}.
 * The total is derived from the lines and is never stored separately.
 */
public final class Order {

    private final UUID id;
    private final UUID customerId;
    private final List<OrderLine> lines;
    private final Instant placedAt;
    private OrderStatus status;

    private Order(UUID id, UUID customerId, List<OrderLine> lines, Instant placedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.placedAt = Objects.requireNonNull(placedAt, "placedAt");
        this.lines = List.copyOf(Objects.requireNonNull(lines, "lines"));
        this.status = OrderStatus.NEW;

        ORDER_HAS_LINES.require(!this.lines.isEmpty(), "An order needs at least one line.");
        SAME_CURRENCY.require(this.lines.stream().map(line -> line.unitPrice().currency()).distinct().count() == 1,
                "All lines of an order must be priced in one currency.");
    }

    public static Order place(UUID id, UUID customerId, List<OrderLine> lines, Instant placedAt) {
        return new Order(id, customerId, lines, placedAt);
    }

    public void moveTo(OrderStatus next) {
        Objects.requireNonNull(next, "next");
        ORDER_TRANSITION_ALLOWED.require(status.canMoveTo(next),
                "Order '%s' cannot go from %s to %s.".formatted(id, status, next));
        status = next;
    }

    public Money total() {
        return lines.stream()
                .map(OrderLine::lineTotal)
                .reduce(Money::plus)
                .orElseThrow();
    }

    public UUID id() {
        return id;
    }

    public UUID customerId() {
        return customerId;
    }

    public List<OrderLine> lines() {
        return lines;
    }

    public Instant placedAt() {
        return placedAt;
    }

    public OrderStatus status() {
        return status;
    }
}
