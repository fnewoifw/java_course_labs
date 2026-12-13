package space.cosmocats.marketplace.ordering.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import space.cosmocats.marketplace.ordering.application.report.PopularProduct;
import space.cosmocats.marketplace.ordering.application.report.SalesStatistics;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;

@Repository
@RequiredArgsConstructor
public class SalesStatisticsAdapter implements SalesStatistics {

    private final OrderJpaRepository orders;

    @Override
    public List<PopularProduct> popularProducts(Instant since, int limit) {
        return orders.findPopularProducts(OrderStatus.CANCELLED, since, Limit.of(limit)).stream()
                .map(view -> new PopularProduct(view.getProductId(), view.getProductName(),
                        view.getUnitsSold(), view.getOrdersCount()))
                .toList();
    }
}
