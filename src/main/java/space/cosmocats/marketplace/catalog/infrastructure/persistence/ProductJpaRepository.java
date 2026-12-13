package space.cosmocats.marketplace.catalog.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, Long> {

    @EntityGraph(attributePaths = {"category", "seller"})
    Optional<ProductEntity> findByPublicId(UUID publicId);

    /** Same as findAll(Pageable), but loads category and seller in the same query. */
    @EntityGraph(attributePaths = {"category", "seller"})
    Page<ProductEntity> findAllBy(Pageable pageable);

    boolean existsByPublicId(UUID publicId);

    boolean existsByCategoryPublicId(UUID categoryPublicId);

    boolean existsByNameAndCategoryPublicId(String name, UUID categoryPublicId);

    boolean existsByNameAndCategoryPublicIdAndPublicIdNot(String name, UUID categoryPublicId, UUID publicId);

    long deleteByPublicId(UUID publicId);
}
