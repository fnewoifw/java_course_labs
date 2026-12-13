package space.cosmocats.marketplace.ordering.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import space.cosmocats.marketplace.catalog.api.dto.MoneyDto;
import space.cosmocats.marketplace.ordering.api.dto.OrderItemRequest;
import space.cosmocats.marketplace.ordering.api.dto.OrderResponse;
import space.cosmocats.marketplace.ordering.application.OrderService;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;
import space.cosmocats.marketplace.shared.domain.Money;

class OrderMapperTest {

    private static final UUID PRODUCT = UUID.randomUUID();
    private static final UUID CUSTOMER = UUID.randomUUID();

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    @Test
    void mapsItemsRequest() {
        assertThat(mapper.toItems(List.of(new OrderItemRequest(PRODUCT, 2), new OrderItemRequest(PRODUCT, null))))
                .containsExactly(new OrderService.Item(PRODUCT, 2), new OrderService.Item(PRODUCT, 0));
    }

    @Test
    void mapsOrderWithLinesAndTotal() {
        Instant placedAt = Instant.parse("2026-12-06T12:00:00Z");
        Order order = Order.restore("CC-000001", CUSTOMER,
                List.of(new OrderLine(PRODUCT, "Cosmic Milk", Money.of("4.50", "USD"), 3)), placedAt, OrderStatus.PAID);

        OrderResponse response = mapper.toResponse(order);

        assertThat(response).isEqualTo(new OrderResponse("CC-000001", CUSTOMER, OrderStatus.PAID, placedAt,
                new MoneyDto(new BigDecimal("13.50"), "USD"),
                List.of(new OrderResponse.OrderLineResponse(PRODUCT, "Cosmic Milk",
                        new MoneyDto(new BigDecimal("4.50"), "USD"), 3))));
    }
}
