package space.cosmocats.marketplace.catalog.domain;

import java.util.Optional;
import java.util.UUID;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/**
 * Where products are kept. The domain owns this contract; the storage that fulfils it
 * (PostgreSQL through JPA) lives in {@code catalog.infrastructure}.
 */
public interface ProductRepository {

    /** Identity for a new product, so ids are issued by the store and never by the client. */
    UUID nextId();

    /** Pages are ordered by name, then by id, so the same request always returns the same items. */
    Page<Product> findPage(PageSpec spec);

    Optional<Product> findById(UUID id);

    boolean existsById(UUID id);

    /** {@code true} if another product (not {@code exceptId}) in this category already has this name. */
    boolean nameTakenInCategory(String name, UUID categoryId, UUID exceptId);

    /** Inserts a new product or replaces the one with the same id. */
    void save(Product product);

    /** @return {@code false} if there was nothing to delete */
    boolean deleteById(UUID id);
}
