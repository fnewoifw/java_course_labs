package space.cosmocats.marketplace.ordering.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Body of POST /api/orders. The same product may appear twice; the quantities are added up. */
public record PlaceOrderRequest(
        @NotNull(message = "is required")
        UUID customerId,

        @NotEmpty(message = "must contain at least one item")
        @Size(max = 50, message = "must contain at most 50 items")
        List<@NotNull(message = "is required") @Valid OrderItemRequest> items
) {
}
