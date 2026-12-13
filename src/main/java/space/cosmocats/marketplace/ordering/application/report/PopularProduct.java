package space.cosmocats.marketplace.ordering.application.report;

import java.util.UUID;

/** One row of the "most bought products" report. */
public record PopularProduct(UUID productId, String productName, long unitsSold, long ordersCount) {
}
