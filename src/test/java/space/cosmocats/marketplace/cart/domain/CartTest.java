package space.cosmocats.marketplace.cart.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import space.cosmocats.marketplace.shared.domain.BusinessRule;

class CartTest {

    private static final UUID BUYER = UUID.randomUUID();
    private static final UUID MILK = UUID.randomUUID();
    private static final UUID YARN = UUID.randomUUID();

    private Cart cart;

    @BeforeEach
    void setUp() {
        cart = new Cart(BUYER);
    }

    @Test
    void newCartIsEmpty() {
        assertThat(cart.buyerId()).isEqualTo(BUYER);
        assertThat(cart.lines()).isEmpty();
        assertThat(cart.totalItems()).isZero();
    }

    @Test
    void addingTheSameProductSumsQuantities() {
        cart.add(MILK, 2);
        cart.add(YARN, 1);
        cart.add(MILK, 3);

        assertThat(cart.lines()).containsExactly(new CartLine(MILK, 5), new CartLine(YARN, 1));
        assertThat(cart.totalItems()).isEqualTo(6);
    }

    @Test
    void cannotAddZeroOrNegativeQuantity() {
        assertViolates(BusinessRule.LINE_QUANTITY_POSITIVE, () -> cart.add(MILK, 0));
        assertViolates(BusinessRule.LINE_QUANTITY_POSITIVE, () -> cart.add(MILK, -5));
    }

    @Test
    void setQuantityReplacesTheLine() {
        cart.add(MILK, 2);

        cart.setQuantity(MILK, 7);

        assertThat(cart.lines()).containsExactly(new CartLine(MILK, 7));
    }

    @Test
    void removeDeletesTheLine() {
        cart.add(MILK, 1);
        cart.add(YARN, 1);

        cart.remove(MILK);
        assertThat(cart.lines()).containsExactly(new CartLine(YARN, 1));
    }
}
