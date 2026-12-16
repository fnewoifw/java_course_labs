package space.cosmocats.marketplace.ordering.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.LINE_QUANTITY_POSITIVE;

import java.util.Objects;
import java.util.UUID;
import space.cosmocats.marketplace.shared.domain.Money;

/**
 * One position of an order. Name and price are copied when the order is placed,
 * so later changes to the product do not rewrite past orders.
 */
public record OrderLine(UUID productId, String productName, Money unitPrice, int quantity) {

    public OrderLine {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(productName, "productName");
        Objects.requireNonNull(unitPrice, "unitPrice");
        LINE_QUANTITY_POSITIVE.require(quantity > 0, "Order quantity must be greater than 0, got %d.".formatted(quantity));
    }

    public Money lineTotal() {
        return unitPrice.times(quantity);
    }
}
