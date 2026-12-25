package space.cosmocats.marketplace.catalog.api.dto;

import java.util.UUID;

public record CategoryResponse(UUID id, String name, String description, UUID parentId) {
}
