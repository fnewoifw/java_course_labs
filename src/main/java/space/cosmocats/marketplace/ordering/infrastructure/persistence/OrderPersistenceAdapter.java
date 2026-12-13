package space.cosmocats.marketplace.ordering.infrastructure.persistence;

import static space.cosmocats.marketplace.shared.domain.BusinessRule.ORDER_PRODUCT_EXISTS;

import jakarta.persistence.EntityManager;
import java.util.Currency;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.Session;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import space.cosmocats.marketplace.catalog.infrastructure.persistence.ProductEntity;
import space.cosmocats.marketplace.catalog.infrastructure.persistence.ProductJpaRepository;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderRepository;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/**
 * {@link OrderRepository} on PostgreSQL. Orders are looked up by their natural id (the order number)
 * through Hibernate's natural-id API, so the surrogate primary key never leaves this class.
 */
@Repository
@RequiredArgsConstructor
public class OrderPersistenceAdapter implements OrderRepository {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("placedAt"), Sort.Order.desc("id"));

    private final OrderJpaRepository orders;
    private final ProductJpaRepository products;
    private final EntityManager entityManager;

    @Override
    public String nextNumber() {
        return "CC-%06d".formatted(orders.nextOrderNumber());
    }

    @Override
    public Page<Order> findPage(PageSpec spec) {
        var page = orders.findAllBy(PageRequest.of(spec.number(), spec.size(), NEWEST_FIRST));
        return new Page<>(page.map(OrderPersistenceAdapter::toDomain).getContent(), spec, page.getTotalElements());
    }

    @Override
    public Optional<Order> findByNumber(String number) {
        return findEntity(number).map(OrderPersistenceAdapter::toDomain);
    }

    @Override
    public void save(Order order) {
        OrderEntity entity = findEntity(order.getNumber()).orElseGet(() -> newEntity(order));
        entity.setStatus(order.getStatus());
        orders.save(entity);
    }

    @Override
    public boolean deleteByNumber(String number) {
        Optional<OrderEntity> entity = findEntity(number);
        entity.ifPresent(orders::delete);
        return entity.isPresent();
    }

    private Optional<OrderEntity> findEntity(String number) {
        return entityManager.unwrap(Session.class)
                .bySimpleNaturalId(OrderEntity.class)
                .loadOptional(number);
    }

    private OrderEntity newEntity(Order order) {
        OrderEntity entity = new OrderEntity(order.getNumber());
        entity.setCustomerId(order.getCustomerId());
        entity.setPlacedAt(order.getPlacedAt());
        entity.setCurrency(order.getTotal().currency().getCurrencyCode());
        for (OrderLine line : order.getLines()) {
            ProductEntity product = products.findByPublicId(line.productId())
                    .orElseThrow(() -> new BusinessRuleViolationException(ORDER_PRODUCT_EXISTS,
                            "Product '%s' does not exist.".formatted(line.productId())));
            entity.addItem(new OrderItemEntity(product, line.productName(), line.unitPrice().amount(), line.quantity()));
        }
        return entity;
    }

    private static Order toDomain(OrderEntity entity) {
        Currency currency = Currency.getInstance(entity.getCurrency().trim());
        var lines = entity.getItems().stream()
                .map(item -> new OrderLine(item.getProduct().getPublicId(), item.getProductName(),
                        new Money(item.getUnitPrice(), currency), item.getQuantity()))
                .toList();
        return Order.restore(entity.getOrderNumber(), entity.getCustomerId(), lines, entity.getPlacedAt(),
                entity.getStatus());
    }
}
