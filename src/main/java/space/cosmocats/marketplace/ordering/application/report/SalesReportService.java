package space.cosmocats.marketplace.ordering.application.report;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reports for the Intergalactic Committee. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalesReportService {

    static final int DEFAULT_DAYS = 30;

    private final SalesStatistics statistics;
    private final Clock clock;

    /** Most bought products since the given day (UTC); the last 30 days when no day is given. */
    public List<PopularProduct> popularProducts(LocalDate since, int limit) {
        LocalDate from = since != null ? since : LocalDate.now(clock).minusDays(DEFAULT_DAYS);
        return statistics.popularProducts(from.atStartOfDay().toInstant(ZoneOffset.UTC), limit);
    }
}
