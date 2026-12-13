package space.cosmocats.marketplace.catalog.infrastructure.persistence;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.PRODUCT_CATEGORY_EXISTS;

import java.util.Currency;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** {@link ProductRepository} on PostgreSQL. Translates between the domain record and the JPA entities. */
@Repository
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements ProductRepository {

    private static final Sort PAGE_ORDER = Sort.by("name", "publicId");

    private final ProductJpaRepository products;
    private final CategoryJpaRepository categories;
    private final SellerJpaRepository sellers;

    @Override
    public UUID nextId() {
        return UUID.randomUUID();
    }

    @Override
    public Page<Product> findPage(PageSpec spec) {
        var page = products.findAllBy(PageRequest.of(spec.number(), spec.size(), PAGE_ORDER));
        return new Page<>(page.map(ProductPersistenceAdapter::toDomain).getContent(), spec, page.getTotalElements());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return products.findByPublicId(id).map(ProductPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsById(UUID id) {
        return products.existsByPublicId(id);
    }

    @Override
    public boolean nameTakenInCategory(String name, UUID categoryId, UUID exceptId) {
        return exceptId == null
                ? products.existsByNameAndCategoryPublicId(name, categoryId)
                : products.existsByNameAndCategoryPublicIdAndPublicIdNot(name, categoryId, exceptId);
    }

    @Override
    public void save(Product product) {
        ProductEntity entity = products.findByPublicId(product.id())
                .orElseGet(() -> new ProductEntity(product.id()));
        entity.setName(product.name());
        entity.setDescription(product.description());
        entity.setPriceAmount(product.price().amount());
        entity.setPriceCurrency(product.price().currency().getCurrencyCode());
        entity.setStock(product.stock());
        entity.setCategory(categories.findByPublicId(product.categoryId())
                .orElseThrow(() -> new BusinessRuleViolationException(PRODUCT_CATEGORY_EXISTS,
                        "Category '%s' does not exist.".formatted(product.categoryId()))));
        entity.setSeller(sellers.findByEmail(product.sellerEmail())
                .orElseGet(() -> sellers.save(new SellerEntity(product.sellerEmail()))));
        products.save(entity);
    }

    /** Flushes right away, so a product that is still referenced by orders fails here and not at commit. */
    @Override
    public boolean deleteById(UUID id) {
        long deleted = products.deleteByPublicId(id);
        products.flush();
        return deleted > 0;
    }

    static Product toDomain(ProductEntity entity) {
        Money price = new Money(entity.getPriceAmount(), Currency.getInstance(entity.getPriceCurrency().trim()));
        return new Product(entity.getPublicId(), entity.getName(), entity.getDescription(), price,
                entity.getCategory().getPublicId(), entity.getStock(), entity.getSeller().getEmail());
    }
}
