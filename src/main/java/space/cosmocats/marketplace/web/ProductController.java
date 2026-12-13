package space.cosmocats.marketplace.web;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import space.cosmocats.marketplace.domain.Product;
import space.cosmocats.marketplace.mapper.ProductMapper;
import space.cosmocats.marketplace.web.dto.PagedResponse;
import space.cosmocats.marketplace.web.dto.ProductDto;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final Map<UUID, Product> store = new HashMap<>();
    private final ProductMapper mapper = new ProductMapper();

    public ProductController() {
        UUID toys = UUID.randomUUID();
        UUID food = UUID.randomUUID();
        Product yarn = Product.builder()
                .id(UUID.randomUUID())
                .name("Antigravity Yarn Ball")
                .description("A yarn ball that floats in zero gravity")
                .price(19.99)
                .categoryId(toys)
                .stock(100)
                .build();
        Product milk = Product.builder()
                .id(UUID.randomUUID())
                .name("Cosmic Milk")
                .description("Milk from the Andromeda galaxy")
                .price(4.5)
                .categoryId(food)
                .stock(250)
                .build();
        store.put(yarn.getId(), yarn);
        store.put(milk.getId(), milk);
    }

    @GetMapping
    public PagedResponse<Product> list(@RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "10") int size) {
        List<Product> all = new ArrayList<>(store.values());
        int from = page * size;
        List<Product> content = all.subList(from, Math.min(from + size, all.size()));
        return new PagedResponse<>(content, page, size, all.size(), all.size() / size);
    }

    @GetMapping("/{id}")
    public ProductDto get(@PathVariable UUID id) {
        Product product = store.get(id);
        return mapper.toProductDto(product);
    }

    @PostMapping
    public ProductDto create(@RequestBody ProductDto dto) {
        Product product = mapper.toProduct(dto);
        product.setId(UUID.randomUUID());
        store.put(product.getId(), product);
        return mapper.toProductDto(product);
    }

    @PutMapping("/{id}")
    public ProductDto update(@PathVariable UUID id, @RequestBody ProductDto dto) {
        Product product = mapper.toProduct(dto);
        product.setId(id);
        store.put(id, product);
        return mapper.toProductDto(product);
    }

    @DeleteMapping("/{id}")
    public String delete(@PathVariable UUID id) {
        store.remove(id);
        return "deleted";
    }
}
