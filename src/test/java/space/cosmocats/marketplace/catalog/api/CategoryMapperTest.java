package space.cosmocats.marketplace.catalog.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import space.cosmocats.marketplace.catalog.api.dto.CategoryRequest;
import space.cosmocats.marketplace.catalog.api.dto.CategoryResponse;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryDraft;

class CategoryMapperTest {

    private static final UUID ID = UUID.randomUUID();
    private static final UUID PARENT = UUID.randomUUID();

    private final CategoryMapper mapper = Mappers.getMapper(CategoryMapper.class);

    @Test
    void mapsBothWays() {
        assertThat(mapper.toDraft(new CategoryRequest("Balls", "Round toys", PARENT)))
                .isEqualTo(new CategoryDraft("Balls", "Round toys", PARENT));
        assertThat(mapper.toResponses(List.of(new Category(ID, "Balls", "Round toys", PARENT))))
                .containsExactly(new CategoryResponse(ID, "Balls", "Round toys", PARENT));
    }
}
