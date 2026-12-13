package space.cosmocats.marketplace.catalog.infrastructure.persistence;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_PARENT_EXISTS;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;

/** {@link CategoryRepository} on PostgreSQL. */
@Repository
@RequiredArgsConstructor
public class CategoryPersistenceAdapter implements CategoryRepository {

    private final CategoryJpaRepository categories;
    private final ProductJpaRepository products;

    @Override
    public UUID nextId() {
        return UUID.randomUUID();
    }

    @Override
    public List<Category> findAll() {
        return categories.findAllByOrderByNameAscPublicIdAsc().stream()
                .map(CategoryPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return categories.findByPublicId(id).map(CategoryPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return categories.existsByPublicId(id);
    }

    @Override
    public boolean isInUse(UUID id) {
        return products.existsByCategoryPublicId(id) || categories.existsByParentPublicId(id);
    }

    @Override
    public void save(Category category) {
        CategoryEntity entity = categories.findByPublicId(category.id())
                .orElseGet(() -> new CategoryEntity(category.id()));
        entity.setName(category.name());
        entity.setDescription(category.description());
        entity.setParent(category.isTopLevel() ? null : categories.findByPublicId(category.parentId())
                .orElseThrow(() -> new BusinessRuleViolationException(CATEGORY_PARENT_EXISTS,
                        "Parent category '%s' does not exist.".formatted(category.parentId()))));
        categories.save(entity);
    }

    @Override
    public boolean deleteById(UUID id) {
        long deleted = categories.deleteByPublicId(id);
        categories.flush();
        return deleted > 0;
    }

    private static Category toDomain(CategoryEntity entity) {
        UUID parentId = entity.getParent() == null ? null : entity.getParent().getPublicId();
        return new Category(entity.getPublicId(), entity.getName(), entity.getDescription(), parentId);
    }
}
