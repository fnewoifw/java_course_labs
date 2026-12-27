package space.cosmocats.marketplace.catalog.application;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_CATEGORY_EXISTS;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.domain.ResourceConflictException;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;
import space.cosmocats.marketplace.shared.security.Access;

/**
 * Product use cases. Knows nothing about HTTP: takes domain objects in, returns domain objects out.
 * Every write runs in one transaction, so the checks below and the write see the same data.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize(Access.USER)
public class ProductService {

    static final String RESOURCE = "Product";

    private final ProductRepository products;
    private final CategoryRepository categories;

    public Page<Product> list(PageSpec spec) {
        Page<Product> page = products.findPage(spec);
        log.debug("Listed products page={} size={}: {} of {}",
                spec.number(), spec.size(), page.items().size(), page.totalItems());
        return page;
    }

    public Product get(UUID id) {
        return products.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    @PreAuthorize(Access.ADMIN)
    public Product create(ProductDraft draft) {
        Product product = Product.from(products.nextId(), draft);
        checkCategoryAndName(product, null);
        products.save(product);
        log.info("Created product id={} name='{}'", product.id(), product.name());
        return product;
    }

    /** Full replacement. Unknown ids are rejected instead of silently creating a product. */
    @Transactional
    @PreAuthorize(Access.ADMIN)
    public Product replace(UUID id, ProductDraft draft) {
        if (!products.existsById(id)) {
            throw notFound(id);
        }
        Product product = Product.from(id, draft);
        checkCategoryAndName(product, id);
        products.save(product);
        log.info("Replaced product id={}", id);
        return product;
    }

    @Transactional
    @PreAuthorize(Access.ADMIN)
    public void delete(UUID id) {
        if (!products.deleteById(id)) {
            throw notFound(id);
        }
        log.info("Deleted product id={}", id);
    }

    private void checkCategoryAndName(Product product, UUID exceptId) {
        PRODUCT_CATEGORY_EXISTS.require(categories.existsById(product.categoryId()),
                "Category '%s' does not exist.".formatted(product.categoryId()));
        if (products.nameTakenInCategory(product.name(), product.categoryId(), exceptId)) {
            throw new ResourceConflictException(
                    "A product named '%s' already exists in this category.".formatted(product.name()));
        }
    }

    private static ResourceNotFoundException notFound(UUID id) {
        log.debug("Product id={} not found", id);
        return new ResourceNotFoundException(RESOURCE, id);
    }
}
