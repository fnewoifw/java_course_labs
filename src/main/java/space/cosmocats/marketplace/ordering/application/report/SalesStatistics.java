package space.cosmocats.marketplace.ordering.application.report;

import java.time.Instant;
import java.util.List;

/** Read-only queries over placed orders, for reports. */
public interface SalesStatistics {

    /** Products bought most often since {@code since} (cancelled orders excluded), most units first. */
    List<PopularProduct> popularProducts(Instant since, int limit);
}
