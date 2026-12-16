package space.cosmocats.marketplace.cart.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.LINE_QUANTITY_POSITIVE;

import java.util.Objects;
import java.util.UUID;

/** How many items of one product the buyer has put into the cart. */
public record CartLine(UUID productId, int quantity) {

    public CartLine {
        Objects.requireNonNull(productId, "productId");
        LINE_QUANTITY_POSITIVE.require(quantity > 0, "Cart quantity must be greater than 0, got %d.".formatted(quantity));
    }
}
