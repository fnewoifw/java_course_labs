package space.cosmocats.marketplace.catalog.api.dto;

import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String description,
        MoneyDto price,
        UUID categoryId,
        int stock,
        String sellerEmail
) {
}
