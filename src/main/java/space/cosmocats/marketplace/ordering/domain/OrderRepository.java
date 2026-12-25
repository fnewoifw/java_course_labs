package space.cosmocats.marketplace.ordering.domain;

import java.util.Optional;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** Where orders are kept. Orders are looked up by their number, which is their natural id. */
public interface OrderRepository {

    /** Next free order number, e.g. CC-000042. */
    String nextNumber();

    /** Newest orders first. */
    Page<Order> findPage(PageSpec spec);

    Optional<Order> findByNumber(String number);

    /** Inserts a new order, or stores the new status of an existing one (lines never change after placing). */
    void save(Order order);

    /** @return {@code false} if there was nothing to delete */
    boolean deleteByNumber(String number);
}
