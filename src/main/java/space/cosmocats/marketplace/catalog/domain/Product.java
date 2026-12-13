package space.cosmocats.marketplace.catalog.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.LINE_QUANTITY_POSITIVE;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_DESCRIPTION_REQUIRED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_NAME_COSMIC;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_NAME_REQUIRED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_PRICE_POSITIVE;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_SELLER_EMAIL_REQUIRED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.STOCK_NOT_NEGATIVE;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.STOCK_SUFFICIENT;

import java.util.Objects;
import java.util.UUID;
import space.cosmocats.marketplace.shared.domain.Money;

/**
 * A product on sale. Immutable: every change returns a new instance,
 * and the compact constructor makes an invalid product impossible to create.
 */
public record Product(UUID id, String name, String description, Money price, UUID categoryId, int stock,
                      String sellerEmail) {

    public Product {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(categoryId, "categoryId");
        name = name == null ? "" : name.strip();
        description = description == null ? "" : description.strip();
        sellerEmail = sellerEmail == null ? "" : sellerEmail.strip();

        PRODUCT_NAME_REQUIRED.require(!name.isEmpty(), "Product name must not be blank.");
        PRODUCT_NAME_COSMIC.require(SpaceVocabulary.mentionedIn(name),
                "Product name '%s' must mention something cosmic (star, galaxy, comet...).".formatted(name));
        PRODUCT_DESCRIPTION_REQUIRED.require(!description.isEmpty(), "Product description must not be blank.");
        PRODUCT_PRICE_POSITIVE.require(price.isPositive(), "Product price must be greater than 0.");
        STOCK_NOT_NEGATIVE.require(stock >= 0, "Stock must not be negative, got %d.".formatted(stock));
        PRODUCT_SELLER_EMAIL_REQUIRED.require(!sellerEmail.isEmpty(), "Seller email must not be blank.");
    }

    public static Product from(UUID id, ProductDraft draft) {
        return new Product(id, draft.name(), draft.description(), draft.price(), draft.categoryId(), draft.stock(),
                draft.sellerEmail());
    }

    /** Takes {@code quantity} items out of stock, e.g. when an order is placed. */
    public Product reserve(int quantity) {
        LINE_QUANTITY_POSITIVE.require(quantity > 0, "Quantity to reserve must be greater than 0.");
        STOCK_SUFFICIENT.require(quantity <= stock,
                "Only %d of '%s' left, %d requested.".formatted(stock, name, quantity));
        return new Product(id, name, description, price, categoryId, stock - quantity, sellerEmail);
    }

    public Product restock(int quantity) {
        LINE_QUANTITY_POSITIVE.require(quantity > 0, "Quantity to restock must be greater than 0.");
        return new Product(id, name, description, price, categoryId, Math.addExact(stock, quantity), sellerEmail);
    }
}
