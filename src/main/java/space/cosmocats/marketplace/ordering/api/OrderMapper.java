package space.cosmocats.marketplace.ordering.api;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import space.cosmocats.marketplace.ordering.api.dto.OrderItemRequest;
import space.cosmocats.marketplace.ordering.api.dto.OrderResponse;
import space.cosmocats.marketplace.ordering.api.dto.PopularProductResponse;
import space.cosmocats.marketplace.ordering.application.OrderService;
import space.cosmocats.marketplace.ordering.application.report.PopularProduct;
import space.cosmocats.marketplace.ordering.domain.Order;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface OrderMapper {

    List<OrderService.Item> toItems(List<OrderItemRequest> items);

    OrderResponse toResponse(Order order);

    List<PopularProductResponse> toReport(List<PopularProduct> products);
}
