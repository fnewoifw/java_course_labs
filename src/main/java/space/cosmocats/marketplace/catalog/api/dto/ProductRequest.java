package space.cosmocats.marketplace.catalog.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import space.cosmocats.marketplace.catalog.api.validation.CosmicWordCheck;

/** Body of POST and PUT. There is no id: it comes from the server (POST) or from the URL (PUT). */
public record ProductRequest(
        @NotBlank(message = "is required")
        @Size(min = 3, max = 100, message = "must be 3 to 100 characters long")
        @CosmicWordCheck
        String name,

        @NotBlank(message = "is required")
        @Size(min = 10, max = 1000, message = "must be 10 to 1000 characters long")
        String description,

        @NotNull(message = "is required")
        @Valid
        MoneyDto price,

        @NotNull(message = "is required")
        UUID categoryId,

        @NotNull(message = "is required")
        @PositiveOrZero(message = "must not be negative")
        Integer stock,

        @NotBlank(message = "is required")
        @Email(message = "must be a valid email address")
        @Size(max = 254, message = "must be at most 254 characters long")
        String sellerEmail
) {
}
