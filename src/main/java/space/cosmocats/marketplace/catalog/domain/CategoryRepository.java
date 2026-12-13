package space.cosmocats.marketplace.catalog.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Where categories are kept. */
public interface CategoryRepository {

    UUID nextId();

    /** All categories, sorted by name. There are few of them, so no paging. */
    List<Category> findAll();

    Optional<Category> findById(UUID id);

    boolean existsById(UUID id);

    /** {@code true} if products or subcategories point to this category, so it cannot be deleted. */
    boolean isInUse(UUID id);

    /** Inserts a new category or replaces the one with the same id. */
    void save(Category category);

    /** @return {@code false} if there was nothing to delete */
    boolean deleteById(UUID id);
}
