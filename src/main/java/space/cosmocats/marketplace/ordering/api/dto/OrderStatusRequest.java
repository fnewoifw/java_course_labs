package space.cosmocats.marketplace.ordering.api.dto;

import jakarta.validation.constraints.NotNull;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;

/** Body of PUT /api/orders/{number}/status. */
public record OrderStatusRequest(
        @NotNull(message = "is required")
        OrderStatus status
) {
}
