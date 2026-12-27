package space.cosmocats.marketplace.ordering.application;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.ORDER_DELETABLE;
import static space.cosmocats.marketplace.shared.domain.BusinessRule.ORDER_PRODUCT_EXISTS;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderRepository;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;
import space.cosmocats.marketplace.shared.security.Access;

/**
 * Order use cases. Placing an order takes items out of stock and saves the order in one transaction:
 * if any product is missing or out of stock, nothing is reserved and nothing is saved.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@PreAuthorize(Access.USER)
public class OrderService {

    static final String RESOURCE = "Order";

    private final OrderRepository orders;
    private final ProductRepository products;
    private final Clock clock;

    /** What the customer wants: product id and how many. */
    public record Item(UUID productId, int quantity) {
    }

    /** Orders of all customers, so only for ADMIN. */
    @PreAuthorize(Access.ADMIN)
    public Page<Order> list(PageSpec spec) {
        return orders.findPage(spec);
    }

    public Order get(String number) {
        return orders.findByNumber(number).orElseThrow(() -> new ResourceNotFoundException(RESOURCE, number));
    }

    @Transactional
    public Order place(UUID customerId, List<Item> items) {
        List<OrderLine> lines = new ArrayList<>();
        mergeSameProducts(items).forEach((productId, quantity) -> {
            Product product = products.findById(productId).orElse(null);
            ORDER_PRODUCT_EXISTS.require(product != null, "Product '%s' does not exist.".formatted(productId));
            products.save(product.reserve(quantity));
            lines.add(new OrderLine(product.id(), product.name(), product.price(), quantity));
        });
        Order order = Order.place(orders.nextNumber(), customerId, lines, clock.instant());
        orders.save(order);
        log.info("Placed order {} for customer {}: {} lines, total {}",
                order.getNumber(), customerId, lines.size(), order.getTotal());
        return order;
    }

    /** Cancelling puts the reserved items back into stock. */
    @Transactional
    @PreAuthorize(Access.ADMIN)
    public Order changeStatus(String number, OrderStatus status) {
        Order order = get(number);
        order.moveTo(status);
        if (status == OrderStatus.CANCELLED) {
            order.getLines().forEach(line -> products.findById(line.productId())
                    .ifPresent(product -> products.save(product.restock(line.quantity()))));
        }
        orders.save(order);
        log.info("Order {} is now {}", number, status);
        return order;
    }

    /** Only finished orders (delivered or cancelled) can be removed, so stock and history stay consistent. */
    @Transactional
    @PreAuthorize(Access.ADMIN)
    public void delete(String number) {
        Order order = get(number);
        ORDER_DELETABLE.require(order.getStatus().isFinal(),
                "Order '%s' is %s; only delivered or cancelled orders can be deleted."
                        .formatted(number, order.getStatus()));
        orders.deleteByNumber(number);
        log.info("Deleted order {}", number);
    }

    private static Map<UUID, Integer> mergeSameProducts(List<Item> items) {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        items.forEach(item -> quantities.merge(item.productId(), item.quantity(), Math::addExact));
        return quantities;
    }
}
