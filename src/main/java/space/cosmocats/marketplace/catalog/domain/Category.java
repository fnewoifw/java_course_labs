package space.cosmocats.marketplace.catalog.domain;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_DESCRIPTION_REQUIRED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_NAME_REQUIRED;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_NOT_OWN_PARENT;

import java.util.Objects;
import java.util.UUID;

/** A product category. Categories can be nested; {@code parentId} is {@code null} for a top-level one. */
public record Category(UUID id, String name, String description, UUID parentId) {

    public Category {
        Objects.requireNonNull(id, "id");
        name = name == null ? "" : name.strip();
        description = description == null ? "" : description.strip();

        CATEGORY_NAME_REQUIRED.require(!name.isEmpty(), "Category name must not be blank.");
        CATEGORY_DESCRIPTION_REQUIRED.require(!description.isEmpty(), "Category description must not be blank.");
        CATEGORY_NOT_OWN_PARENT.require(!id.equals(parentId), "Category '%s' cannot be its own parent.".formatted(id));
    }

    public boolean isTopLevel() {
        return parentId == null;
    }
}
