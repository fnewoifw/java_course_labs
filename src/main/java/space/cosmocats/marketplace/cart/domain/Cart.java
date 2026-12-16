package space.cosmocats.marketplace.cart.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.CART_CONTAINS_PRODUCT;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * A buyer's cart: at most one line per product, in the order the products were added.
 * Lines can be changed only through the methods below; {@link #lines()} is a read-only snapshot.
 */
public final class Cart {

    private final UUID buyerId;
    private final Map<UUID, CartLine> lines = new LinkedHashMap<>();

    public Cart(UUID buyerId) {
        this.buyerId = Objects.requireNonNull(buyerId, "buyerId");
    }

    /** Adds {@code quantity} items; if the product is already in the cart, the quantities are summed. */
    public void add(UUID productId, int quantity) {
        CartLine added = new CartLine(productId, quantity);
        lines.merge(productId, added,
                (existing, extra) -> new CartLine(productId, Math.addExact(existing.quantity(), extra.quantity())));
    }

    public void setQuantity(UUID productId, int quantity) {
        requireContains(productId);
        lines.put(productId, new CartLine(productId, quantity));
    }

    public void remove(UUID productId) {
        requireContains(productId);
        lines.remove(productId);
    }

    public void empty() {
        lines.clear();
    }

    public UUID buyerId() {
        return buyerId;
    }

    public List<CartLine> lines() {
        return List.copyOf(lines.values());
    }

    public int totalItems() {
        return lines.values().stream().mapToInt(CartLine::quantity).sum();
    }

    private void requireContains(UUID productId) {
        CART_CONTAINS_PRODUCT.require(lines.containsKey(productId),
                "Product '%s' is not in the cart.".formatted(productId));
    }
}
