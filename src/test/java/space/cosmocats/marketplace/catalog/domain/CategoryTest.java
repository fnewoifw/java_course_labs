package space.cosmocats.marketplace.catalog.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import space.cosmocats.marketplace.shared.domain.BusinessRule;

class CategoryTest {

    private static final UUID ID = UUID.randomUUID();

    @Test
    void topLevelCategoryHasNoParent() {
        Category toys = new Category(ID, " Toys ", " Things to play with ", null);

        assertThat(toys.isTopLevel()).isTrue();
        assertThat(toys.name()).isEqualTo("Toys");
        assertThat(toys.description()).isEqualTo("Things to play with");
    }

    @Test
    void nameAndDescriptionAreRequired() {
        assertViolates(BusinessRule.CATEGORY_NAME_REQUIRED, () -> new Category(ID, null, "desc", null));
        assertViolates(BusinessRule.CATEGORY_DESCRIPTION_REQUIRED, () -> new Category(ID, "Toys", " ", null));
        assertViolates(BusinessRule.CATEGORY_DESCRIPTION_REQUIRED, () -> new Category(ID, "Toys", null, null));
    }

    @Test
    void cannotBeItsOwnParent() {
        assertViolates(BusinessRule.CATEGORY_NOT_OWN_PARENT, () -> new Category(ID, "Toys", "desc", ID));
    }
}
