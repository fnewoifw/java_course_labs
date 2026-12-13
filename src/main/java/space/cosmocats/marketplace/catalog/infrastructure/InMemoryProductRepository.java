package space.cosmocats.marketplace.catalog.infrastructure;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** Mock storage until the database lab. Safe for concurrent requests. */
@Repository
public class InMemoryProductRepository implements ProductRepository {

    static final UUID TOYS = UUID.fromString("6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01");
    static final UUID FOOD = UUID.fromString("0b9d4a37-5e2c-4f6b-8c1d-7a2e9f3c4b02");

    private static final Comparator<Product> PAGE_ORDER =
            Comparator.comparing(Product::name).thenComparing(Product::id);

    private final Map<UUID, Product> productsById = mockProducts().stream()
            .collect(Collectors.toConcurrentMap(Product::id, Function.identity()));

    @Override
    public UUID nextId() {
        return UUID.randomUUID();
    }

    @Override
    public Page<Product> findPage(PageSpec spec) {
        List<Product> ordered = productsById.values().stream().sorted(PAGE_ORDER).toList();
        List<Product> items = ordered.stream().skip(spec.offset()).limit(spec.size()).toList();
        return new Page<>(items, spec, ordered.size());
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return Optional.ofNullable(productsById.get(id));
    }

    @Override
    public boolean existsById(UUID id) {
        return productsById.containsKey(id);
    }

    @Override
    public void save(Product product) {
        productsById.put(product.id(), product);
    }

    @Override
    public boolean deleteById(UUID id) {
        return productsById.remove(id) != null;
    }

    private static List<Product> mockProducts() {
        return List.of(
                new Product(UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01"), "Antigravity Yarn Ball",
                        "A yarn ball that floats in zero gravity", Money.of("19.99", "USD"), TOYS, 100,
                        "orders@orbit-toys.space"),
                new Product(UUID.fromString("b4f2d8e3-5c6a-4f9b-8d1e-2f3a4b5c6d02"), "Cosmic Milk",
                        "Fresh milk from the Andromeda galaxy", Money.of("4.50", "USD"), FOOD, 250,
                        "hello@andromeda-dairy.space"),
                new Product(UUID.fromString("c5a3e9f4-6d7b-4a0c-9e2f-3a4b5c6d7e03"), "Comet Tail Feather Wand",
                        "Teaser wand with a glowing comet tail", Money.of("12.00", "USD"), TOYS, 40,
                        "orders@orbit-toys.space"));
    }
}
