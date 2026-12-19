package space.cosmocats.marketplace.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import space.cosmocats.marketplace.catalog.api.dto.MoneyDto;
import space.cosmocats.marketplace.catalog.api.dto.ProductRequest;
import space.cosmocats.marketplace.catalog.api.dto.ProductResponse;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.shared.domain.Money;

class ProductMapperTest {

    private static final UUID ID = UUID.randomUUID();
    private static final UUID CATEGORY = UUID.randomUUID();

    private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

    @Test
    void mapsRequestToDraft() {
        ProductRequest request = new ProductRequest("Star Bowl", "Bowl with stars on it",
                new MoneyDto(new BigDecimal("9.99"), "USD"), CATEGORY, 5, "a@b.space");

        ProductDraft draft = mapper.toDraft(request);

        assertThat(draft).isEqualTo(
                new ProductDraft("Star Bowl", "Bowl with stars on it", Money.of("9.99", "USD"), CATEGORY, 5, "a@b.space"));
    }

    @Test
    void mapsProductToResponse() {
        Product product = new Product(ID, "Star Bowl", "Bowl with stars on it", Money.of("9.9", "USD"),
                CATEGORY, 5, "a@b.space");

        ProductResponse response = mapper.toResponse(product);

        assertThat(response).isEqualTo(new ProductResponse(ID, "Star Bowl", "Bowl with stars on it",
                new MoneyDto(new BigDecimal("9.90"), "USD"), CATEGORY, 5, "a@b.space"));
    }
}
