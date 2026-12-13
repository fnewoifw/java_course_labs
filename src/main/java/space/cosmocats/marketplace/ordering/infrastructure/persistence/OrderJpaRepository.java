package space.cosmocats.marketplace.ordering.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;

public interface OrderJpaRepository extends JpaRepository<OrderEntity, Long> {

    Page<OrderEntity> findAllBy(Pageable pageable);

    @Query(value = "SELECT nextval('order_number_seq')", nativeQuery = true)
    long nextOrderNumber();

    /**
     * Products bought most often since the given moment, most units first.
     * Cancelled orders are not counted. JPQL, so it works on entities and not on table names.
     */
    @Query("""
            SELECT p.publicId AS productId,
                   p.name AS productName,
                   SUM(i.quantity) AS unitsSold,
                   COUNT(DISTINCT o.id) AS ordersCount
            FROM OrderItemEntity i
                JOIN i.order o
                JOIN i.product p
            WHERE o.status <> :excludedStatus
              AND o.placedAt >= :since
            GROUP BY p.id, p.publicId, p.name
            ORDER BY SUM(i.quantity) DESC, p.name ASC
            """)
    List<PopularProductView> findPopularProducts(@Param("excludedStatus") OrderStatus excludedStatus,
                                                 @Param("since") Instant since,
                                                 Limit limit);
}
