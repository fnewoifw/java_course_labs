package space.cosmocats.marketplace.catalog.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import space.cosmocats.marketplace.catalog.api.dto.CategoryRequest;
import space.cosmocats.marketplace.catalog.api.dto.CategoryResponse;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryDraft;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CategoryMapper {

    CategoryDraft toDraft(CategoryRequest request);

    CategoryResponse toResponse(Category category);

    List<CategoryResponse> toResponses(List<Category> categories);
}
