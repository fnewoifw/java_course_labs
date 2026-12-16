package space.cosmocats.marketplace.ordering.domain;

/**
 * Lifecycle of an order. The allowed moves are defined here, next to the states:
 * <pre>
 * NEW -> PAID -> SHIPPED -> DELIVERED
 *  \______\_____> CANCELLED
 * </pre>
 */
public enum OrderStatus {
    NEW,
    PAID,
    SHIPPED,
    DELIVERED,
    CANCELLED;

    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case NEW -> next == PAID || next == CANCELLED;
            case PAID -> next == SHIPPED || next == CANCELLED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    public boolean isFinal() {
        return this == DELIVERED || this == CANCELLED;
    }
}
