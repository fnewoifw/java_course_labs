package space.cosmocats.marketplace.catalog.application;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** Product use cases. Knows nothing about HTTP: takes domain objects in, returns domain objects out. */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    static final String RESOURCE = "Product";

    private final ProductRepository products;

    public Page<Product> list(PageSpec spec) {
        Page<Product> page = products.findPage(spec);
        log.debug("Listed products page={} size={}: {} of {}",
                spec.number(), spec.size(), page.items().size(), page.totalItems());
        return page;
    }

    public Product get(UUID id) {
        return products.findById(id).orElseThrow(() -> notFound(id));
    }

    public Product create(ProductDraft draft) {
        Product product = Product.from(products.nextId(), draft);
        products.save(product);
        log.info("Created product id={} name='{}'", product.id(), product.name());
        return product;
    }

    /** Full replacement. Unknown ids are rejected instead of silently creating a product. */
    public Product replace(UUID id, ProductDraft draft) {
        if (!products.existsById(id)) {
            throw notFound(id);
        }
        Product product = Product.from(id, draft);
        products.save(product);
        log.info("Replaced product id={}", id);
        return product;
    }

    public void delete(UUID id) {
        if (!products.deleteById(id)) {
            throw notFound(id);
        }
        log.info("Deleted product id={}", id);
    }

    private static ResourceNotFoundException notFound(UUID id) {
        log.debug("Product id={} not found", id);
        return new ResourceNotFoundException(RESOURCE, id);
    }
}
