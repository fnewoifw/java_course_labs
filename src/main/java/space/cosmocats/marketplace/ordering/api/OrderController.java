package space.cosmocats.marketplace.ordering.api;

import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import space.cosmocats.marketplace.catalog.api.dto.PageParams;
import space.cosmocats.marketplace.ordering.api.dto.OrderResponse;
import space.cosmocats.marketplace.ordering.api.dto.OrderStatusRequest;
import space.cosmocats.marketplace.ordering.api.dto.PlaceOrderRequest;
import space.cosmocats.marketplace.ordering.application.OrderService;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.shared.web.PageDto;

/** Orders are addressed by their number (natural id), e.g. /api/orders/CC-000042. */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderMapper orderMapper;

    @GetMapping
    public PageDto<OrderResponse> list(@Valid @ModelAttribute PageParams params) {
        return PageDto.of(orderService.list(params.toSpec()), orderMapper::toResponse);
    }

    @GetMapping("/{number}")
    public OrderResponse get(@PathVariable String number) {
        return orderMapper.toResponse(orderService.get(number));
    }

    @PostMapping
    public ResponseEntity<OrderResponse> place(@Valid @RequestBody PlaceOrderRequest request) {
        Order order = orderService.place(request.customerId(), orderMapper.toItems(request.items()));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{number}")
                .buildAndExpand(order.getNumber())
                .toUri();
        return ResponseEntity.created(location).body(orderMapper.toResponse(order));
    }

    @PutMapping("/{number}/status")
    public OrderResponse changeStatus(@PathVariable String number, @Valid @RequestBody OrderStatusRequest request) {
        return orderMapper.toResponse(orderService.changeStatus(number, request.status()));
    }

    @DeleteMapping("/{number}")
    public ResponseEntity<Void> delete(@PathVariable String number) {
        orderService.delete(number);
        return ResponseEntity.noContent().build();
    }
}
