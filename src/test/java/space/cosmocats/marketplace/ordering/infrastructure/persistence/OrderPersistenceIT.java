package space.cosmocats.marketplace.ordering.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import space.cosmocats.marketplace.ordering.application.report.PopularProduct;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.support.PostgresContainerConfig;

/** Order storage and the sales report against a real PostgreSQL. Every test is rolled back. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PostgresContainerConfig.class, OrderPersistenceAdapter.class, SalesStatisticsAdapter.class})
class OrderPersistenceIT {

    private static final UUID CUSTOMER = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID YARN = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");
    private static final UUID MILK = UUID.fromString("b4f2d8e3-5c6a-4f9b-8d1e-2f3a4b5c6d02");
    private static final UUID WAND = UUID.fromString("c5a3e9f4-6d7b-4a0c-9e2f-3a4b5c6d7e03");
    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);

    @Autowired
    private OrderPersistenceAdapter orders;

    @Autowired
    private SalesStatisticsAdapter statistics;

    @Autowired
    private OrderJpaRepository orderRows;

    private static OrderLine yarn(int quantity) {
        return new OrderLine(YARN, "Antigravity Yarn Ball", Money.of("19.99", "USD"), quantity);
    }

    private static OrderLine milk(int quantity) {
        return new OrderLine(MILK, "Cosmic Milk", Money.of("4.50", "USD"), quantity);
    }

    private Order placeAndSave(Instant placedAt, OrderStatus status, OrderLine... lines) {
        Order order = Order.restore(orders.nextNumber(), CUSTOMER, List.of(lines), placedAt, status);
        orders.save(order);
        return order;
    }

    @Test
    void orderNumbersComeFromASequence() {
        String first = orders.nextNumber();
        String second = orders.nextNumber();

        assertThat(first).matches("CC-\\d{6}");
        assertThat(Integer.parseInt(second.substring(3))).isEqualTo(Integer.parseInt(first.substring(3)) + 1);
    }

    @Test
    void savedOrderIsFoundByItsNumber() {
        Order order = Order.place(orders.nextNumber(), CUSTOMER, List.of(yarn(2), milk(3)), NOW);

        orders.save(order);

        Order found = orders.findByNumber(order.getNumber()).orElseThrow();
        assertThat(found.getCustomerId()).isEqualTo(CUSTOMER);
        assertThat(found.getStatus()).isEqualTo(OrderStatus.NEW);
        assertThat(found.getPlacedAt()).isEqualTo(NOW);
        assertThat(found.getLines()).containsExactly(yarn(2), milk(3));
        assertThat(found.getTotal()).isEqualTo(Money.of("53.48", "USD"));
    }

    @Test
    void savingAgainStoresTheNewStatus() {
        Order order = placeAndSave(NOW, OrderStatus.NEW, yarn(1));

        order.moveTo(OrderStatus.PAID);
        orders.save(order);

        assertThat(orders.findByNumber(order.getNumber())).get().extracting(Order::getStatus).isEqualTo(OrderStatus.PAID);
        assertThat(orderRows.count()).isEqualTo(1);
    }

    @Test
    void deletesOrderWithItsLines() {
        Order order = placeAndSave(NOW, OrderStatus.CANCELLED, yarn(1), milk(1));

        assertThat(orders.deleteByNumber(order.getNumber())).isTrue();
        assertThat(orders.findByNumber(order.getNumber())).isEmpty();
        assertThat(orders.deleteByNumber(order.getNumber())).isFalse();
    }

    @Test
    void popularProductsCountsUnitsAndOrdersAndSkipsCancelledAndOld() {
        placeAndSave(NOW, OrderStatus.NEW, yarn(3), milk(1));
        placeAndSave(NOW, OrderStatus.PAID, milk(4));
        placeAndSave(NOW, OrderStatus.CANCELLED, yarn(50));
        placeAndSave(NOW.minus(40, ChronoUnit.DAYS), OrderStatus.DELIVERED, milk(100));
        placeAndSave(NOW, OrderStatus.DELIVERED,
                new OrderLine(WAND, "Comet Tail Feather Wand", Money.of("12.00", "USD"), 1));

        List<PopularProduct> report = statistics.popularProducts(NOW.minus(30, ChronoUnit.DAYS), 10);

        assertThat(report).containsExactly(
                new PopularProduct(MILK, "Cosmic Milk", 5, 2),
                new PopularProduct(YARN, "Antigravity Yarn Ball", 3, 1),
                new PopularProduct(WAND, "Comet Tail Feather Wand", 1, 1));
    }
}
