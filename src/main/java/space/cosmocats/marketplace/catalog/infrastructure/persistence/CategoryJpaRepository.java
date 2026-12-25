package space.cosmocats.marketplace.catalog.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryJpaRepository extends JpaRepository<CategoryEntity, Long> {

    @EntityGraph(attributePaths = "parent")
    Optional<CategoryEntity> findByPublicId(UUID publicId);

    @EntityGraph(attributePaths = "parent")
    List<CategoryEntity> findAllByOrderByNameAscPublicIdAsc();

    boolean existsByPublicId(UUID publicId);

    boolean existsByParentPublicId(UUID parentPublicId);

    long deleteByPublicId(UUID publicId);
}
