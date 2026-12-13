package space.cosmocats.marketplace.ordering.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import space.cosmocats.marketplace.catalog.api.dto.MoneyDto;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;

public record OrderResponse(
        String number,
        UUID customerId,
        OrderStatus status,
        Instant placedAt,
        MoneyDto total,
        List<OrderLineResponse> lines
) {
    public record OrderLineResponse(UUID productId, String productName, MoneyDto unitPrice, int quantity) {
    }
}
