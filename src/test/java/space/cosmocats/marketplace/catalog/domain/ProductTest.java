package space.cosmocats.marketplace.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.Money;

class ProductTest {

    private static final UUID ID = UUID.randomUUID();
    private static final UUID CATEGORY = UUID.randomUUID();
    private static final Money PRICE = Money.of("9.99", "USD");

    private static Product product(String name, String description, Money price, int stock, String email) {
        return new Product(ID, name, description, price, CATEGORY, stock, email);
    }

    private static Product valid() {
        return product("Star Bowl", "Bowl with stars on it", PRICE, 10, "cats@nebula.space");
    }

    @Test
    void stripsTextFields() {
        Product product = product("  Star Bowl ", " Bowl with stars on it ", PRICE, 10, " cats@nebula.space ");

        assertThat(product.name()).isEqualTo("Star Bowl");
        assertThat(product.description()).isEqualTo("Bowl with stars on it");
        assertThat(product.sellerEmail()).isEqualTo("cats@nebula.space");
    }

    @Test
    void nameIsRequired() {
        assertViolates(BusinessRule.PRODUCT_NAME_REQUIRED, () -> product(null, "desc", PRICE, 1, "a@b.c"));
        assertViolates(BusinessRule.PRODUCT_NAME_REQUIRED, () -> product("   ", "desc", PRICE, 1, "a@b.c"));
    }

    @Test
    void nameMustMentionSomethingCosmic() {
        assertViolates(BusinessRule.PRODUCT_NAME_COSMIC, () -> product("Plain Bowl", "desc", PRICE, 1, "a@b.c"));
    }

    @Test
    void descriptionIsRequired() {
        assertViolates(BusinessRule.PRODUCT_DESCRIPTION_REQUIRED, () -> product("Star Bowl", null, PRICE, 1, "a@b.c"));
        assertViolates(BusinessRule.PRODUCT_DESCRIPTION_REQUIRED, () -> product("Star Bowl", " ", PRICE, 1, "a@b.c"));
    }

    @Test
    void priceMustBePositive() {
        assertViolates(BusinessRule.PRODUCT_PRICE_POSITIVE, () -> product("Star Bowl", "desc", Money.of("0", "USD"), 1, "a@b.c"));
    }

    @Test
    void stockCannotBeNegative() {
        assertViolates(BusinessRule.STOCK_NOT_NEGATIVE, () -> product("Star Bowl", "desc", PRICE, -1, "a@b.c"));
    }

    @Test
    void sellerEmailIsRequired() {
        assertViolates(BusinessRule.PRODUCT_SELLER_EMAIL_REQUIRED, () -> product("Star Bowl", "desc", PRICE, 1, null));
        assertViolates(BusinessRule.PRODUCT_SELLER_EMAIL_REQUIRED, () -> product("Star Bowl", "desc", PRICE, 1, " "));
    }
}
