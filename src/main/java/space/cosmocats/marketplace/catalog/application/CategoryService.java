package space.cosmocats.marketplace.catalog.application;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_HIERARCHY_ACYCLIC;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.CATEGORY_PARENT_EXISTS;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryDraft;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.shared.domain.ResourceConflictException;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.security.Access;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize(Access.USER)
public class CategoryService {

    static final String RESOURCE = "Category";

    private final CategoryRepository categories;

    public List<Category> list() {
        return categories.findAll();
    }

    public Category get(UUID id) {
        return categories.findById(id).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }

    @Transactional
    @PreAuthorize(Access.ADMIN)
    public Category create(CategoryDraft draft) {
        Category category = toCategory(categories.nextId(), draft);
        categories.save(category);
        log.info("Created category id={} name='{}'", category.id(), category.name());
        return category;
    }

    @Transactional
    @PreAuthorize(Access.ADMIN)
    public Category replace(UUID id, CategoryDraft draft) {
        if (!categories.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE, id);
        }
        Category category = toCategory(id, draft);
        categories.save(category);
        log.info("Replaced category id={}", id);
        return category;
    }

    /** A category that still has products or subcategories is kept, so nothing is left without a category. */
    @Transactional
    @PreAuthorize(Access.ADMIN)
    public void delete(UUID id) {
        if (!categories.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE, id);
        }
        if (categories.isInUse(id)) {
            throw new ResourceConflictException("Category '%s' still has products or subcategories.".formatted(id));
        }
        categories.deleteById(id);
        log.info("Deleted category id={}", id);
    }

    private Category toCategory(UUID id, CategoryDraft draft) {
        Category category = new Category(id, draft.name(), draft.description(), draft.parentId());
        if (!category.isTopLevel()) {
            checkParent(category);
        }
        return category;
    }

    /** The parent must exist, and walking up from it must never lead back to this category. */
    private void checkParent(Category category) {
        Category parent = categories.findById(category.parentId()).orElse(null);
        CATEGORY_PARENT_EXISTS.require(parent != null,
                "Parent category '%s' does not exist.".formatted(category.parentId()));
        UUID ancestorId = parent.parentId();
        while (ancestorId != null) {
            CATEGORY_HIERARCHY_ACYCLIC.require(!ancestorId.equals(category.id()),
                    "Category '%s' cannot be placed under its own subcategory.".formatted(category.id()));
            ancestorId = categories.findById(ancestorId).map(Category::parentId).orElse(null);
        }
    }
}
