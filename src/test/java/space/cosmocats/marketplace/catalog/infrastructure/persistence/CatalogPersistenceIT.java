package space.cosmocats.marketplace.catalog.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;
import space.cosmocats.marketplace.support.PostgresContainerConfig;

/**
 * Product and category storage against a real PostgreSQL with the Liquibase schema and mock data.
 * Only the JPA part of the context is started; every test is rolled back.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresContainerConfig.class, ProductPersistenceAdapter.class, CategoryPersistenceAdapter.class})
class CatalogPersistenceIT {

    private static final UUID TOYS = UUID.fromString("6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01");
    private static final UUID FOOD = UUID.fromString("0b9d4a37-5e2c-4f6b-8c1d-7a2e9f3c4b02");
    private static final UUID YARN = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");

    @Autowired
    private ProductPersistenceAdapter products;

    @Autowired
    private CategoryPersistenceAdapter categories;

    @Autowired
    private SellerJpaRepository sellers;

    @Autowired
    private ProductJpaRepository productRows;

    private Product newProduct(String name, UUID categoryId, String sellerEmail) {
        return new Product(products.nextId(), name, "Made for testing", Money.of("7.50", "EUR"), categoryId, 3, sellerEmail);
    }

    @Test
    void mockDataIsLoadedByLiquibase() {
        Page<Product> page = products.findPage(new PageSpec(0, 10));

        assertThat(page.items()).extracting(Product::name)
                .containsExactly("Antigravity Yarn Ball", "Comet Tail Feather Wand", "Cosmic Milk");
        assertThat(page.totalItems()).isEqualTo(3);
        assertThat(categories.findAll()).extracting(Category::name).containsExactly("Food", "Toys");
    }

    @Test
    void readsAllFieldsOfAProduct() {
        Product yarn = products.findById(YARN).orElseThrow();

        assertThat(yarn).isEqualTo(new Product(YARN, "Antigravity Yarn Ball", "A yarn ball that floats in zero gravity",
                Money.of("19.99", "USD"), TOYS, 100, "orders@orbit-toys.space"));
        assertThat(products.existsById(YARN)).isTrue();
        assertThat(products.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void pagesAreSlicedInTheDatabase() {
        Page<Product> second = products.findPage(new PageSpec(1, 2));

        assertThat(second.items()).extracting(Product::name).containsExactly("Cosmic Milk");
        assertThat(second.totalPages()).isEqualTo(2);
    }

    @Test
    void savesNewProductAndCreatesSellerOnce() {
        long sellersBefore = sellers.count();
        Product first = newProduct("Star Bowl", TOYS, "new@seller.space");
        Product second = newProduct("Moon Mat", FOOD, "new@seller.space");

        products.save(first);
        products.save(second);

        assertThat(products.findById(first.id())).contains(first);
        assertThat(products.findById(second.id())).contains(second);
        assertThat(sellers.count()).isEqualTo(sellersBefore + 1);
    }

    @Test
    void updatesExistingProduct() {
        Product yarn = products.findById(YARN).orElseThrow();

        products.save(yarn.reserve(10));

        assertThat(products.findById(YARN)).get().extracting(Product::stock).isEqualTo(90);
        assertThat(productRows.count()).isEqualTo(3);
    }

    @Test
    void checksNameInsideOneCategory() {
        assertThat(products.nameTakenInCategory("Cosmic Milk", FOOD, null)).isTrue();
        assertThat(products.nameTakenInCategory("Cosmic Milk", TOYS, null)).isFalse();
        assertThat(products.nameTakenInCategory("Antigravity Yarn Ball", TOYS, YARN)).isFalse();
        assertThat(products.nameTakenInCategory("Antigravity Yarn Ball", TOYS, UUID.randomUUID())).isTrue();
    }

    @Test
    void databaseRejectsSameNameInSameCategory() {
        products.save(newProduct("Cosmic Milk", FOOD, "a@b.space"));

        assertThatThrownBy(() -> productRows.flush()).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void databaseRejectsDuplicateSellerEmail() {
        sellers.save(new SellerEntity("orders@orbit-toys.space"));

        assertThatThrownBy(() -> sellers.flush()).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void deletesProduct() {
        assertThat(products.deleteById(YARN)).isTrue();
        assertThat(products.existsById(YARN)).isFalse();
        assertThat(products.deleteById(YARN)).isFalse();
    }

    @Test
    void savesAndReadsNestedCategory() {
        Category balls = new Category(categories.nextId(), "Balls", "Round toys", TOYS);

        categories.save(balls);

        assertThat(categories.findById(balls.id())).contains(balls);
        assertThat(categories.existsById(balls.id())).isTrue();
        assertThat(categories.isInUse(TOYS)).isTrue();
        assertThat(categories.isInUse(balls.id())).isFalse();
    }
}
