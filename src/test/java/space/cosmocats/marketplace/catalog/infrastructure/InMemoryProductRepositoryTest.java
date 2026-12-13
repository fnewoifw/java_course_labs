package space.cosmocats.marketplace.catalog.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

class InMemoryProductRepositoryTest {

    private static final UUID YARN = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");

    private InMemoryProductRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryProductRepository();
    }

    @Test
    void startsWithMockProductsSortedByName() {
        Page<Product> page = repository.findPage(new PageSpec(0, 10));

        assertThat(page.items()).extracting(Product::name)
                .containsExactly("Antigravity Yarn Ball", "Comet Tail Feather Wand", "Cosmic Milk");
        assertThat(page.totalItems()).isEqualTo(3);
    }

    @Test
    void returnsTheRequestedSlice() {
        Page<Product> page = repository.findPage(new PageSpec(1, 2));

        assertThat(page.items()).extracting(Product::name).containsExactly("Cosmic Milk");
        assertThat(page.totalPages()).isEqualTo(2);
    }

    @Test
    void saveInsertsAndReplaces() {
        UUID id = repository.nextId();
        Product nebula = new Product(id, "Nebula Scratcher", "Scratching post", Money.of("25", "EUR"),
                UUID.randomUUID(), 5, "a@b.space");

        repository.save(nebula);
        repository.save(nebula.restock(5));

        assertThat(repository.findById(id)).get().extracting(Product::stock).isEqualTo(10);
        assertThat(repository.findPage(new PageSpec(0, 10)).totalItems()).isEqualTo(4);
    }
}
