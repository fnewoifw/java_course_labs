package space.cosmocats.marketplace.ordering.infrastructure.persistence;

import java.util.UUID;

/** Projection: only the four columns the report needs, not whole entities. */
public interface PopularProductView {

    UUID getProductId();

    String getProductName();

    Long getUnitsSold();

    Long getOrdersCount();
}
