package space.cosmocats.marketplace.ordering.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderRepository;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T12:00:00Z");
    private static final UUID CUSTOMER = UUID.randomUUID();
    private static final UUID CATEGORY = UUID.randomUUID();
    private static final UUID YARN_ID = UUID.randomUUID();
    private static final UUID MILK_ID = UUID.randomUUID();
    private static final Product YARN = new Product(YARN_ID, "Antigravity Yarn Ball", "Floats in zero gravity",
            Money.of("19.99", "USD"), CATEGORY, 10, "a@b.space");
    private static final Product MILK = new Product(MILK_ID, "Cosmic Milk", "Milk from Andromeda",
            Money.of("4.50", "USD"), CATEGORY, 5, "a@b.space");

    @Mock
    private OrderRepository orders;

    @Mock
    private ProductRepository products;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, products, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Order existingOrder(OrderStatus status) {
        return Order.restore("CC-000007", CUSTOMER,
                List.of(new OrderLine(YARN_ID, YARN.name(), YARN.price(), 2)), NOW, status);
    }

    @Test
    void placeReservesStockAndSavesTheOrder() {
        when(products.findById(YARN_ID)).thenReturn(Optional.of(YARN));
        when(products.findById(MILK_ID)).thenReturn(Optional.of(MILK));
        when(orders.nextNumber()).thenReturn("CC-000001");

        Order order = service.place(CUSTOMER, List.of(
                new OrderService.Item(YARN_ID, 2), new OrderService.Item(MILK_ID, 1), new OrderService.Item(YARN_ID, 1)));

        assertThat(order.getNumber()).isEqualTo("CC-000001");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(order.getPlacedAt()).isEqualTo(NOW);
        assertThat(order.getLines()).extracting(OrderLine::quantity).containsExactly(3, 1);
        assertThat(order.getTotal()).isEqualTo(Money.of("64.47", "USD"));
        verify(products).save(YARN.reserve(3));
        verify(products).save(MILK.reserve(1));
        verify(orders).save(order);
    }

    @Test
    void unknownProductBreaksRuleAndNothingIsSaved() {
        when(products.findById(YARN_ID)).thenReturn(Optional.empty());

        assertViolates(BusinessRule.ORDER_PRODUCT_EXISTS,
                () -> service.place(CUSTOMER, List.of(new OrderService.Item(YARN_ID, 1))));
        verify(orders, never()).save(any());
    }

    @Test
    void notEnoughStockBreaksRule() {
        when(products.findById(MILK_ID)).thenReturn(Optional.of(MILK));

        assertViolates(BusinessRule.STOCK_SUFFICIENT,
                () -> service.place(CUSTOMER, List.of(new OrderService.Item(MILK_ID, 6))));
        verify(orders, never()).save(any());
    }

    @Test
    void listAndGet() {
        Order order = existingOrder(OrderStatus.NEW);
        PageSpec spec = new PageSpec(0, 10);
        when(orders.findPage(spec)).thenReturn(new Page<>(List.of(order), spec, 1));
        when(orders.findByNumber("CC-000007")).thenReturn(Optional.of(order));

        assertThat(service.list(spec).items()).containsExactly(order);
        assertThat(service.get("CC-000007")).isSameAs(order);
    }

    @Test
    void changeStatusSavesTheNewStatus() {
        when(orders.findByNumber("CC-000007")).thenReturn(Optional.of(existingOrder(OrderStatus.NEW)));

        Order paid = service.changeStatus("CC-000007", OrderStatus.PAID);

        assertThat(paid.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(orders).save(paid);
        verify(products, never()).save(any());
    }

    @Test
    void cancellingPutsItemsBackIntoStock() {
        when(orders.findByNumber("CC-000007")).thenReturn(Optional.of(existingOrder(OrderStatus.PAID)));
        when(products.findById(YARN_ID)).thenReturn(Optional.of(YARN));

        service.changeStatus("CC-000007", OrderStatus.CANCELLED);

        verify(products).save(YARN.restock(2));
    }

    @Test
    void finishedOrderCanBeDeleted() {
        when(orders.findByNumber("CC-000007")).thenReturn(Optional.of(existingOrder(OrderStatus.CANCELLED)));

        service.delete("CC-000007");

        verify(orders).deleteByNumber("CC-000007");
    }
}
