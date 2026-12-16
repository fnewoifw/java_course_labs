package space.cosmocats.marketplace.catalog.domain;

import java.util.UUID;
import space.cosmocats.marketplace.shared.domain.Money;

/**
 * Everything a client may set on a product. Not validated on its own:
 * it becomes a {@link Product} only through {@link Product#from(UUID, ProductDraft)}, which checks the rules.
 */
public record ProductDraft(String name, String description, Money price, UUID categoryId, int stock,
                           String sellerEmail) {
}
