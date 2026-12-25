package space.cosmocats.marketplace.catalog.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** Body of POST and PUT /api/categories. parentId is empty for a top-level category. */
public record CategoryRequest(
        @NotBlank(message = "is required")
        @Size(max = 100, message = "must be at most 100 characters long")
        String name,

        @NotBlank(message = "is required")
        @Size(max = 1000, message = "must be at most 1000 characters long")
        String description,

        UUID parentId
) {
}
