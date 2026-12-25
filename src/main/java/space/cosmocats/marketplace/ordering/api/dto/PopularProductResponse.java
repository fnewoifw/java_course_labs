package space.cosmocats.marketplace.ordering.api.dto;

import java.util.UUID;

public record PopularProductResponse(UUID productId, String productName, long unitsSold, long ordersCount) {
}
